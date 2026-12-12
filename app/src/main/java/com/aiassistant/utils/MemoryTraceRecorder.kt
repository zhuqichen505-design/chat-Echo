package com.aiassistant.utils

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 可观测记忆提取调试追踪器（P1-5，借鉴 Kelivo MemoryTraceRecorder）：
 * 记录每轮 Gatekeeper 门控跳过、SmartAdd 仲裁动作（ADD/MERGE/CONFLICT/SKIP）、归档原因与异常，
 * 供设置页折叠「记忆提取调试日志」查看，排错直观、零性能负担。
 */
object MemoryTraceRecorder {

    private const val MAX_ENTRIES = 80

    data class TraceEntry(
        val id: Long = System.nanoTime(),
        val timestamp: Long = System.currentTimeMillis(),
        val conversationId: Long,
        val stage: String,          // GATEKEEPER / SMART_ADD / WRITE / ERROR
        val decision: String,       // PASS / SKIP / ADD / MERGE / CONFLICT / ARCHIVED / REVIEW_QUEUED / ERROR
        val snippet: String,
        val detail: String,
        val category: String? = null
    )

    private val lock = Any()
    private val entries = ArrayDeque<TraceEntry>(MAX_ENTRIES + 1)
    private val _tracesFlow = MutableStateFlow<List<TraceEntry>>(emptyList())
    val tracesFlow: StateFlow<List<TraceEntry>> = _tracesFlow.asStateFlow()

    fun record(
        conversationId: Long,
        stage: String,
        decision: String,
        snippet: String,
        detail: String,
        category: String? = null
    ) {
        val entry = TraceEntry(
            conversationId = conversationId,
            stage = stage,
            decision = decision,
            snippet = snippet.trim().replace("\n", " ").take(64),
            detail = detail.trim().take(240),
            category = category
        )
        val snapshot = synchronized(lock) {
            entries.addFirst(entry)
            while (entries.size > MAX_ENTRIES) {
                entries.removeLast()
            }
            entries.toList()
        }
        _tracesFlow.value = snapshot
    }

    fun getAll(): List<TraceEntry> = synchronized(lock) { entries.toList() }

    fun clear() {
        synchronized(lock) {
            entries.clear()
        }
        _tracesFlow.value = emptyList()
    }
}
