package com.aiassistant.utils

import android.content.Context
import android.os.SystemClock
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class HiddenConversationLock(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "hidden_conversation_lock",
        Context.MODE_PRIVATE
    )

    sealed class VerifyResult {
        object Success : VerifyResult()
        data class InvalidPin(val remainingAttemptsBeforeLockout: Int) : VerifyResult()
        data class LockedOut(val remainingSeconds: Long) : VerifyResult()
    }

    var isSessionUnlocked: Boolean
        get() = Companion.isSessionUnlocked
        set(value) {
            Companion.isSessionUnlocked = value
        }

    fun hasPassword(): Boolean {
        return prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)
    }

    fun setPassword(pin: String): Boolean {
        if (!pin.matches(PIN_REGEX)) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltText = Base64.encodeToString(salt, Base64.NO_WRAP)
        prefs.edit()
            .putString(KEY_PIN_SALT, saltText)
            .putString(KEY_PIN_HASH, hashPinV2(pin, saltText))
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL_MS)
            .apply()
        Companion.unlockSession()
        return true
    }

    fun remainingLockoutSeconds(nowMs: Long = System.currentTimeMillis()): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        if (until <= nowMs) return 0L
        // 防止系统时钟大幅回拨造成永久锁定
        val clampedDiff = (until - nowMs).coerceAtMost(LONG_LOCKOUT_MS)
        if (until - nowMs > LONG_LOCKOUT_MS) {
            prefs.edit().putLong(KEY_LOCKOUT_UNTIL_MS, nowMs + clampedDiff).apply()
        }
        return (clampedDiff + 999L) / 1000L
    }

    fun verify(pin: String): Boolean = verifyDetailed(pin) is VerifyResult.Success

    fun verifyDetailed(pin: String, nowMs: Long = System.currentTimeMillis()): VerifyResult {
        val lockoutSec = remainingLockoutSeconds(nowMs)
        if (lockoutSec > 0L) {
            return VerifyResult.LockedOut(lockoutSec)
        }
        if (!pin.matches(PIN_REGEX)) {
            return recordFailure(nowMs)
        }
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return VerifyResult.InvalidPin(MAX_ATTEMPTS_SHORT_LOCKOUT)
        val expected = prefs.getString(KEY_PIN_HASH, null) ?: return VerifyResult.InvalidPin(MAX_ATTEMPTS_SHORT_LOCKOUT)

        val isV2 = expected.startsWith(HASH_V2_PREFIX)
        val actual = if (isV2) hashPinV2(pin, salt) else hashPinLegacySha256(pin, salt)
        val matches = MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            actual.toByteArray(Charsets.UTF_8)
        )
        if (matches) {
            val editor = prefs.edit()
                .remove(KEY_FAILED_ATTEMPTS)
                .remove(KEY_LOCKOUT_UNTIL_MS)
            // 兼容旧版 SHA-256：首次验证成功后透明升级为 PBKDF2-HMAC-SHA256
            if (!isV2) {
                val newSalt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                val newSaltText = Base64.encodeToString(newSalt, Base64.NO_WRAP)
                editor.putString(KEY_PIN_SALT, newSaltText)
                editor.putString(KEY_PIN_HASH, hashPinV2(pin, newSaltText))
            }
            editor.apply()
            Companion.unlockSession()
            return VerifyResult.Success
        }
        return recordFailure(nowMs)
    }

    private fun recordFailure(nowMs: Long): VerifyResult {
        val failures = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val lockoutMs = when {
            failures >= MAX_ATTEMPTS_LONG_LOCKOUT -> LONG_LOCKOUT_MS
            failures >= MAX_ATTEMPTS_SHORT_LOCKOUT -> SHORT_LOCKOUT_MS
            else -> 0L
        }
        val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, failures)
        if (lockoutMs > 0L) {
            editor.putLong(KEY_LOCKOUT_UNTIL_MS, nowMs + lockoutMs)
            editor.apply()
            return VerifyResult.LockedOut((lockoutMs + 999L) / 1000L)
        }
        editor.apply()
        val remaining = (MAX_ATTEMPTS_SHORT_LOCKOUT - failures).coerceAtLeast(1)
        return VerifyResult.InvalidPin(remaining)
    }

    fun unlockSession() {
        Companion.unlockSession()
    }

    fun lockSession() {
        Companion.lockSession()
    }

    private fun hashPinV2(pin: String, salt: String): String {
        val saltBytes = runCatching { Base64.decode(salt, Base64.NO_WRAP) }
            .getOrElse { salt.toByteArray(Charsets.UTF_8) }
        val spec = PBEKeySpec(pin.toCharArray(), saltBytes, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val derived = factory.generateSecret(spec).encoded
            HASH_V2_PREFIX + Base64.encodeToString(derived, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    private fun hashPinLegacySha256(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val BACKGROUND_LOCK_TIMEOUT_MS: Long = 60_000L
        private const val PBKDF2_ITERATIONS = 100_000
        private const val PBKDF2_KEY_BITS = 256
        private const val HASH_V2_PREFIX = "v2:"
        private const val MAX_ATTEMPTS_SHORT_LOCKOUT = 5
        private const val MAX_ATTEMPTS_LONG_LOCKOUT = 8
        private const val SHORT_LOCKOUT_MS = 30_000L
        private const val LONG_LOCKOUT_MS = 5 * 60_000L

        private val _isUnlockedFlow = MutableStateFlow(false)
        val isUnlockedFlow: StateFlow<Boolean> = _isUnlockedFlow.asStateFlow()

        @Volatile
        private var backgroundedAtElapsedMs: Long = 0L

        @Volatile
        var isSessionUnlocked: Boolean = false
            internal set(value) {
                field = value
                _isUnlockedFlow.value = value
            }

        fun unlockSession() {
            backgroundedAtElapsedMs = 0L
            isSessionUnlocked = true
        }

        fun lockSession() {
            backgroundedAtElapsedMs = 0L
            isSessionUnlocked = false
        }

        fun resetSessionLock() {
            lockSession()
        }

        /** 应用切到后台时记录单调时钟时间戳。 */
        fun onAppBackgrounded(nowElapsedMs: Long = SystemClock.elapsedRealtime()) {
            if (isSessionUnlocked) {
                backgroundedAtElapsedMs = nowElapsedMs
            }
        }

        /** 应用回到前台时检查后台停留时长：超过 1 分钟自动重新上锁。 */
        fun onAppForegrounded(
            nowElapsedMs: Long = SystemClock.elapsedRealtime(),
            timeoutMs: Long = BACKGROUND_LOCK_TIMEOUT_MS
        ): Boolean {
            val bgAt = backgroundedAtElapsedMs
            backgroundedAtElapsedMs = 0L
            if (!isSessionUnlocked || bgAt <= 0L) return false
            val elapsed = nowElapsedMs - bgAt
            if (elapsed > timeoutMs || elapsed < 0L) {
                lockSession()
                return true
            }
            return false
        }

        fun isHiddenConversationTags(tags: String?): Boolean {
            if (tags.isNullOrBlank()) return false
            return tags.split(',').any { it.trim().equals("hidden", ignoreCase = true) }
        }

        fun isPrivateConversationTags(tags: String?): Boolean {
            if (tags.isNullOrBlank()) return false
            return tags.split(',').any { it.trim().equals("private", ignoreCase = true) }
        }

        private val PIN_REGEX = Regex("\\d{6}")
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_FAILED_ATTEMPTS = "pin_failed_attempts"
        private const val KEY_LOCKOUT_UNTIL_MS = "pin_lockout_until_ms"
    }
}
