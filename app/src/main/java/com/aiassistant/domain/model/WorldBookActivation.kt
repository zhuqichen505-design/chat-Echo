package com.aiassistant.domain.model

import com.aiassistant.data.repository.helpers.PromptCacheHelper
import com.aiassistant.data.repository.helpers.TokenEstimationHelper
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * 世界书完全体激活引擎（普通对话与创作对话统一复用）：
 * 1. 向后兼容旧词条（仅主关键词小写包含匹配、默认扫描最近 4 条消息）；
 * 2. 支持次级关键词四逻辑（AND_ANY / NOT_ALL / NOT_ANY / AND_ALL）；
 * 3. 支持正则匹配（/pattern/flags 或 useRegex）、区分大小写、全词边界（matchWholeWords）；
 * 4. 支持概率门（probability 0..100，确定性按轮次哈希抽样或种子）；
 * 5. 支持 Sticky / Cooldown / Delay 时序状态机，并采用 Kelivo 式 SHA-256 historyHash 兼容分支与回滚；
 * 6. 支持多轮递归触发（默认上限 3 轮，尊重 excludeRecursion / preventRecursion / delayUntilRecursion）；
 * 7. 支持多槽位分区输出（Zone 1 静态前缀 / Zone 3 动态尾槽 / @D 深度插槽）与完整命中诊断。
 */
object WorldBookActivation {
    const val DEFAULT_TOKEN_BUDGET = 1500
    const val SCAN_MESSAGE_COUNT = 4
    const val MAX_RECURSION_STEPS = 3
    private const val SCAN_CHARS_PER_MESSAGE = 4000

    enum class Reason(val displayName: String) {
        CONSTANT("常驻激活"),
        KEYWORD("关键词命中"),
        STICKY("粘滞保活"),
        RECURSIVE("递归唤醒"),
        DISABLED("已停用"),
        EMPTY("正文为空"),
        DELAY("开篇延迟未到"),
        COOLDOWN("冷却中"),
        SECONDARY_REJECTED("次级词未满足"),
        PROBABILITY_SKIPPED("未中概率门"),
        NO_MATCH("未命中"),
        OVER_BUDGET("超出预算")
    }

    data class Decision(
        val entry: WorldBookEntry,
        val reason: Reason,
        val matchedKey: String? = null,
        val recursionDepth: Int = 0,
        val remainingStickyTurns: Int = 0,
        val remainingCooldownTurns: Int = 0
    )

    data class DepthInsertion(
        val entry: WorldBookEntry,
        val depth: Int,
        val role: String
    )

    data class Result(
        val entries: List<WorldBookEntry>,
        val decisions: List<Decision>,
        val estimatedTokens: Int,
        val zone1Entries: List<WorldBookEntry> = entries.filter { it.isConstant },
        val zone3Entries: List<WorldBookEntry> = entries.filterNot { it.isConstant },
        val atDepthEntries: List<DepthInsertion> = emptyList(),
        val evaluatedAt: Long = System.currentTimeMillis()
    )

    /** 单个词条在某一历史前缀处的粘滞/冷却记录（绑定 SHA-256 historyHash 实现分支自动继承、回滚自动重置）。 */
    data class EntryTimingRecord(
        val activatedAtTurn: Int,
        val historyCountAtActivation: Int,
        val historyPrefixHash: String
    )

