package com.aiassistant

import android.app.Application
import androidx.room.Room
import androidx.room.withTransaction
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.data.repository.RoleplayRepository
import com.aiassistant.data.repository.helpers.ThinkTagStreamParser
import com.aiassistant.domain.model.CharacterProfile
import com.aiassistant.domain.model.RoleplayScenario
import com.aiassistant.domain.model.WorldBook
import com.aiassistant.utils.RoleplaySmartParser
import com.aiassistant.utils.WorldBookImport
import com.aiassistant.utils.WorldBookImportFormat
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class RoleplayParserAndStreamingTest {

    private suspend fun withCreativeLibrary(block: suspend (AppDatabase, RoleplayRepository) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            block(db, RoleplayRepository(db.characterProfileDao(), db.roleplayScenarioDao(), db.roleplaySessionDao(),
                db.roleplayMemoryDao(), db.characterTagDao()))
        } finally { db.close() }
    }

    @Test
    fun libraryImportIgnoresForeignIdsAndPreservesExistingLocalMetadata() = runBlocking {
        withCreativeLibrary { db, repository ->
            val originalId = db.characterProfileDao().insertCharacter(CharacterProfile(name = "合成原角色",
                avatarUri = "content://synthetic/portrait", isDefault = true, isFavorite = true, createdAt = 21,
                personality = "冷静"))
            val unrelatedId = db.characterProfileDao().insertCharacter(CharacterProfile(name = "合成其他角色", personality = "谨慎"))
            val imported = repository.importCharacter(CharacterProfile(id = originalId, name = "合成新角色", personality = "乐观"))
            assertTrue(imported.id != originalId)
            assertEquals("冷静", db.characterProfileDao().getCharacterById(originalId)!!.personality)
            val overwrite = repository.importCharacter(CharacterProfile(id = unrelatedId, name = " 合成原角色 ", personality = "果断"), overwrite = true)
            assertEquals(originalId, overwrite.id)
            assertEquals("果断", overwrite.personality)
            assertEquals(21L, overwrite.createdAt)
            assertEquals("content://synthetic/portrait", overwrite.avatarUri)
            assertTrue(overwrite.isDefault)
            assertTrue(overwrite.isFavorite)
            assertEquals("谨慎", db.characterProfileDao().getCharacterById(unrelatedId)!!.personality)
            assertEquals(3, db.characterProfileDao().getCharacterCount())
        }
    }

    @Test
    fun characterLibraryMergeMatchesCompleteLibraryAndRepeatedImportsDoNotGrowCards() = runBlocking {
        withCreativeLibrary { db, repository ->
            val id = db.characterProfileDao().insertCharacter(CharacterProfile(name = "Synthetic Navigator", knowledge = "航海"))
            val first = repository.importCharacter(CharacterProfile(name = " synthetic navigator ", knowledge = "航海；修船"))
            val repeated = repository.importCharacter(CharacterProfile(name = "Synthetic Navigator", knowledge = "航海；修船"))
            assertEquals(id, first.id)
            assertEquals(id, repeated.id)
            assertEquals(first.knowledge, repeated.knowledge)
            assertEquals("航海\n修船", repeated.knowledge)
            assertEquals(1, db.characterProfileDao().getCharacterCount())
        }
    }

    @Test
    fun copyImportsHaveDistinctNamesAndWorldImportsCannotOverwriteAnUnrelatedId() = runBlocking {
        withCreativeLibrary { db, repository ->
            db.characterProfileDao().insertCharacter(CharacterProfile(name = "合成人物"))
            db.characterProfileDao().insertCharacter(CharacterProfile(name = "合成人物 (副本)"))
            val second = repository.importCharacter(CharacterProfile(name = "合成人物", isDefault = true), createCopy = true)
            val third = repository.importCharacter(CharacterProfile(name = "合成人物"), createCopy = true)
            assertEquals("合成人物 (副本 2)", second.name)
            assertEquals("合成人物 (副本 3)", third.name)
            assertFalse(second.isDefault)
            val originalId = db.roleplayScenarioDao().insertScenario(RoleplayScenario(name = "合成旧世界", worldview = "群岛"))
            val imported = repository.importScenario(RoleplayScenario(id = originalId, name = "合成新世界", worldview = "山脉"))
            assertTrue(imported.id != originalId)
            assertEquals("群岛", db.roleplayScenarioDao().getScenarioById(originalId)!!.worldview)
            assertEquals(2, db.roleplayScenarioDao().getScenarioCount())
        }
    }

    @Test
    fun aFailedCreativeImportRollsBackTheWholeBatch() = runBlocking {
        withCreativeLibrary { db, repository ->
            val failed = runCatching {
                db.withTransaction {
                    repository.importCharacter(CharacterProfile(name = "合成人物"))
                    repository.importScenario(RoleplayScenario(name = ""))
                }
            }.isFailure
            assertTrue(failed)
            assertTrue(db.characterProfileDao().getAllCharacters().first().isEmpty())
            assertEquals(0, db.roleplayScenarioDao().getScenarioCount())
        }
    }

    @Test
    fun worldBookImportRecognizesTavernObjectAndPreservesKeywordPhrases() {
        val report = WorldBookImport.parse("""
            {"name":"星港指南","description":"合成测试资料","entries":{
              "70":{"uid":70,"comment":"北侧星港","key":["North Harbor","星港"],"content":"北侧星港设有维修站。","constant":false,"disable":false,"order":0}
            }}
        """.trimIndent())
        assertEquals(WorldBookImportFormat.SILLY_TAVERN, report.format)
        assertEquals("星港指南", report.name)
        assertEquals("合成测试资料", report.description)
        val entry = report.entries.single().draft
        assertEquals("北侧星港", entry.name)
        assertEquals(listOf("North Harbor", "星港"), JsonParser.parseString(entry.keys).asJsonArray.map { it.asString })
        assertEquals(0, entry.priority)
        assertTrue(entry.isEnabled)
        assertFalse(entry.isConstant)
        assertTrue(report.requiresCompatibilityConfirmation)
        assertThrows(IllegalArgumentException::class.java) { WorldBookImport.prepare(report) }
        val prepared = WorldBookImport.prepare(report, acceptCompatibilityLoss = true)
        assertFalse(prepared.book.isEnabled)
        assertEquals(0L, prepared.book.id)
        assertEquals(0L, prepared.entries.single().id)
    }

    @Test
    fun worldBookImportRecognizesStandaloneAndEmbeddedCharacterBooks() {
        val standalone = WorldBookImport.parse("""
            {"entries":[{"keys":["灯塔"],"content":"灯塔每晚亮起。","enabled":false,"constant":true}]}
        """.trimIndent(), fallbackName = "航路设定")
        assertEquals(WorldBookImportFormat.CHARACTER_BOOK, standalone.format)
        assertEquals("航路设定", standalone.name)
        assertFalse(standalone.requiresCompatibilityConfirmation)
        assertFalse(standalone.entries.single().draft.isEnabled)
        assertTrue(standalone.entries.single().draft.isConstant)

        val embedded = WorldBookImport.parse("""
            {"spec":"chara_card_v2","data":{"name":"测试角色","system_prompt":"不得导入的角色规则",
              "character_book":{"name":"灯塔群岛","entries":[{"keys":["灯塔"],"content":"群岛有三座灯塔。","enabled":true}]}}}
        """.trimIndent())
        assertEquals(WorldBookImportFormat.EMBEDDED_CHARACTER_BOOK, embedded.format)
        assertEquals("灯塔群岛", embedded.name)
        assertEquals("群岛有三座灯塔。", embedded.entries.single().draft.content)
        assertTrue(embedded.warnings.any { it.contains("仅提取角色卡") })
    }

    @Test
    fun worldBookImportPreservesSupportedRulesAndDisablesOnlyUnknownSemantics() {
        val report = WorldBookImport.parse("""
            {"entries":[
              {"keys":["/harbor/i"],"content":"正则词条","enabled":true},
              {"keys":["星港"],"secondary_keys":["夜晚"],"selective":true,"content":"条件词条"},
              {"keys":["灯塔"],"content":"深度词条","extensions":{"position":4,"depth":2,"probability":50}},
              {"keys":["船长"],"content":"未知扩展词条","extensions":{"future_rule":{"mode":"exclusive"}}}
            ]}
        """.trimIndent())
        // 前三条已原生支持（正则、副键逻辑、@D 深度与概率），仅第 4 条含未知扩展 future_rule 被停用待审
        assertEquals(1, report.disabledEntryCount)
        assertFalse(report.unsupportedFields.contains("正则关键词"))
        assertFalse(report.unsupportedFields.contains("secondary_keys"))
        assertFalse(report.unsupportedFields.contains("extensions.position"))
        assertTrue(report.unsupportedFields.contains("extensions.future_rule"))
        assertTrue(report.entries[0].draft.useRegex)
        assertEquals(listOf("夜晚"), report.entries[1].draft.getSecondaryKeyList())
        assertEquals("AT_DEPTH", report.entries[2].draft.insertionPosition)
        assertEquals(2, report.entries[2].draft.insertionDepth)
        assertEquals(50, report.entries[2].draft.probability)
        assertThrows(IllegalArgumentException::class.java) { WorldBookImport.prepare(report) }
        val prepared = WorldBookImport.prepare(report, acceptCompatibilityLoss = true)
        assertTrue(prepared.entries[0].isEnabled)
        assertTrue(prepared.entries[1].isEnabled)
        assertTrue(prepared.entries[2].isEnabled)
        assertFalse(prepared.entries[3].isEnabled)
        assertEquals(4, prepared.entries.size)
        assertEquals("未知扩展词条", prepared.entries.last().content)
    }

    @Test
    fun worldBookImportFlagsBookSettingsDecoratorScriptsAndMissingTriggers() {
        val bookSettings = WorldBookImport.parse("""
            {"scan_depth":8,"token_budget":200,"recursive_scanning":true,
              "entries":[{"keys":["船长"],"content":"船长来自群岛。","enabled":true}]}
        """.trimIndent())
        assertTrue(bookSettings.unsupportedFields.containsAll(listOf("scan_depth", "token_budget", "recursive_scanning")))
        assertFalse(bookSettings.entries.single().draft.isEnabled)

        val macrosAndScripts = WorldBookImport.parse("""
            {"entries":[
              {"keys":["{{char}}"],"content":"{{char}} 来自群岛。"},
              {"keys":["港口"],"content":"@@depth 2\n脚本内容"},
              {"keys":[],"content":"无触发词"}
            ]}
        """.trimIndent())
        // {{char}} 宏已原生支持保持启用；@@ 装饰器脚本与无触发词词条默认停用
        assertEquals(2, macrosAndScripts.disabledEntryCount)
        assertTrue(macrosAndScripts.entries[0].draft.isEnabled)
        assertFalse(macrosAndScripts.entries[1].draft.isEnabled)
        assertFalse(macrosAndScripts.entries[2].draft.isEnabled)
        assertTrue(macrosAndScripts.warnings.any { it.contains("装饰器脚本语法") })
        assertTrue(macrosAndScripts.warnings.any { it.contains("缺少触发关键词") })
    }

    @Test
    fun worldBookImportRejectsMalformedMixedAndOversizedInputs() {
        val invalid = listOf(
            "", "[]", "{entries:[]}", "{\"entries\":[]}",
            "{\"entries\":[{\"keys\":[1],\"content\":\"测试\"}]}",
            "{\"entries\":[{\"keys\":[\"灯塔\"],\"content\":\"测试\",\"enabled\":\"false\"}]}",
            "{\"entries\":[{\"keys\":[\"灯塔\"],\"content\":\"测试\"},7]}",
            "{\"entries\":{},\"entries\":{}}",
            "{\"entries\":[{\"keys\":[\"灯塔\"],\"content\":\"测试\",\"order\":1.5}]}",
            "{\"entries\":[{\"keys\":[\"灯塔\"],\"content\":\"  \"}]}",
            "{\"entries\":[{\"keys\":[\"灯塔\"],\"content\":\"测试\"}]} trailing"
        )
        invalid.forEach { json -> assertThrows(IllegalArgumentException::class.java) { WorldBookImport.parse(json) } }
        assertThrows(IllegalArgumentException::class.java) { WorldBookImport.parse(" ".repeat(WorldBookImport.MAX_JSON_BYTES) + "x") }
        val manyEntries = "{\"entries\":[" + List(WorldBookImport.MAX_ENTRIES + 1) {
            "{\"keys\":[\"星港\"],\"content\":\"合成条目\"}"
        }.joinToString(",") + "]}"
        assertThrows(IllegalArgumentException::class.java) { WorldBookImport.parse(manyEntries) }
        val deep = "{\"unknown\":" + "[".repeat(40) + "0" + "]".repeat(40) + "}"
        assertThrows(IllegalArgumentException::class.java) { WorldBookImport.parse(deep) }
    }

    @Test
    fun worldBookImportCreatesDisabledCopyWithoutOverwritingAndRollsBackOnFailure() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = database.worldBookDao()
            val existingId = dao.insertBook(WorldBook(name = "星港指南", description = "原始资料", isEnabled = true))
            val report = WorldBookImport.parse("""
                {"name":"星港指南","entries":[{"id":1,"keys":["North Harbor"],"content":"新资料"}]}
            """.trimIndent())
            val newId = dao.insertImportedBook(WorldBookImport.prepare(report))
            assertTrue(newId != existingId)
            assertEquals("原始资料", dao.getBookById(existingId)?.description)
            assertTrue(dao.getBookById(existingId)?.isEnabled == true)
            assertFalse(dao.getBookById(newId)?.isEnabled ?: true)
            assertEquals("新资料", dao.getEntriesForBookList(newId).single().content)
            assertTrue(dao.getActiveEntriesFromEnabledBooks().isEmpty())
            val countBefore = dao.getAllBooksList().size
            database.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_import_test BEFORE INSERT ON world_book_entries WHEN NEW.name = '拒绝词条' BEGIN SELECT RAISE(ABORT, 'synthetic import failure'); END"
            )
            val failing = WorldBookImport.prepare(WorldBookImport.parse("""
                {"name":"事务测试","entries":[{"name":"通过词条","keys":["通过"],"content":"第一条"},
                {"name":"拒绝词条","keys":["拒绝"],"content":"第二条"}]}
            """.trimIndent()))
            var failed = false
            try { dao.insertImportedBook(failing) } catch (_: android.database.sqlite.SQLiteException) { failed = true }
            assertTrue("第二条插入应被测试触发器拒绝", failed)
            assertEquals("书和先写入的词条必须一起回滚", countBefore, dao.getAllBooksList().size)
            assertEquals(1, dao.getAllEnabledEntries().size)
        } finally {
            database.close()
        }
    }

    @Test
    fun testSmartParserCharacterExtraction() {
        val rawText = """
            【角色名称】林凡
            【身份】落魄剑圣
            【性格】沉默寡言、重情重义
            【背景故事】曾是天下第一剑客，在十年前的一场大战中失去右手，从此归隐山林。
            【说话方式】话少、语气沉稳克制
            【目标】查明当年师门被灭的真相
            【禁忌】绝不向欺凌弱小者拔剑
            【初始台词】这把断剑，早已不问江湖事。
            【标签】武侠, 剑客, 隐士
        """.trimIndent()

        val parsed = RoleplaySmartParser.parseCharacter(rawText)
        assertEquals("林凡", parsed.name)
        assertEquals("落魄剑圣", parsed.identity)
        assertEquals("沉默寡言、重情重义", parsed.personality)
        assertTrue(parsed.background.contains("曾是天下第一剑客"))
        assertEquals("话少、语气沉稳克制", parsed.speakingStyle)
        assertEquals("查明当年师门被灭的真相", parsed.goals)
        assertEquals("绝不向欺凌弱小者拔剑", parsed.constraints)
        assertEquals("这把断剑，早已不问江湖事。", parsed.greeting)
        assertTrue(parsed.tags?.contains("武侠") == true)
    }

    @Test
    fun testSmartParserScenarioExtraction() {
        val rawText = """
            【场景名称】断魂崖夜雨
            【世界观】高武玄幻，宗门林立
            【时间】深夜暴雨
            【地点】断魂崖顶孤亭
            【环境描写】狂风夹杂着冰冷的雨水抽打在残破的石亭上，远处雷声轰鸣。
            【剧情前提】正邪两派高手在此约定决战
            【不可违背规则】决斗前不可伤及引路童子
            【当前冲突】魔教护法突然现身，撕毁停战协议
            【氛围】肃杀、压抑、雷雨交加
            【开场提示】一道闪电划破夜空，照亮了亭中静坐的身影。
        """.trimIndent()

        val parsed = RoleplaySmartParser.parseScenario(rawText)
        assertEquals("断魂崖夜雨", parsed.name)
        assertEquals("高武玄幻，宗门林立", parsed.worldview)
        assertEquals("深夜暴雨", parsed.time)
        assertEquals("断魂崖顶孤亭", parsed.location)
        assertTrue(parsed.environment.contains("狂风夹杂着冰冷的雨水"))
        assertEquals("正邪两派高手在此约定决战", parsed.premise)
        assertEquals("决斗前不可伤及引路童子", parsed.rules)
        assertEquals("魔教护法突然现身，撕毁停战协议", parsed.conflict)
        assertEquals("肃杀、压抑、雷雨交加", parsed.atmosphere)
        assertTrue(parsed.openingPrompt.contains("一道闪电划破夜空"))
    }

    @Test
    fun testJsonExtractorHandling() {
        val textWithMarkdown = """
            Here is the requested JSON:
            ```json
            {
              "plotSummary": "主角在森林中遇到了神秘老者，获得了上古剑谱。",
              "extractedFacts": [
                "老者是隐世百年的天剑宗祖师",
                "上古剑谱只有拥有纯阳体质的人才能修炼"
              ]
            }
            ```
            Hope this helps!
        """.trimIndent()

        val start = textWithMarkdown.indexOf('{')
        val end = textWithMarkdown.lastIndexOf('}')
        assertTrue(start >= 0 && end > start)

        val jsonStr = textWithMarkdown.substring(start, end + 1)
        val parsed = com.google.gson.JsonParser.parseString(jsonStr).asJsonObject
        assertEquals("主角在森林中遇到了神秘老者，获得了上古剑谱。", parsed.get("plotSummary").asString)
        val facts = parsed.get("extractedFacts").asJsonArray
        assertEquals(2, facts.size())
        assertEquals("老者是隐世百年的天剑宗祖师", facts.get(0).asString)
        assertEquals("上古剑谱只有拥有纯阳体质的人才能修炼", facts.get(1).asString)
    }

    @Test
    fun testThinkingTokenExtractionFallback() {
        val rawOpenAiChunk = """
            {"id":"chatcmpl-123","object":"chat.completion.chunk","created":1694268190,"model":"deepseek-reasoner","choices":[{"index":0,"delta":{"reasoning_content":"正在思考剧情发展...","content":null},"finish_reason":null}]}
        """.trimIndent()

        val json = com.google.gson.JsonParser.parseString(rawOpenAiChunk).asJsonObject
        val delta = json.getAsJsonArray("choices").get(0).asJsonObject.getAsJsonObject("delta")
        val reasoning = delta.get("reasoning_content")?.asString
        assertNotNull(reasoning)
        assertEquals("正在思考剧情发展...", reasoning)
    }

    @Test
    fun thinkTagsAreSeparatedAtEveryPossibleChunkBoundary() {
        val raw = "开头<ThInK>思考甲</tHiNk>中段<think>思考乙</think>结尾"
        val partitions = (0..raw.length).map { split -> listOf(raw.take(split), raw.drop(split)) } +
            listOf(raw.map(Char::toString))
        partitions.forEach { chunks ->
            val parser = ThinkTagStreamParser()
            val deltas = chunks.map(parser::feed) + parser.finish()
            assertEquals("正文不得包含标签或思考，chunk 长度=${chunks.map(String::length)}",
                "开头中段结尾", deltas.joinToString("") { it.contentDelta })
            assertEquals("思考不得遗漏或混入正文，chunk 长度=${chunks.map(String::length)}",
                "思考甲思考乙", deltas.joinToString("") { it.thinkingDelta })
        }
    }

    @Test
    fun ordinaryLessThanTextIsEmittedAndPartialTagsAreFlushedWithoutLoss() {
        val parser = ThinkTagStreamParser()
        val ordinary = "2 < 3，<em>普通文本</em>，</think>。"
        assertEquals(ordinary, parser.feed(ordinary).contentDelta)
        assertEquals("", parser.feed("<thi").contentDelta)
        assertEquals("<thing>文字", parser.feed("ng>文字").contentDelta)
        assertEquals("末尾 ", parser.feed("末尾 <").contentDelta)
        assertEquals("<", parser.finish().contentDelta)
        assertEquals("", parser.finish().contentDelta)
    }

    @Test
    fun unfinishedThinkingAndPartialClosingTagStayInThinkingAtEndOfStream() {
        val parser = ThinkTagStreamParser()
        val first = parser.feed("<think>只有思考</thi")
        assertEquals("", first.contentDelta)
        assertEquals("只有思考", first.thinkingDelta)
        val tail = parser.finish()
        assertEquals("", tail.contentDelta)
        assertEquals("</thi", tail.thinkingDelta)
    }

    @Test
    fun testStorySettingProposalBundle() {
        val existingChar = com.aiassistant.domain.model.CharacterProfile(
            id = 1,
            name = "林凡",
            identity = "落魄剑圣",
            personality = "沉默寡言",
            background = "曾是天下第一剑客"
        )
        val update = com.aiassistant.utils.ProposedCharacterUpdate(
            character = existingChar.copy(personality = "冷静从容", background = "曾是天下第一剑客；在荒原上习得断浪剑诀"),
            isNew = false,
            summaryOfChanges = "性格调整，追加断浪剑诀经历"
        )
        val newChar = com.aiassistant.utils.ProposedCharacterUpdate(
            character = com.aiassistant.domain.model.CharacterProfile(
                id = 0,
                name = "苏璃",
                identity = "神机阁阁主",
                personality = "机智狡黠"
            ),
            isNew = true,
            summaryOfChanges = "新登场神秘阁主"
        )
        val scenarioUpdate = com.aiassistant.utils.ProposedScenarioUpdate(
            scenario = com.aiassistant.domain.model.RoleplayScenario(
                id = 10,
                name = "断魂崖",
                worldview = "高武玄幻",
                rules = "崖顶禁空飞行"
            ),
            summaryOfChanges = "追加禁空法则"
        )

        val bundle = com.aiassistant.utils.StorySettingProposalBundle(
            updatedCharacters = listOf(update),
            newCharacters = listOf(newChar),
            scenarioUpdate = scenarioUpdate,
            isAiAnalyzed = true,
            summaryReport = "识别到林凡设定更新、新角色苏璃与世界观法则扩充"
        )

        assertTrue(bundle.hasAnyUpdates)
        assertEquals(3, bundle.totalCount)
        assertEquals(1, bundle.updatedCharacters.size)
        assertEquals(1, bundle.newCharacters.size)
        assertNotNull(bundle.scenarioUpdate)
        assertEquals("林凡", bundle.updatedCharacters[0].character.name)
        assertEquals("苏璃", bundle.newCharacters[0].character.name)
        assertTrue(bundle.updatedCharacters[0].character.background.contains("断浪剑诀"))
    }
}
