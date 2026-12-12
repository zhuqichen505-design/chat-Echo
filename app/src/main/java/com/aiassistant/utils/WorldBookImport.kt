package com.aiassistant.utils

import com.aiassistant.domain.model.WorldBook
import com.aiassistant.domain.model.WorldBookEntry
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import java.io.StringReader
import java.math.BigDecimal

enum class WorldBookImportFormat(val displayName: String) {
    SILLY_TAVERN("SillyTavern 世界书"),
    CHARACTER_BOOK("Character Book 世界书"),
    EMBEDDED_CHARACTER_BOOK("角色卡内嵌世界书")
}

data class WorldBookImportEntry(
    val draft: WorldBookEntry,
    val warnings: List<String>,
    val unsupportedFields: List<String>
)

class WorldBookImportReport internal constructor(
    val format: WorldBookImportFormat,
    val name: String,
    val description: String,
    val entries: List<WorldBookImportEntry>,
    val warnings: List<String>,
    val unsupportedFields: List<String>
) {
    val requiresCompatibilityConfirmation: Boolean get() = warnings.isNotEmpty()
    val disabledEntryCount: Int get() = entries.count { !it.draft.isEnabled }
}

/** Only an explicitly prepared report can reach the transactional import API. */
class PreparedWorldBookImport internal constructor(
    val book: WorldBook,
    val entries: List<WorldBookEntry>
)

/** Basic-content import, not a lossless implementation of every external lorebook dialect. */
object WorldBookImport {
    const val MAX_JSON_BYTES = 2 * 1024 * 1024
    const val MAX_ENTRIES = 2000
    private const val MAX_NESTING = 32
    private const val MAX_JSON_NODES = 100_000

    fun parse(json: String, fallbackName: String = "导入的世界书"): WorldBookImportReport {
        require(json.isNotBlank()) { "世界书文件为空" }
        require(json.length <= MAX_JSON_BYTES && json.toByteArray(Charsets.UTF_8).size <= MAX_JSON_BYTES) {
            "世界书文件不能超过 2 MiB"
        }
        val root = parseStrictJson(json)
        require(root.isJsonObject) { "世界书根节点必须是 JSON 对象" }
        val rootObject = root.asJsonObject
        val embedded = when {
            rootObject.has("character_book") -> rootObject.get("character_book")
            rootObject.get("data")?.isJsonObject == true -> rootObject.getAsJsonObject("data").get("character_book")
            else -> null
        }
        val book = if (embedded != null) {
            require(embedded.isJsonObject) { "character_book 必须是对象" }
            embedded.asJsonObject
        } else rootObject
        val container = book.get("entries")
        require(container != null && (container.isJsonObject || container.isJsonArray)) {
            "未找到受支持的 entries 对象或数组；仅导入世界书，不导入角色卡的其他内容"
        }
        val format = when {
            embedded != null -> WorldBookImportFormat.EMBEDDED_CHARACTER_BOOK
            container.isJsonArray -> WorldBookImportFormat.CHARACTER_BOOK
            else -> WorldBookImportFormat.SILLY_TAVERN
        }
        val sourceEntries = if (container.isJsonArray) container.asJsonArray.toList()
        else container.asJsonObject.entrySet().map { it.value }
        require(sourceEntries.isNotEmpty()) { "世界书没有词条" }
        require(sourceEntries.size <= MAX_ENTRIES) { "世界书最多支持 $MAX_ENTRIES 个词条" }

        val bookWarnings = mutableListOf<String>()
        val unsupportedBook = mutableListOf<String>()
        val basicBookFields = setOf("name", "description", "entries", "extensions")
        for ((field, _) in book.entrySet()) {
            if (field !in basicBookFields) unsupportedBook += field
        }
        val bookExtensions = book.get("extensions")
        if (bookExtensions != null && !bookExtensions.isJsonNull) {
            require(bookExtensions.isJsonObject) { "世界书 extensions 必须是对象" }
            unsupportedBook += bookExtensions.asJsonObject.keySet().map { "extensions.$it" }
        }
        if (unsupportedBook.isNotEmpty()) {
            bookWarnings += "书级设置未应用：${unsupportedBook.joinToString("、")}；相关原始字段不会保存，所有词条默认停用，请检查后启用"
        }
        if (embedded != null) bookWarnings += "仅提取角色卡内的世界书；角色、提示词及其他卡片数据不会导入"

        val parsed = sourceEntries.mapIndexed { index, value ->
            require(value.isJsonObject) { "第 ${index + 1} 个词条必须是对象" }
            parseEntry(value.asJsonObject, index, unsupportedBook.isNotEmpty())
        }
        val allWarnings = bookWarnings + parsed.flatMapIndexed { index, entry ->
            entry.warnings.map { "第 ${index + 1} 条：$it" }
        }
        return WorldBookImportReport(
            format = format,
            name = readString(book, "name")?.trim()?.takeIf { it.isNotBlank() }
                ?: fallbackName.trim().ifBlank { "导入的世界书" },
            description = readString(book, "description").orEmpty(),
            entries = parsed.toList(),
            warnings = allWarnings.distinct(),
            unsupportedFields = (unsupportedBook + parsed.flatMap { it.unsupportedFields }).distinct()
        )
    }

