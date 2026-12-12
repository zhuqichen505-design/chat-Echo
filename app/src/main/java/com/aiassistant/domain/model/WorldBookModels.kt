package com.aiassistant.domain.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 世界书 (Lorebook) - 组织与管理特定世界观、体系或主题的词条集合
 */
@Entity(
    tableName = "world_books",
    indices = [
        Index(value = ["isEnabled"]),
        Index(value = ["createdAt"])
    ]
)
data class WorldBook(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val isEnabled: Boolean = true,
    val tags: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 世界书词条 - 定义具体的名词、设定、地理、人物或规则
 */
@Entity(
    tableName = "world_book_entries",
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["isEnabled"]),
        Index(value = ["isConstant"]),
        Index(value = ["priority"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = WorldBook::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class WorldBookEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val bookId: Long,
    val name: String,                    // 词条名称（如：黄金树、反物质引擎）
    val keys: String,                    // 新条目保存 JSON 数组以保留短语，兼容旧分隔格式
    val content: String,                 // 词条设定内容
    val isEnabled: Boolean = true,       // 是否启用此词条
    val isConstant: Boolean = false,     // 是否常驻激活（即使未匹配到关键词也会注入）
    val priority: Int = 100,             // 同类条目的预算保留顺序，数值越高越优先；不改变消息权限
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // P1-3 世界书完全体扩展字段（均带安全默认值，100% 向前兼容旧词条）
    @ColumnInfo(defaultValue = "''") val secondaryKeys: String = "",
    @ColumnInfo(defaultValue = "'AND_ANY'") val selectiveLogic: String = WorldBookSelectiveLogic.AND_ANY.code,
    @ColumnInfo(defaultValue = "0") val useRegex: Boolean = false,
    @ColumnInfo(defaultValue = "0") val caseSensitive: Boolean = false,
    @ColumnInfo(defaultValue = "0") val matchWholeWords: Boolean = false,
    @ColumnInfo(defaultValue = "100") val probability: Int = 100,
    val scanDepth: Int? = null,
    @ColumnInfo(defaultValue = "0") val sticky: Int = 0,
    @ColumnInfo(defaultValue = "0") val cooldown: Int = 0,
    @ColumnInfo(defaultValue = "0") val delay: Int = 0,
    @ColumnInfo(defaultValue = "0") val excludeRecursion: Boolean = false,
    @ColumnInfo(defaultValue = "0") val preventRecursion: Boolean = false,
    @ColumnInfo(defaultValue = "0") val delayUntilRecursion: Boolean = false,
    @ColumnInfo(defaultValue = "'AUTO'") val insertionPosition: String = WorldBookInsertionPosition.AUTO.code,
    @ColumnInfo(defaultValue = "1") val insertionDepth: Int = 1,
    @ColumnInfo(defaultValue = "'system'") val insertionRole: String = "system",
    // P2-3 Codex 随章节/时间线演进补丁 JSON
    val progressionsJson: String? = null
) {
    /**
     * 获取解析后的关键词列表（默认保留大小写以支持 caseSensitive 与正则，旧调用方兼容）
     */
    fun getKeyList(): List<String> = parseKeyField(keys, preserveCase = caseSensitive || useRegex)

    fun getSecondaryKeyList(): List<String> = parseKeyField(secondaryKeys, preserveCase = caseSensitive || useRegex)

    private fun parseKeyField(rawField: String, preserveCase: Boolean): List<String> {
        if (rawField.isBlank()) return emptyList()
        val encodedKeys = rawField.trimStart()
        val arrayStart = encodedKeys.removePrefix("[").trimStart()
        val importedValues = if (encodedKeys.startsWith("[") && (arrayStart.startsWith('"') || arrayStart == "]")) {
            runCatching {
                com.google.gson.JsonParser.parseString(rawField).asJsonArray.map {
                    require(it.isJsonPrimitive && it.asJsonPrimitive.isString)
                    it.asString
                }
            }.getOrNull()
        } else null
        val values = importedValues ?: rawField.split(',', '，', '、', ';', '；', '\n', '\r', ' ')
        return values.map {
            val trimmed = it.trim()
            val isInlineSlashRegex = trimmed.startsWith("/") && trimmed.lastIndexOf('/') > 1
            if (preserveCase || isInlineSlashRegex) trimmed else trimmed.lowercase(java.util.Locale.ROOT)
        }
            .filter { it.isNotBlank() }
            .distinct()
    }

    /**
     * 检查给定文本是否命中了此词条的主关键词（兼容简单调用；完整规则请走 WorldBookActivation.select）
     */
    fun matchesText(text: String): Boolean {
        if (!isEnabled) return false
        if (isConstant) return true
        val lowerText = text.lowercase(java.util.Locale.ROOT)
        return parseKeyField(keys, preserveCase = false).any { key -> lowerText.contains(key) }
    }
}
