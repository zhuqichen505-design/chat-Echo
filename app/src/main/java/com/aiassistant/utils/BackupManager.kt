package com.aiassistant.utils

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Environment
import android.util.Log
import android.util.Xml
import androidx.annotation.Keep
import androidx.core.content.FileProvider
import com.aiassistant.BuildConfig
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.domain.model.*
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.*
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupManager {
    private const val DB_NAME = "ai_assistant_database"

    /** A snapshot beyond this size cannot be imported on a phone even row by row. */
    private const val MAX_SNAPSHOT_BYTES = 512L * 1024 * 1024

    /** ZIP 解压安全上限（防 ZIP 炸弹耗尽存储或内存）。 */
    private const val MAX_ZIP_ENTRIES = 8192
    private const val MAX_ZIP_TOTAL_BYTES = 768L * 1024 * 1024
    private const val MAX_IMPORT_URI_BYTES = 768L * 1024 * 1024
    private const val CLIENT_IDENTITY_SALT_KEY = "client_identity_salt"

    /** Restoring below this much free heap fails with a reason instead of dying with an OutOfMemoryError. */
    private const val MIN_RESTORE_HEAP_BYTES = 48L * 1024 * 1024

    /** 手动/自动备份的可选范围控制（默认排除敏感密钥、隐藏对话与大体积附件原文件）。 */
    data class BackupOptions(
        val includeApiKeys: Boolean = false,
        val includeHiddenConversations: Boolean = false,
        val includeAttachments: Boolean = false
    )

    /** Restore outcome carried to the UI; the message is shown instead of a generic failure. */
    sealed interface RestoreResult {
        /** [warning] describes references cleared or rows skipped by a tolerant retry, null when nothing was lost. */
        data class Success(val warning: String? = null) : RestoreResult
        data class Failure(val message: String) : RestoreResult
    }

    private fun getBackupDir(context: Context): File = File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir, "Echo_Backups"
    ).apply { check(exists() || mkdirs()) }

    private fun timestamp() = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.ROOT).format(Date())

    private fun availableHeap(): Long = Runtime.getRuntime().let {
        it.maxMemory() - (it.totalMemory() - it.freeMemory())
    }

    /** Pure pre-check so the guard itself is unit-testable; null means the import may proceed. */
    internal fun guardSnapshot(snapshotBytes: Long, availableHeap: Long): String? = when {
        snapshotBytes <= 0 -> "备份内容为空"
        snapshotBytes > MAX_SNAPSHOT_BYTES -> "备份过大（${snapshotBytes / (1024 * 1024)} MB），请改用单对话备份分批导入"
        availableHeap < MIN_RESTORE_HEAP_BYTES -> "可用内存不足（剩余约 ${availableHeap / (1024 * 1024)} MB），请关闭其他应用后重试"
        else -> null
    }

    fun createBackup(context: Context, options: BackupOptions = BackupOptions()): String? = try {
        runBlocking(Dispatchers.IO) {
            val file = File(getBackupDir(context), "Echo_Backup_${timestamp()}.zip")
            val pending = File(file.path + ".pending")
            try {
                ZipOutputStream(pending.outputStream()).use { zip ->
                    zip.putNextEntry(ZipEntry("snapshot.json"))
                    BackupGraphStore.writeFullSnapshot(
                        database = AppDatabase.getDatabase(context),
                        output = zip.writer(Charsets.UTF_8).buffered(),
                        includeApiKeys = options.includeApiKeys,
                        includeHiddenConversations = options.includeHiddenConversations
                    )
                    zip.closeEntry()
                    context.filesDir.listFiles()?.filter {
                        it.isFile && MediaHistoryBackup.isMediaFile(it.name)
                    }?.forEach { addFileToZip(zip, it, "files/${it.name}") }
                    if (options.includeAttachments) {
                        val attachDir = File(context.filesDir, "attachments")
                        attachDir.listFiles()?.filter {
                            it.isFile && !it.name.endsWith(".tmp")
                        }?.forEach { addFileToZip(zip, it, "files/attachments/${it.name}") }
                    }
                    zip.putNextEntry(ZipEntry("media_history.json"))
                    zip.write(MediaHistoryBackup.exportDeleted(context).toString().toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    val prefs = File(context.applicationInfo.dataDir, "shared_prefs/personalization_settings.xml")
                    if (prefs.exists()) {
                        val sanitizedXml = stripLocalOnlyPrefs(prefs.readText(Charsets.UTF_8))
                        zip.putNextEntry(ZipEntry("shared_prefs/personalization_settings.xml"))
                        zip.write(sanitizedXml.toByteArray(Charsets.UTF_8))
                        zip.closeEntry()
                    }
                    zip.putNextEntry(ZipEntry("backup_info.json"))
                    zip.write(Gson().toJson(BackupInfo(2, System.currentTimeMillis(), BuildConfig.VERSION_NAME,
                        "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")).toByteArray())
                    zip.closeEntry()
                }
                check(pending.renameTo(file)) { "备份文件保存失败" }
                file.absolutePath
            } finally { pending.delete() }
        }
    } catch (e: Exception) {
        Log.e("BackupManager", "createBackup failed", e)
        null
    }

    /** 剥离仅限本机使用的匿名盐值等设备私密字段，避免随备份导出。 */
    internal fun stripLocalOnlyPrefs(xml: String): String =
        xml.replace(
            Regex("""<string\s+name="$CLIENT_IDENTITY_SALT_KEY"[^>]*>[\s\S]*?</string>\s*"""),
            ""
        )

    fun exportBackupToUri(context: Context, uri: Uri, options: BackupOptions = BackupOptions()): Boolean = try {
        val file = createBackup(context, options)
        file != null && context.contentResolver.openOutputStream(uri)?.use { out ->
            File(file).inputStream().use { it.copyTo(out) }; true
        } == true
    } catch (e: Exception) { Log.e("BackupManager", "export failed", e); false }

    fun isJsonBackup(file: File): Boolean = try {
        file.exists() && (file.extension.equals("json", true) || file.reader().use {
            val buffer = CharArray(256)
            val size = it.read(buffer)
            size > 0 && String(buffer, 0, size).trim().removePrefix("\uFEFF").startsWith("{")
        })
    } catch (_: Exception) { false }

    fun createSingleConversationBackup(
        context: Context,
        conversationId: Long,
        includeApiKeys: Boolean = false
    ): String? = try {
        runBlocking(Dispatchers.IO) {
            val database = AppDatabase.getDatabase(context)
            val conversation = database.conversationDao().getConversationById(conversationId)
                ?: return@runBlocking null
            val snapshot = BackupGraphStore.export(
                database = database,
                conversationId = conversationId,
                includeApiKeys = includeApiKeys
            )
            val isHidden = HiddenConversationLock.isHiddenConversationTags(conversation.tags) ||
                HiddenConversationLock.isPrivateConversationTags(conversation.tags)
            val title = if (isHidden) {
                "hidden"
            } else {
                conversation.title.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").take(30).ifBlank { "对话" }
            }
            val file = File(getBackupDir(context), "Echo_Backup_Conv_${title}_${timestamp()}.json")
            val pending = File(file.path + ".pending")
            try {
                pending.writeText(snapshot.toString(), Charsets.UTF_8)
                check(pending.renameTo(file))
                file.absolutePath
            } finally { pending.delete() }
        }
    } catch (e: Exception) { Log.e("BackupManager", "single export failed", e); null }

    /** Only conversations present in the complete snapshot are replaced. */
    fun restoreBackup(context: Context, backupPath: String): RestoreResult = try {
        val file = File(backupPath)
        when {
            !file.isFile -> RestoreResult.Failure("备份文件不存在")
            isJsonBackup(file) -> guardSnapshot(file.length(), availableHeap())?.let { RestoreResult.Failure(it) }
                ?: restoreSnapshotFile(context, file)
            else -> restoreZip(context, file)
        }
    } catch (e: OutOfMemoryError) {
        Log.e("BackupManager", "restoreBackup out of memory", e)
        RestoreResult.Failure("内存不足，备份过大；请改用单对话备份分批导入")
    } catch (e: Exception) {
        Log.e("BackupManager", "restoreBackup failed", e)
        RestoreResult.Failure(e.message?.takeIf { it.isNotBlank() } ?: "导入失败，请确认文件格式有效")
    }

    private fun copyBounded(input: InputStream, output: OutputStream, remainingLimit: Long): Long {
        val buf = ByteArray(16 * 1024)
        var written = 0L
        while (true) {
            val read = input.read(buf)
            if (read < 0) break
            written += read
            require(written <= remainingLimit) { "备份解压体积超出安全上限" }
            output.write(buf, 0, read)
        }
        return written
    }

    private fun restoreZip(context: Context, file: File): RestoreResult {
        declaredSnapshotSize(file)?.let { size ->
            guardSnapshot(size, availableHeap())?.let { return RestoreResult.Failure(it) }
        }
        val temp = File(context.cacheDir, "restore_${UUID.randomUUID()}").apply { check(mkdirs()) }
        try {
            val tempCanonical = temp.canonicalPath
            var entryCount = 0
            var totalExtracted = 0L
            ZipInputStream(file.inputStream()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    entryCount++
                    require(entryCount <= MAX_ZIP_ENTRIES) { "备份条目数量过多，已拒绝解压" }
                    val target = File(temp, entry.name)
                    require(target.canonicalPath.startsWith(tempCanonical + File.separator)) { "无效备份路径" }
                    if (!entry.isDirectory) {
                        target.parentFile?.mkdirs()
                        target.outputStream().use { out ->
                            totalExtracted += copyBounded(zip, out, MAX_ZIP_TOTAL_BYTES - totalExtracted)
                        }
                    }
                    entry = zip.nextEntry
                }
            }
            val snapshot = File(temp, "snapshot.json")
            val legacy = File(temp, "database/$DB_NAME")
            val dbResult = when {
                snapshot.isFile -> {
                    guardSnapshot(snapshot.length(), availableHeap())?.let { return RestoreResult.Failure(it) }
                    restoreSnapshotFile(context, snapshot)
                }
                legacy.isFile -> restoreLegacyDatabase(context, legacy)
                else -> temp.walkTopDown().firstOrNull {
                    it.isFile && it.extension == "json" && it.name != "backup_info.json" && it.name != "media_history.json"
                }?.let {
                    guardSnapshot(it.length(), availableHeap())?.let { msg -> return RestoreResult.Failure(msg) }
                    restoreSnapshotFile(context, it)
                } ?: RestoreResult.Failure("备份中未找到可导入数据")
            }
            if (dbResult is RestoreResult.Success) {
                restoreCompanionFiles(context, temp)
            }
            return dbResult
        } finally { temp.deleteRecursively() }
    }

    /** 恢复随全量 ZIP 打包的媒体资源、可选附件原文件、媒体删除记录与个性化设置（保留本机匿名盐值）。 */
    private fun restoreCompanionFiles(context: Context, extractedRoot: File) {
        val filesSrc = File(extractedRoot, "files")
        if (filesSrc.isDirectory) {
            val filesDirCanonical = runCatching { context.filesDir.canonicalPath }.getOrNull()
            if (filesDirCanonical != null) {
                filesSrc.listFiles()?.forEach { item ->
                    if (item.isFile && MediaHistoryBackup.isMediaFile(item.name)) {
                        val dest = File(context.filesDir, item.name)
                        val destCanonical = runCatching { dest.canonicalPath }.getOrNull()
                        if (destCanonical != null && destCanonical.startsWith(filesDirCanonical + File.separator)) {
                            runCatching { copyFileAtomically(item, dest) }
                        }
                    }
                }
                val attachSrc = File(filesSrc, "attachments")
                if (attachSrc.isDirectory) {
                    val attachDestDir = File(context.filesDir, "attachments").apply { if (!exists()) mkdirs() }
                    val attachCanonical = runCatching { attachDestDir.canonicalPath }.getOrNull()
                    if (attachCanonical != null) {
                        attachSrc.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }?.forEach { item ->
                            val dest = File(attachDestDir, item.name)
                            val destCanonical = runCatching { dest.canonicalPath }.getOrNull()
                            if (destCanonical != null && destCanonical.startsWith(attachCanonical + File.separator)) {
                                runCatching { copyFileAtomically(item, dest) }
                            }
                        }
                    }
                }
            }
        }

        val mediaHistoryFile = File(extractedRoot, "media_history.json")
        if (mediaHistoryFile.isFile) {
            runCatching {
                val parsed = JsonParser.parseString(mediaHistoryFile.readText(Charsets.UTF_8))
                if (parsed.isJsonObject) {
                    MediaHistoryBackup.importDeleted(context, parsed.asJsonObject)
                }
            }.onFailure { Log.w("BackupManager", "Failed to restore media_history.json", it) }
        }

        val prefsFile = File(extractedRoot, "shared_prefs/personalization_settings.xml")
        if (prefsFile.isFile) {
            runCatching {
                restorePersonalizationPrefsFromXml(context, prefsFile)
            }.onFailure { Log.w("BackupManager", "Failed to restore personalization_settings.xml", it) }
        }
    }

    private fun copyFileAtomically(source: File, dest: File) {
        val tmp = File(dest.parentFile, "${dest.name}.restore_tmp")
        try {
            source.inputStream().use { input ->
                tmp.outputStream().use { out -> input.copyTo(out) }
            }
            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    /**
     * 安全解析 Android SharedPreferences XML 并通过 SharedPreferences.Editor 写入：
     * - 彻底规避覆盖磁盘 XML 后内存缓存不刷新的竞态；
     * - 强制忽略 `client_identity_salt`，始终保留本机匿名盐值；
     * - 仅允许读取安全基本类型，拒绝外部实体注入。
     */
    internal fun restorePersonalizationPrefsFromXml(context: Context, xmlFile: File) {
        val prefs = context.applicationContext.getSharedPreferences("personalization_settings", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        }
        xmlFile.inputStream().use { input ->
            parser.setInput(input, "UTF-8")
            var event = parser.eventType
            var currentSetName: String? = null
            var currentSetValues: MutableSet<String>? = null
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name
                        val name = parser.getAttributeValue(null, "name")
                        if (name == CLIENT_IDENTITY_SALT_KEY) {
                            // 跳过仅限本机的盐值
                        } else when (tag) {
                            "string" -> if (currentSetValues != null) {
                                currentSetValues.add(parser.nextText())
                            } else if (!name.isNullOrBlank()) {
                                editor.putString(name, parser.nextText())
                            }
                            "boolean" -> if (!name.isNullOrBlank()) {
                                parser.getAttributeValue(null, "value")?.toBooleanStrictOrNull()?.let {
                                    editor.putBoolean(name, it)
                                }
                            }
                            "int" -> if (!name.isNullOrBlank()) {
                                parser.getAttributeValue(null, "value")?.toIntOrNull()?.let {
                                    editor.putInt(name, it)
                                }
                            }
                            "long" -> if (!name.isNullOrBlank()) {
                                parser.getAttributeValue(null, "value")?.toLongOrNull()?.let {
                                    editor.putLong(name, it)
                                }
                            }
                            "float" -> if (!name.isNullOrBlank()) {
                                parser.getAttributeValue(null, "value")?.toFloatOrNull()?.let {
                                    editor.putFloat(name, it)
                                }
                            }
                            "set" -> if (!name.isNullOrBlank()) {
                                currentSetName = name
                                currentSetValues = LinkedHashSet()
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "set" && currentSetName != null && currentSetValues != null) {
                            editor.putStringSet(currentSetName, currentSetValues)
                            currentSetName = null
                            currentSetValues = null
                        }
                    }
                }
                event = parser.next()
            }
        }
        editor.commit()
    }

    /** Uncompressed size recorded in the ZIP directory, read before anything is extracted. */
    private fun declaredSnapshotSize(file: File): Long? = try {
        ZipFile(file).use { zip -> zip.getEntry("snapshot.json")?.size?.takeIf { it > 0 } }
    } catch (e: Exception) { Log.e("BackupManager", "cannot read zip directory", e); null }

    /** Streams the snapshot from disk so a large backup never becomes one string or one JSON tree. */
    private fun restoreSnapshotFile(context: Context, file: File): RestoreResult = try {
        val report = runBlocking(Dispatchers.IO) {
            val database = AppDatabase.getDatabase(context)
            try {
                BackupGraphStore.restoreStream(database, openReader = { file.reader(Charsets.UTF_8) })
            } catch (e: IllegalStateException) {
                // Columns such as api_usage_stats.apiConfigId carry no foreign key, so a device can keep
                // references to rows deleted earlier. Retry once, clearing those links instead of failing.
                if (e.message?.startsWith("备份关联缺失") != true) throw e
                Log.w("BackupManager", "snapshot has dangling references, retrying tolerantly", e)
                BackupGraphStore.restoreStream(database, openReader = { file.reader(Charsets.UTF_8) }, tolerant = true)
            }
        }
        RestoreResult.Success(report.describe())
    } catch (e: OutOfMemoryError) {
        throw e
    } catch (e: Exception) {
        Log.e("BackupManager", "stream restore failed", e)
        RestoreResult.Failure(e.message?.takeIf { it.isNotBlank() } ?: "导入失败，请确认文件格式有效")
    }

    private fun restoreLegacyDatabase(context: Context, legacy: File): RestoreResult = try {
        runBlocking(Dispatchers.IO) {
            SQLiteDatabase.openDatabase(legacy.path, null, SQLiteDatabase.OPEN_READWRITE).use { old ->
                old.rawQuery("PRAGMA integrity_check", null).use { check(it.moveToFirst() && it.getString(0) == "ok") }
                BackupGraphStore.restore(AppDatabase.getDatabase(context), BackupGraphStore.legacy(old))
            }
        }
        RestoreResult.Success()
    } catch (e: OutOfMemoryError) {
        throw e
    } catch (e: Exception) {
        Log.e("BackupManager", "legacy restore failed", e)
        RestoreResult.Failure(e.message?.takeIf { it.isNotBlank() } ?: "旧版备份恢复失败")
    }

    fun restoreSingleConversationFromJson(context: Context, jsonString: String): Boolean = try {
        runBlocking(Dispatchers.IO) {
            val json = jsonString.trim().removePrefix("\uFEFF")
            val root = JsonParser.parseString(json).asJsonObject
            val snapshot = if (root.get("formatVersion")?.asInt == 2) root else BackupGraphStore.legacySingle(json)
            BackupGraphStore.restore(AppDatabase.getDatabase(context), snapshot)
            true
        }
    } catch (e: Exception) { Log.e("BackupManager", "JSON restore failed", e); false }

    fun restoreBackupFromUri(context: Context, uri: Uri): RestoreResult = try {
        val file = File(context.cacheDir, "import_${UUID.randomUUID()}")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { out -> copyBounded(input, out, MAX_IMPORT_URI_BYTES) }
            } ?: error("无法读取备份文件")
            restoreBackup(context, file.path)
        } finally { file.delete() }
    } catch (e: OutOfMemoryError) {
        Log.e("BackupManager", "URI restore out of memory", e)
        RestoreResult.Failure("内存不足，备份过大；请改用单对话备份分批导入")
    } catch (e: Exception) {
        Log.e("BackupManager", "URI restore failed", e)
        RestoreResult.Failure(e.message?.takeIf { it.isNotBlank() } ?: "导入失败，请确认文件格式有效")
    }

    fun getBackupList(context: Context): List<BackupItem> = getBackupDir(context).listFiles()
        ?.filter { it.isFile && it.extension.lowercase() in setOf("zip", "json") }
        ?.map { BackupItem(it.name, it.absolutePath, it.length(), it.lastModified()) }
        ?.sortedByDescending { it.lastModified }.orEmpty()

    fun deleteBackup(backupPath: String): Boolean = try { File(backupPath).delete() } catch (_: Exception) { false }

    fun shareBackup(context: Context, backupPath: String) {
        try {
            val file = File(backupPath)
            if (!file.exists()) return
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (file.extension.equals("json", true)) "application/json" else "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "分享备份文件"))
        } catch (e: Exception) { Log.e("BackupManager", "share failed", e) }
    }

    fun autoBackup(context: Context) {
        try {
            val backups = getBackupList(context).filter { it.fileName.endsWith(".zip") }
            val day = SimpleDateFormat("yyyyMMdd", Locale.ROOT)
            val safeAutoOptions = BackupOptions(
                includeApiKeys = false,
                includeHiddenConversations = false,
                includeAttachments = false
            )
            if (backups.firstOrNull()?.let { day.format(Date(it.lastModified)) } != day.format(Date()) &&
                createBackup(context, safeAutoOptions) != null
            ) {
                backups.drop(4).forEach { deleteBackup(it.filePath) }
            }
        } catch (e: Exception) { Log.e("BackupManager", "autoBackup failed", e) }
    }

    private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    @Keep
    data class SingleConversationExport(
        @SerializedName("formatVersion") val formatVersion: Int = 1,
        @SerializedName("type") val type: String = "single_conversation",
        @SerializedName("exportedAt") val exportedAt: Long = System.currentTimeMillis(),
        @SerializedName("appVersion") val appVersion: String = BuildConfig.VERSION_NAME,
        @SerializedName("conversation") val conversation: Conversation? = null,
        @SerializedName("messages") val messages: List<Message>? = emptyList(),
        @SerializedName("roleplaySession") val roleplaySession: RoleplaySession? = null,
        @SerializedName("characterProfile") val characterProfile: CharacterProfile? = null,
        @SerializedName("roleplayScenario") val roleplayScenario: RoleplayScenario? = null,
        @SerializedName("roleplayMemories") val roleplayMemories: List<RoleplayMemory>? = emptyList(),
        @SerializedName("timelineNodes") val timelineNodes: List<TimelineNode>? = emptyList(),
        @SerializedName("sessionMemories", alternate = ["sessionSettings", "conversationMemories", "conversationSettings"])
        val sessionMemories: List<MemoryItem>? = emptyList()
    )

    @Keep
    data class BackupInfo(
        @SerializedName("version") val version: Int,
        @SerializedName("timestamp") val timestamp: Long,
        @SerializedName("appVersion") val appVersion: String,
        @SerializedName("deviceInfo") val deviceInfo: String,
        @SerializedName("includeRoleplayData") val includeRoleplayData: Boolean = true,
        @SerializedName("roleplayCharacterCount") val roleplayCharacterCount: Int = 0,
        @SerializedName("roleplayScenarioCount") val roleplayScenarioCount: Int = 0,
        @SerializedName("roleplaySessionCount") val roleplaySessionCount: Int = 0
    )

    @Keep
    data class BackupItem(val fileName: String, val filePath: String, val fileSize: Long, val lastModified: Long)
}