    /** Acceptance never enables unsupported entries or the imported book automatically. */
    fun prepare(
        report: WorldBookImportReport,
        acceptCompatibilityLoss: Boolean = false
    ): PreparedWorldBookImport {
        require(!report.requiresCompatibilityConfirmation || acceptCompatibilityLoss) {
            "请先确认兼容提示：未支持的字段不会保存，受影响词条保持停用"
        }
        require(report.entries.isNotEmpty() && report.entries.size <= MAX_ENTRIES) { "没有可导入的词条" }
        return PreparedWorldBookImport(
            book = WorldBook(name = report.name, description = report.description, isEnabled = false),
            entries = report.entries.map { it.draft.copy(id = 0, bookId = 0) }
        )
    }

    private fun parseEntry(obj: JsonObject, index: Int, disableForBookSettings: Boolean): WorldBookImportEntry {
        val prefix = "第 ${index + 1} 个词条"
        val content = readString(obj, "content")
        require(!content.isNullOrBlank()) { "$prefix 的 content 必须是非空字符串" }
        val keys = readKeys(obj, if (obj.has("keys")) "keys" else "key")
        val constant = readBoolean(obj, "constant") ?: false
        val sourceEnabled = readBoolean(obj, "enabled") ?: true
        val sourceDisabled = readBoolean(obj, "disable") ?: false
        val enabled = sourceEnabled && !sourceDisabled
        val warnings = mutableListOf<String>()
        val unsupported = mutableListOf<String>()
        var disable = disableForBookSettings
        val baseFields = setOf(
            "uid", "id", "name", "comment", "content", "key", "keys", "constant", "enabled", "disable",
            "order", "insertion_order", "priority", "extensions", "displayIndex", "addMemo",
            // P1-3 完全体世界书已原生支持字段（无损导入导出）
            "keysecondary", "secondary_keys", "selective", "selectiveLogic", "selective_logic",
            "useRegex", "use_regex", "regex", "caseSensitive", "case_sensitive",
            "matchWholeWords", "match_whole_words", "probability", "useProbability", "use_probability",
            "scanDepth", "scan_depth", "sticky", "cooldown", "delay",
            "excludeRecursion", "exclude_recursion", "preventRecursion", "prevent_recursion",
            "delayUntilRecursion", "delay_until_recursion",
            "position", "depth", "role"
        )
        val supportedExtensionFields = setOf(
            "position", "depth", "role", "probability", "useProbability", "use_probability",
            "selectiveLogic", "selective_logic", "case_sensitive", "caseSensitive",
            "match_whole_words", "matchWholeWords", "scan_depth", "scanDepth",
            "sticky", "cooldown", "delay", "exclude_recursion", "excludeRecursion",
            "prevent_recursion", "preventRecursion", "delay_until_recursion", "delayUntilRecursion",
            "use_regex", "useRegex"
        )
        for ((field, value) in obj.entrySet()) {
            if (field !in baseFields && !isNeutralSetting(field, value, obj)) unsupported += field
        }
        val extensions = obj.get("extensions")
        val extObj = if (extensions != null && !extensions.isJsonNull) {
            require(extensions.isJsonObject) { "$prefix 的 extensions 必须是对象" }
            extensions.asJsonObject
        } else null
        if (extObj != null) {
            for ((field, value) in extObj.entrySet()) {
                if (field !in supportedExtensionFields && !isNeutralSetting(field, value, extObj)) {
                    unsupported += "extensions.$field"
                }
            }
        }
        // @@ 装饰器脚本仍属未支持脚本语法；Echo 已支持 {{char}}/{{user}}/{{getvar}} 等统一宏与正则关键词
        if (content.lineSequence().any { it.trimStart().startsWith("@@") }) {
            unsupported += "装饰器脚本语法"
        }
        if (obj.has("key") && obj.has("keys") && readKeys(obj, "key") != keys) {
            unsupported += "key/keys 冲突"
        }
        if (unsupported.isNotEmpty()) {
            disable = true
            warnings += "未支持 ${unsupported.joinToString("、")}；其余已支持字段已保留，词条默认停用"
        }
        if (!constant && keys.isEmpty()) {
            disable = true
            warnings += "缺少触发关键词且不是常驻词条，默认停用"
        }
        val insertionOrder = readInt(obj, "insertion_order")
        val nativeOrder = readInt(obj, "order")
        val order = insertionOrder ?: nativeOrder
        val priority = readInt(obj, "priority") ?: order ?: 100
        if (order != null) {
            warnings += "外部插入顺序已映射为预算保留优先级"
        }

        fun readBoolFromEither(vararg names: String): Boolean? {
            for (n in names) {
                readBoolean(obj, n)?.let { return it }
                extObj?.let { readBoolean(it, n) }?.let { return it }
            }
            return null
        }
        fun readIntFromEither(vararg names: String): Int? {
            for (n in names) {
                val v1 = obj.get(n)
                if (v1 != null && !v1.isJsonNull && v1.isJsonPrimitive && v1.asJsonPrimitive.isNumber) {
                    readInt(obj, n)?.let { return it }
                }
                val v2 = extObj?.get(n)
                if (v2 != null && !v2.isJsonNull && v2.isJsonPrimitive && v2.asJsonPrimitive.isNumber) {
                    extObj.let { readInt(it, n) }?.let { return it }
                }
            }
            return null
        }
        fun readStrFromEither(vararg names: String): String? {
            for (n in names) {
                val v1 = obj.get(n)
                if (v1 != null && !v1.isJsonNull && v1.isJsonPrimitive && v1.asJsonPrimitive.isString) {
                    readString(obj, n)?.let { return it }
                }
                val v2 = extObj?.get(n)
                if (v2 != null && !v2.isJsonNull && v2.isJsonPrimitive && v2.asJsonPrimitive.isString) {
                    extObj.let { readString(it, n) }?.let { return it }
                }
            }
            return null
        }

        val secondaryKeyList = when {
            obj.has("keysecondary") -> readKeys(obj, "keysecondary")
            obj.has("secondary_keys") -> readKeys(obj, "secondary_keys")
            else -> emptyList()
        }
        val selectiveEnabled = readBoolFromEither("selective") ?: secondaryKeyList.isNotEmpty()
        val effectiveSecondaryJson = if (selectiveEnabled && secondaryKeyList.isNotEmpty()) {
            JsonArray().apply { secondaryKeyList.forEach { add(it) } }.toString()
        } else ""

        val selectiveLogicInt = readIntFromEither("selectiveLogic", "selective_logic")
        val selectiveLogicStr = readStrFromEither("selectiveLogic", "selective_logic")
        val selectiveLogic = when {
            selectiveLogicInt != null -> com.aiassistant.domain.model.WorldBookSelectiveLogic.fromStInt(selectiveLogicInt).code
            selectiveLogicStr != null -> com.aiassistant.domain.model.WorldBookSelectiveLogic.fromCode(selectiveLogicStr).code
            else -> com.aiassistant.domain.model.WorldBookSelectiveLogic.AND_ANY.code
        }

        // 仅当全部关键词均为内联 /pattern/flags 时才自动启用词条级 useRegex；
        // 混合普通文本关键词（如 "C++"）与内联正则时，由 WorldBookActivation 按键级别单独解析正则，不误伤普通关键词。
        val allKeysAreInlineRegex = keys.isNotEmpty() && keys.all { key ->
            val trimmed = key.trim()
            trimmed.length >= 3 && trimmed.startsWith("/") && trimmed.lastIndexOf('/') > 0
        }
        val useRegex = readBoolFromEither("useRegex", "use_regex", "regex") ?: allKeysAreInlineRegex
        val caseSensitive = readBoolFromEither("caseSensitive", "case_sensitive") ?: false
        val matchWholeWords = readBoolFromEither("matchWholeWords", "match_whole_words") ?: false
        val useProbability = readBoolFromEither("useProbability", "use_probability") ?: true
        val rawProb = readIntFromEither("probability") ?: 100
        val probability = if (useProbability) rawProb.coerceIn(0, 100) else 100
        val scanDepth = readIntFromEither("scanDepth", "scan_depth")?.takeIf { it > 0 }?.coerceAtMost(64)
        val sticky = (readIntFromEither("sticky") ?: 0).coerceIn(0, 64)
        val cooldown = (readIntFromEither("cooldown") ?: 0).coerceIn(0, 64)
        val delay = (readIntFromEither("delay") ?: 0).coerceIn(0, 64)
        val excludeRecursion = readBoolFromEither("excludeRecursion", "exclude_recursion") ?: false
        val preventRecursion = readBoolFromEither("preventRecursion", "prevent_recursion") ?: false
        val delayUntilRecursion = readBoolFromEither("delayUntilRecursion", "delay_until_recursion") ?: false

        val posInt = readIntFromEither("position")
        val posStr = readStrFromEither("position")
        val insertionPosition = when {
            posInt == 4 || posStr.equals("at_depth", ignoreCase = true) || posStr.equals("AT_DEPTH", ignoreCase = true) ->
                com.aiassistant.domain.model.WorldBookInsertionPosition.AT_DEPTH.code
            posInt in listOf(0, 1) || posStr.equals("before_char", ignoreCase = true) || posStr.equals("ZONE1_STATIC", ignoreCase = true) ->
                if (constant) com.aiassistant.domain.model.WorldBookInsertionPosition.ZONE1_STATIC.code
                else com.aiassistant.domain.model.WorldBookInsertionPosition.AUTO.code
            posStr.equals("ZONE3_TAIL", ignoreCase = true) ->
                com.aiassistant.domain.model.WorldBookInsertionPosition.ZONE3_TAIL.code
            else -> com.aiassistant.domain.model.WorldBookInsertionPosition.AUTO.code
        }
        val insertionDepth = (readIntFromEither("depth") ?: 1).coerceIn(0, 32)
        val roleInt = readIntFromEither("role")
        val roleStr = readStrFromEither("role")
        val insertionRole = when {
            roleInt == 1 || roleStr.equals("user", ignoreCase = true) -> "user"
            roleInt == 2 || roleStr.equals("assistant", ignoreCase = true) -> "assistant"
            else -> "system"
        }

        val keyJson = JsonArray().apply { keys.forEach { add(it) } }.toString()
        val title = readString(obj, "name")?.takeIf { it.isNotBlank() }
            ?: readString(obj, "comment")?.takeIf { it.isNotBlank() }
            ?: keys.firstOrNull() ?: "词条 ${index + 1}"
        return WorldBookImportEntry(
            draft = WorldBookEntry(
                bookId = 0,
                name = title,
                keys = keyJson,
                content = content,
                isEnabled = enabled && !disable,
                isConstant = constant,
                priority = priority,
                secondaryKeys = effectiveSecondaryJson,
                selectiveLogic = selectiveLogic,
                useRegex = useRegex,
                caseSensitive = caseSensitive,
                matchWholeWords = matchWholeWords,
                probability = probability,
                scanDepth = scanDepth,
                sticky = sticky,
                cooldown = cooldown,
                delay = delay,
                excludeRecursion = excludeRecursion,
                preventRecursion = preventRecursion,
                delayUntilRecursion = delayUntilRecursion,
                insertionPosition = insertionPosition,
                insertionDepth = insertionDepth,
                insertionRole = insertionRole
            ),
            warnings = warnings.toList(), unsupportedFields = unsupported.distinct()
        )
    }