    private val conversationStates = ConcurrentHashMap<Long, ConcurrentHashMap<Long, EntryTimingRecord>>()
    private val compiledRegexCache = object : LinkedHashMap<String, Regex?>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Regex?>?): Boolean = size > 512
    }

    fun clearConversationState(conversationId: Long) {
        conversationStates.remove(conversationId)
    }

    fun latestVariants(messages: List<Message>): List<Message> {
        val groups = messages.filter { !it.variantGroupId.isNullOrBlank() }.groupBy { it.variantGroupId!! }
        val consumed = mutableSetOf<String>()
        return messages.mapNotNull { message ->
            val group = message.variantGroupId
            if (group.isNullOrBlank()) message
            else if (!consumed.add(group)) null
            else groups.getValue(group).maxWithOrNull(compareBy<Message> { it.variantIndex }.thenBy { it.createdAt })
        }
    }

    fun scanText(
        currentMessage: String,
        recentMessages: List<Message> = emptyList(),
        depth: Int = SCAN_MESSAGE_COUNT
    ): String =
        (latestVariants(recentMessages).filter {
            !it.isExcluded && (it.role == "user" || it.role == "assistant") &&
                !com.aiassistant.data.repository.helpers.ChatContextAssemblyHelper.isErrorPlaceholderMessage(it.content)
        }
            .takeLast(depth.coerceAtLeast(0))
            .map { it.content.takeLast(SCAN_CHARS_PER_MESSAGE) } + currentMessage)
            .joinToString("\n")

    /** 向后兼容的基础入口：支持所有静态匹配规则（次级词、正则、全词、递归、概率与多槽位）。 */
    fun select(
        entries: List<WorldBookEntry>,
        text: String,
        tokenBudget: Int = DEFAULT_TOKEN_BUDGET
    ): Result = selectAdvanced(
        entries = entries,
        currentMessage = text,
        historyMessages = emptyList(),
        tokenBudget = tokenBudget,
        conversationId = null,
        commitState = false
    )

    /**
     * 完整激活入口：支持 Sticky/Cooldown/Delay + SHA-256 historyHash + 条目级 scanDepth + 递归 + 多槽位。
     * 仅在真正发送请求时传 commitState = true（预览/估算时传 false，避免污染状态机）。
     */
    fun selectAdvanced(
        entries: List<WorldBookEntry>,
        currentMessage: String,
        historyMessages: List<Message> = emptyList(),
        tokenBudget: Int = DEFAULT_TOKEN_BUDGET,
        conversationId: Long? = null,
        maxRecursionSteps: Int = MAX_RECURSION_STEPS,
        commitState: Boolean = false,
        probabilitySeed: Long? = null
    ): Result {
        if (entries.isEmpty()) return Result(emptyList(), emptyList(), 0, emptyList(), emptyList(), emptyList())

        val usableHistory = latestVariants(historyMessages).filter {
            !it.isExcluded && (it.role == "user" || it.role == "assistant") &&
                !com.aiassistant.data.repository.helpers.ChatContextAssemblyHelper.isErrorPlaceholderMessage(it.content)
        }
        val currentTurnNumber = usableHistory.count { it.role == "user" } + 1
        val historyPairs = usableHistory.map { it.role to it.content }
        val stateMap = conversationId?.takeIf { it > 0L }?.let { id ->
            if (!conversationStates.containsKey(id) && conversationStates.size >= 256) {
                conversationStates.keys.firstOrNull()?.let { conversationStates.remove(it) }
            }
            conversationStates.getOrPut(id) { ConcurrentHashMap() }
        }

        val sorted = entries.sortedWith(
            compareByDescending<WorldBookEntry> { it.isConstant }
                .thenByDescending { it.priority }
                .thenBy { it.bookId }
                .thenBy { it.id }
                .thenBy { it.name }
        )

        val scanCache = HashMap<Int, String>()
        fun getBaseScanText(depth: Int?): String {
            val resolved = (depth ?: SCAN_MESSAGE_COUNT).coerceIn(0, 64)
            return scanCache.getOrPut(resolved) {
                if (usableHistory.isEmpty()) currentMessage
                else (usableHistory.takeLast(resolved).map { it.content.takeLast(SCAN_CHARS_PER_MESSAGE) } + currentMessage)
                    .joinToString("\n")
            }
        }

        val selected = mutableListOf<WorldBookEntry>()
        val selectedIds = mutableSetOf<Long>()
        val decisionMap = LinkedHashMap<Long, Decision>()
        var usedTokens = 0
        val newActivated = mutableListOf<WorldBookEntry>()

        fun tryAdmit(entry: WorldBookEntry, reason: Reason, matchedKey: String?, depth: Int, stickyRem: Int = 0): Boolean {
            val cost = TokenEstimationHelper.estimateTokenCount("- 【${entry.name}】${entry.content.trim()}") + 4
            val headerCost = if (selected.isEmpty()) TokenEstimationHelper.estimateTokenCount("<world_book_lore>\n【世界书设定】\n</world_book_lore>") else 0
            if (usedTokens + cost + headerCost > tokenBudget.coerceAtLeast(0)) {
                decisionMap[entry.id] = Decision(entry, Reason.OVER_BUDGET, matchedKey, recursionDepth = depth)
                return false
            }
            selected += entry
            selectedIds += entry.id
            usedTokens += cost + headerCost
            decisionMap[entry.id] = Decision(
                entry = entry,
                reason = reason,
                matchedKey = matchedKey,
                recursionDepth = depth,
                remainingStickyTurns = stickyRem
            )
            if (reason == Reason.KEYWORD || reason == Reason.RECURSIVE) {
                newActivated += entry
            }
            return true
        }

        fun checkProbability(entry: WorldBookEntry): Boolean {
            val prob = entry.probability.coerceIn(0, 100)
            if (prob >= 100) return true
            if (prob <= 0) return false
            val seed = probabilitySeed ?: (
                (conversationId ?: 0L) * 31L + currentTurnNumber * 131L + entry.id * 997L + currentMessage.hashCode().toLong()
            )
            val roll = (((seed xor (seed ushr 17)) * 0x45d9f3bL) and 0x7fffffffL) % 100L
            return roll < prob.toLong()
        }

        // 第一轮：常驻 + 时序状态（Delay / Sticky / Cooldown）+ 直接扫描
        val deferredForRecursion = mutableListOf<WorldBookEntry>()
        for (entry in sorted) {
            if (!entry.isEnabled) {
                decisionMap[entry.id] = Decision(entry, Reason.DISABLED)
                continue
            }
            if (entry.content.isBlank()) {
                decisionMap[entry.id] = Decision(entry, Reason.EMPTY)
                continue
            }
            if (entry.isConstant) {
                tryAdmit(entry, Reason.CONSTANT, null, depth = 0)
                continue
            }
            if (entry.delay > 0 && currentTurnNumber <= entry.delay) {
                decisionMap[entry.id] = Decision(entry, Reason.DELAY)
                continue
            }

            // 校验分支兼容的历史前缀哈希：回滚或编辑旧消息时自动让旧状态失效
            val timingRecord = stateMap?.get(entry.id)?.takeIf { rec ->
                rec.historyCountAtActivation <= historyPairs.size &&
                    rec.activatedAtTurn < currentTurnNumber &&
                    PromptCacheHelper.computeHistoryHash(historyPairs.take(rec.historyCountAtActivation)) == rec.historyPrefixHash
            }
            if (timingRecord != null) {
                val elapsed = currentTurnNumber - timingRecord.activatedAtTurn
                if (entry.sticky > 0 && elapsed <= entry.sticky) {
                    val remaining = (entry.sticky - elapsed).coerceAtLeast(0)
                    tryAdmit(entry, Reason.STICKY, null, depth = 0, stickyRem = remaining)
                    continue
                }
                if (entry.cooldown > 0 && elapsed <= entry.sticky + entry.cooldown) {
                    val remaining = (entry.sticky + entry.cooldown - elapsed).coerceAtLeast(1)
                    decisionMap[entry.id] = Decision(entry, Reason.COOLDOWN, remainingCooldownTurns = remaining)
                    continue
                }
            }

            if (entry.delayUntilRecursion) {
                deferredForRecursion += entry
                continue
            }

            val baseText = getBaseScanText(entry.scanDepth)
            val primaryHit = findMatchedKey(entry.getKeyList(), baseText, entry)
            if (primaryHit == null) {
                if (!entry.excludeRecursion) deferredForRecursion += entry
                decisionMap[entry.id] = Decision(entry, Reason.NO_MATCH)
                continue
            }
            if (!matchesSecondaryLogic(entry, baseText)) {
                decisionMap[entry.id] = Decision(entry, Reason.SECONDARY_REJECTED, primaryHit)
                continue
            }
            if (!checkProbability(entry)) {
                decisionMap[entry.id] = Decision(entry, Reason.PROBABILITY_SKIPPED, primaryHit)
                continue
            }
            tryAdmit(entry, Reason.KEYWORD, primaryHit, depth = 0)
        }

        // 第 2..N 轮：递归扫描已激活词条的正文内容（尊重 preventRecursion / excludeRecursion / delayUntilRecursion）
        if (maxRecursionSteps > 0 && deferredForRecursion.isNotEmpty() && selected.isNotEmpty()) {
            var frontier = selected.filterNot { it.preventRecursion }
            var step = 1
            while (step <= maxRecursionSteps && frontier.isNotEmpty()) {
                val recurseBuffer = frontier.joinToString("\n") { "${it.name}\n${it.content}" }
                if (recurseBuffer.isBlank()) break
                val newlyAdded = mutableListOf<WorldBookEntry>()
                val iterator = deferredForRecursion.iterator()
                while (iterator.hasNext()) {
                    val entry = iterator.next()
                    if (entry.id in selectedIds) {
                        iterator.remove()
                        continue
                    }
                    if (entry.excludeRecursion) {
                        iterator.remove()
                        continue
                    }
                    val hit = findMatchedKey(entry.getKeyList(), recurseBuffer, entry)
                    if (hit != null) {
                        val combinedText = getBaseScanText(entry.scanDepth) + "\n" + recurseBuffer
                        if (!matchesSecondaryLogic(entry, combinedText)) {
                            decisionMap[entry.id] = Decision(entry, Reason.SECONDARY_REJECTED, hit, recursionDepth = step)
                            continue
                        }
                        if (!checkProbability(entry)) {
                            decisionMap[entry.id] = Decision(entry, Reason.PROBABILITY_SKIPPED, hit, recursionDepth = step)
                            iterator.remove()
                            continue
                        }
                        if (tryAdmit(entry, Reason.RECURSIVE, hit, depth = step)) {
                            if (!entry.preventRecursion) newlyAdded += entry
                        }
                        iterator.remove()
                    }
                }
                frontier = newlyAdded
                step++
            }
        }
        for (stillDeferred in deferredForRecursion) {
            if (stillDeferred.id !in decisionMap) {
                decisionMap[stillDeferred.id] = Decision(stillDeferred, Reason.NO_MATCH)
            }
        }

        // 仅在真正发送时落盘 Sticky/Cooldown 状态快照
        if (commitState && stateMap != null && newActivated.isNotEmpty()) {
            val currentHash = PromptCacheHelper.computeHistoryHash(historyPairs)
            for (entry in newActivated) {
                if (entry.sticky > 0 || entry.cooldown > 0) {
                    stateMap[entry.id] = EntryTimingRecord(
                        activatedAtTurn = currentTurnNumber,
                        historyCountAtActivation = historyPairs.size,
                        historyPrefixHash = currentHash
                    )
                }
            }
        }

        // 多槽位分区：AUTO 默认保持 v2.9.7 缓存友好行为（常驻 -> Zone 1，动态 -> Zone 3）
        val zone1 = mutableListOf<WorldBookEntry>()
        val zone3 = mutableListOf<WorldBookEntry>()
        val atDepth = mutableListOf<DepthInsertion>()
        for (entry in selected) {
            when (WorldBookInsertionPosition.fromCode(entry.insertionPosition)) {
                WorldBookInsertionPosition.ZONE1_STATIC -> zone1 += entry
                WorldBookInsertionPosition.ZONE3_TAIL -> zone3 += entry
                WorldBookInsertionPosition.AT_DEPTH -> atDepth += DepthInsertion(
                    entry = entry,
                    depth = entry.insertionDepth.coerceIn(0, 32),
                    role = entry.insertionRole.lowercase(Locale.ROOT).takeIf { it in setOf("system", "user", "assistant") } ?: "system"
                )
                WorldBookInsertionPosition.AUTO -> {
                    if (entry.isConstant) zone1 += entry else zone3 += entry
                }
            }
        }

        val orderedDecisions = sorted.mapNotNull { decisionMap[it.id] }
        return Result(
            entries = selected,
            decisions = orderedDecisions,
            estimatedTokens = usedTokens,
            zone1Entries = zone1,
            zone3Entries = zone3,
            atDepthEntries = atDepth
        )
    }

    private fun matchesSecondaryLogic(entry: WorldBookEntry, text: String): Boolean {
        val secondaryKeys = entry.getSecondaryKeyList()
        if (secondaryKeys.isEmpty()) return true
        val matchedCount = secondaryKeys.count { key -> matchSingleKey(key, text, entry) }
        return when (WorldBookSelectiveLogic.fromCode(entry.selectiveLogic)) {
            WorldBookSelectiveLogic.AND_ANY -> matchedCount > 0
            WorldBookSelectiveLogic.NOT_ALL -> matchedCount < secondaryKeys.size
            WorldBookSelectiveLogic.NOT_ANY -> matchedCount == 0
            WorldBookSelectiveLogic.AND_ALL -> matchedCount == secondaryKeys.size
        }
    }

    private fun findMatchedKey(keys: List<String>, text: String, entry: WorldBookEntry): String? =
        keys.firstOrNull { key -> matchSingleKey(key, text, entry) }

    private fun matchSingleKey(rawKey: String, text: String, entry: WorldBookEntry): Boolean {
        val key = rawKey.trim()
        if (key.isEmpty()) return false

        // 支持 SillyTavern 内联正则写法 `/pattern/flags` 或条目级 useRegex（受 ReDoS 步数/耗时边界保护）
        val slashRegex = parseSlashRegex(key)
        if (slashRegex != null) {
            val regex = compileCachedRegex(slashRegex.first, slashRegex.second) ?: return false
            return com.aiassistant.utils.BoundedRegex.containsMatchIn(regex, text)
        }
        if (entry.useRegex) {
            val options = if (entry.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            val regex = compileCachedRegex(key, options) ?: return false
            return com.aiassistant.utils.BoundedRegex.containsMatchIn(regex, text)
        }

        if (entry.matchWholeWords && isAsciiWordLike(key)) {
            val escaped = Regex.escape(key)
            val options = if (entry.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            val regex = compileCachedRegex("""(?<![A-Za-z0-9_])$escaped(?![A-Za-z0-9_])""", options) ?: return false
            return com.aiassistant.utils.BoundedRegex.containsMatchIn(regex, text)
        }

        return text.contains(key, ignoreCase = !entry.caseSensitive)
    }

    private fun parseSlashRegex(raw: String): Pair<String, Set<RegexOption>>? {
        if (!raw.startsWith("/") || raw.length < 3) return null
        val lastSlash = raw.lastIndexOf('/')
        if (lastSlash <= 1) return null
        val flags = raw.substring(lastSlash + 1)
        if (flags.any { it !in "imsug" }) return null
        val pattern = raw.substring(1, lastSlash)
        val options = mutableSetOf<RegexOption>()
        if ('i' in flags) options += RegexOption.IGNORE_CASE
        if ('m' in flags) options += RegexOption.MULTILINE
        if ('s' in flags) options += RegexOption.DOT_MATCHES_ALL
        return pattern to options
    }

    private fun isAsciiWordLike(text: String): Boolean =
        text.any { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' } &&
            text.all { it.code < 128 }

    private fun compileCachedRegex(pattern: String, options: Set<RegexOption>): Regex? {
        if (pattern.isEmpty() || pattern.length > com.aiassistant.utils.BoundedRegex.MAX_PATTERN_LENGTH) return null
        val cacheKey = "${options.joinToString(",")}|$pattern"
        synchronized(compiledRegexCache) {
            if (compiledRegexCache.containsKey(cacheKey)) return compiledRegexCache[cacheKey]
        }
        val compiled = runCatching { Regex(pattern, options) }.getOrNull()
        synchronized(compiledRegexCache) {
            compiledRegexCache[cacheKey] = compiled
        }
        return compiled
    }
}
