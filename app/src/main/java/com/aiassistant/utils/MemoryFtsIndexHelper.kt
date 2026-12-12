package com.aiassistant.utils

import androidx.sqlite.db.SupportSQLiteDatabase
import com.aiassistant.domain.model.MemoryItem
import java.util.WeakHashMap

/**
 * SQLite FTS 全文检索增强器（P1-5）：
 * - 运行时优先探测 FTS5，若旧版 Android API 26–29 设备未编译 FTS5 模块则无缝降级为 FTS4，零崩溃风险；
 * - 写入前使用 LongTermMemoryEngine.tokenize 预切分中英 2/3-gram 词元，彻底解决 SQLite 默认分词器不支持中文的问题；
 * - 对大规模长期记忆库（> 160 条）先用 SQLite FTS 极速初筛候选集，再交由 M1 BM25 + M2 向量 RRF 精排。
 */
object MemoryFtsIndexHelper {

    private const val FTS_TABLE = "memory_search_fts"

    private val engineByDb = WeakHashMap<SupportSQLiteDatabase, String>() // "fts5" | "fts4"

    fun ensureTable(db: SupportSQLiteDatabase): String {
        synchronized(this) {
            engineByDb[db]?.let { return it }
            val createdFts5 = runCatching {
                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `$FTS_TABLE` USING fts5(memoryId UNINDEXED, scope UNINDEXED, tokens)"
                )
            }.isSuccess
            if (createdFts5) {
                engineByDb[db] = "fts5"
                return "fts5"
            }
            val createdFts4 = runCatching {
                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `$FTS_TABLE` USING fts4(memoryId, scope, tokens, notindexed=memoryId, notindexed=scope)"
                )
            }.isSuccess
            if (createdFts4) {
                engineByDb[db] = "fts4"
                return "fts4"
            }
            // 不永久缓存 unavailable，避免瞬时锁表导致整次进程生命周期丧失 FTS
            return "unavailable"
        }
    }

    fun resetCachedStateForTest() {
        synchronized(this) {
            engineByDb.clear()
        }
    }

    fun upsertMemory(db: SupportSQLiteDatabase, memory: MemoryItem) {
        if (ensureTable(db) == "unavailable") return
        val tokens = buildIndexTokens(memory)
        runCatching {
            val startedTx = !db.inTransaction()
            if (startedTx) db.beginTransactionNonExclusive()
            try {
                db.execSQL("DELETE FROM `$FTS_TABLE` WHERE memoryId = ?", arrayOf(memory.id))
                if (memory.isEnabled && memory.archivedAt == null && tokens.isNotBlank()) {
                    db.execSQL(
                        "INSERT INTO `$FTS_TABLE`(memoryId, scope, tokens) VALUES(?, ?, ?)",
                        arrayOf(memory.id, memory.scope, tokens)
                    )
                }
                if (startedTx) db.setTransactionSuccessful()
            } finally {
                if (startedTx) db.endTransaction()
            }
        }
    }

    fun deleteMemory(db: SupportSQLiteDatabase, memoryId: Long) {
        if (ensureTable(db) == "unavailable") return
        runCatching {
            db.execSQL("DELETE FROM `$FTS_TABLE` WHERE memoryId = ?", arrayOf(memoryId))
        }
    }

    fun rebuildAll(db: SupportSQLiteDatabase, memories: List<MemoryItem>): Int {
        if (ensureTable(db) == "unavailable") return 0
        return runCatching {
            val startedTx = !db.inTransaction()
            if (startedTx) db.beginTransactionNonExclusive()
            try {
                db.execSQL("DELETE FROM `$FTS_TABLE`")
                var count = 0
                for (mem in memories) {
                    if (!mem.isEnabled || mem.archivedAt != null) continue
                    val tokens = buildIndexTokens(mem)
                    if (tokens.isBlank()) continue
                    db.execSQL(
                        "INSERT INTO `$FTS_TABLE`(memoryId, scope, tokens) VALUES(?, ?, ?)",
                        arrayOf(mem.id, mem.scope, tokens)
                    )
                    count++
                }
                if (startedTx) db.setTransactionSuccessful()
                count
            } finally {
                if (startedTx) db.endTransaction()
            }
        }.getOrDefault(0)
    }

    /**
     * 使用 SQLite FTS 检索匹配的记忆 ID 集合（OR 逻辑召回，再交给上层 BM25/RRF 精确排序）。
     * 若 FTS 不可用或索引尚未同步则返回空集合，由调用方无缝回退全量内存 BM25。
     */
    fun searchCandidateIds(
        db: SupportSQLiteDatabase,
        query: String,
        scope: String? = null,
        limit: Int = 120
    ): Set<Long> {
        if (query.isBlank() || ensureTable(db) == "unavailable") return emptySet()
        val queryTerms = LongTermMemoryEngine.tokenizeSet(query, maxTerms = 24)
            .mapNotNull { sanitizeFtsTerm(it) }
            .distinct()
            .take(16)
        if (queryTerms.isEmpty()) return emptySet()

        val matchExpr = queryTerms.joinToString(" OR ") { "\"$it\"" }
        return runCatching {
            val ids = linkedSetOf<Long>()
            val sql = if (scope.isNullOrBlank()) {
                "SELECT memoryId FROM `$FTS_TABLE` WHERE `$FTS_TABLE` MATCH ? LIMIT ?"
            } else {
                "SELECT memoryId FROM `$FTS_TABLE` WHERE `$FTS_TABLE` MATCH ? AND scope = ? LIMIT ?"
            }
            val args: Array<Any> = if (scope.isNullOrBlank()) arrayOf(matchExpr, limit) else arrayOf(matchExpr, scope, limit)
            db.query(sql, args).use { cursor ->
                while (cursor.moveToNext()) {
                    ids += cursor.getLong(0)
                }
            }
            ids
        }.getOrDefault(emptySet())
    }

    private fun buildIndexTokens(memory: MemoryItem): String {
        val text = if (memory.keywords.isNullOrBlank()) memory.content else "${memory.content} ${memory.keywords}"
        return LongTermMemoryEngine.tokenize(text, maxTerms = 180)
            .mapNotNull { sanitizeFtsTerm(it) }
            .distinct()
            .joinToString(" ")
    }

    private fun sanitizeFtsTerm(term: String): String? {
        val clean = term.replace("\"", "").replace("'", "").trim()
        return clean.takeIf { it.length >= 2 }
    }
}