    /** 无损导出为 SillyTavern 兼容 JSON，完整保留次级词、正则、Sticky/Cooldown/Delay、递归与 @D 深度字段。 */
    fun exportToSillyTavernJson(book: WorldBook, entries: List<WorldBookEntry>): String {
        val root = JsonObject()
        root.addProperty("name", book.name)
        root.addProperty("description", book.description)
        val entriesObj = JsonObject()
        entries.forEachIndexed { idx, entry ->
            val obj = JsonObject()
            obj.addProperty("uid", idx)
            obj.addProperty("comment", entry.name)
            obj.add("key", JsonArray().apply { entry.getKeyList().forEach { add(it) } })
            val sec = entry.getSecondaryKeyList()
            obj.add("keysecondary", JsonArray().apply { sec.forEach { add(it) } })
            obj.addProperty("selective", sec.isNotEmpty())
            obj.addProperty(
                "selectiveLogic",
                com.aiassistant.domain.model.WorldBookSelectiveLogic.toStInt(
                    com.aiassistant.domain.model.WorldBookSelectiveLogic.fromCode(entry.selectiveLogic)
                )
            )
            obj.addProperty("content", entry.content)
            obj.addProperty("constant", entry.isConstant)
            obj.addProperty("disable", !entry.isEnabled)
            obj.addProperty("order", entry.priority)
            obj.addProperty("useRegex", entry.useRegex)
            obj.addProperty("caseSensitive", entry.caseSensitive)
            obj.addProperty("matchWholeWords", entry.matchWholeWords)
            obj.addProperty("probability", entry.probability)
            obj.addProperty("useProbability", entry.probability < 100)
            entry.scanDepth?.let { obj.addProperty("scanDepth", it) }
            obj.addProperty("sticky", entry.sticky)
            obj.addProperty("cooldown", entry.cooldown)
            obj.addProperty("delay", entry.delay)
            obj.addProperty("excludeRecursion", entry.excludeRecursion)
            obj.addProperty("preventRecursion", entry.preventRecursion)
            obj.addProperty("delayUntilRecursion", entry.delayUntilRecursion)
            val pos = com.aiassistant.domain.model.WorldBookInsertionPosition.fromCode(entry.insertionPosition)
            if (pos == com.aiassistant.domain.model.WorldBookInsertionPosition.AT_DEPTH) {
                obj.addProperty("position", 4)
                obj.addProperty("depth", entry.insertionDepth)
                obj.addProperty("role", when (entry.insertionRole) { "user" -> 1; "assistant" -> 2; else -> 0 })
            }
            entriesObj.add(idx.toString(), obj)
        }
        root.add("entries", entriesObj)
        return com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(root)
    }

    private fun isNeutralSetting(field: String, value: JsonElement, owner: JsonObject): Boolean {
        if (value.isJsonNull) return field in nullableSettings
        if (field in falseSettings) return value.isJsonPrimitive && value.asJsonPrimitive.isBoolean && !value.asBoolean
        if (field in emptyArraySettings) return value.isJsonArray && value.asJsonArray.size() == 0
        if (field == "selective") {
            val secondary = owner.get("keysecondary") ?: owner.get("secondary_keys")
            return value.isJsonPrimitive && value.asJsonPrimitive.isBoolean &&
                (!value.asBoolean || secondary == null || (secondary.isJsonArray && secondary.asJsonArray.size() == 0))
        }
        if (field == "probability") return value.isJsonPrimitive && value.asJsonPrimitive.isNumber && value.asDouble == 100.0
        if (field == "useProbability") return value.isJsonPrimitive && value.asJsonPrimitive.isBoolean
        if (field in setOf("sticky", "cooldown", "delay", "selectiveLogic")) {
            return value.isJsonPrimitive && value.asJsonPrimitive.isNumber && value.asDouble == 0.0
        }
        return false
    }

    private val falseSettings = setOf(
        "caseSensitive", "case_sensitive", "matchWholeWords", "match_whole_words", "vectorized",
        "excludeRecursion", "exclude_recursion", "preventRecursion", "prevent_recursion",
        "delayUntilRecursion", "delay_until_recursion", "ignoreBudget", "ignore_budget"
    )
    private val emptyArraySettings = setOf("keysecondary", "secondary_keys", "triggers")
    private val nullableSettings = falseSettings + emptyArraySettings + setOf("scanDepth", "scan_depth", "sticky", "cooldown", "delay")

    private fun readString(obj: JsonObject, key: String): String? {
        val value = obj.get(key) ?: return null
        if (value.isJsonNull) return null
        require(value.isJsonPrimitive && value.asJsonPrimitive.isString) { "$key 必须是字符串" }
        return value.asString
    }

    private fun readBoolean(obj: JsonObject, key: String): Boolean? {
        val value = obj.get(key) ?: return null
        if (value.isJsonNull) return null
        require(value.isJsonPrimitive && value.asJsonPrimitive.isBoolean) { "$key 必须是布尔值" }
        return value.asBoolean
    }

    private fun readInt(obj: JsonObject, key: String): Int? {
        val value = obj.get(key) ?: return null
        if (value.isJsonNull) return null
        require(value.isJsonPrimitive && value.asJsonPrimitive.isNumber) { "$key 必须是整数" }
        return try { value.asBigDecimal.intValueExact() }
        catch (_: ArithmeticException) { throw IllegalArgumentException("$key 超出整数范围或不是整数") }
    }

    private fun readKeys(obj: JsonObject, key: String): List<String> {
        val value = obj.get(key) ?: return emptyList()
        if (value.isJsonNull) return emptyList()
        require(value.isJsonArray) { "$key 必须是字符串数组" }
        require(value.asJsonArray.size() <= 256) { "单个词条最多支持 256 个关键词" }
        return value.asJsonArray.map {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isString) { "$key 中的关键词必须是字符串" }
            it.asString.trim()
        }.filter { it.isNotBlank() }.distinct()
    }

    /** Gson's JsonParser is lenient; read tokens explicitly to reject malformed and duplicate keys. */
    private fun parseStrictJson(json: String): JsonElement {
        var nodes = 0
        fun read(reader: JsonReader, depth: Int): JsonElement {
            require(depth <= MAX_NESTING && ++nodes <= MAX_JSON_NODES) { "JSON 嵌套或节点数量过多" }
            return when (reader.peek()) {
                JsonToken.BEGIN_OBJECT -> JsonObject().apply {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        val name = reader.nextName()
                        require(!has(name)) { "JSON 存在重复字段，请先修正文件" }
                        add(name, read(reader, depth + 1))
                    }
                    reader.endObject()
                }
                JsonToken.BEGIN_ARRAY -> JsonArray().apply {
                    reader.beginArray()
                    while (reader.hasNext()) add(read(reader, depth + 1))
                    reader.endArray()
                }
                JsonToken.STRING -> JsonPrimitive(reader.nextString())
                JsonToken.NUMBER -> {
                    val number = reader.nextString()
                    require(number.length <= 64) { "JSON 数字过长" }
                    JsonPrimitive(BigDecimal(number))
                }
                JsonToken.BOOLEAN -> JsonPrimitive(reader.nextBoolean())
                JsonToken.NULL -> { reader.nextNull(); JsonNull.INSTANCE }
                else -> throw IllegalArgumentException("JSON 格式不正确")
            }
        }
        return try {
            JsonReader(StringReader(json.removePrefix("\uFEFF"))).use { reader ->
                reader.isLenient = false
                val result = read(reader, 0)
                require(reader.peek() == JsonToken.END_DOCUMENT) { "JSON 结束后还有额外内容" }
                result
            }
        } catch (error: IllegalArgumentException) {
            throw error
        } catch (_: Exception) {
            throw IllegalArgumentException("JSON 格式不正确，请选择有效的世界书 JSON 文件")
        }
    }
}
