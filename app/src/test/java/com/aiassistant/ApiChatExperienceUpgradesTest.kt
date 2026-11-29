package com.aiassistant

import android.content.Context
import androidx.room.Room
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.data.local.migrations.AppDatabaseMigrations
import com.aiassistant.data.repository.helpers.AiWorkbenchRuntimeHelper
import com.aiassistant.data.repository.helpers.PromptCacheHelper
import com.aiassistant.domain.model.*
import com.aiassistant.utils.*
import com.google.gson.Gson
import com.google.gson.JsonObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.ByteArrayInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
class ApiChatExperienceUpgradesTest {

    // ============ P0: Cache & Compression Tests ============

    @Test
    fun steppedTruncateTurnCutKeepsShortChatsExactAndQuantizesLongChats() {
        assertEquals(5, PromptCacheHelper.computeSteppedTruncateTurnCut(10, 50))
        assertEquals(2, PromptCacheHelper.computeSteppedTruncateTurnCut(10, 20))
        assertEquals(10, PromptCacheHelper.computeSteppedTruncateTurnCut(20, 50))
        val cut24 = PromptCacheHelper.computeSteppedTruncateTurnCut(24, 50)
        val cut25 = PromptCacheHelper.computeSteppedTruncateTurnCut(25, 50)
        val cut26 = PromptCacheHelper.computeSteppedTruncateTurnCut(26, 50)
        assertEquals(0, cut24 % 4)
        assertEquals(cut24, cut25)
        assertEquals(cut24, cut26)
    }

    @Test
    fun buildTurnContextTailIncludesRuntimeFeatureDirectorAndChapterBeat() {
        val tail = PromptCacheHelper.buildTurnContextTail(
            runtimeFeatureNote = "联网搜索已开启",
            directorNote = "加强雨夜环境声描写",
            modeChipInstructions = "- 简短直接\n- 减少套话",
            chapterBeatNote = "当前章节第1章：抵达旧车站"
        )
        assertNotNull(tail)
        assertTrue(tail!!.contains("联网搜索已开启"))
        assertTrue(tail.contains("加强雨夜环境声描写"))
        assertTrue(tail.contains("简短直接"))
        assertTrue(tail.contains("抵达旧车站"))
    }

    @Test
    fun promptCacheSnapshotProvidesHumanReadableDiagnostics() {
        val hit = PromptCacheHelper.PromptCacheSnapshot(
            conversationId = 1L,
            protocol = "anthropic",
            modelName = "claude-sonnet-4-6",
            systemPrefixHash = "abc",
            historyPrefixHash = "def",
            historyMessageCount = 12,
            cacheBreakpointsPlaced = 3,
            inputTokens = 10_000,
            cacheReadTokens = 8_500,
            cacheCreationTokens = 500,
            hitRate = 0.85f,
            status = PromptCacheHelper.PromptCacheStatus.HIT
        )
        assertEquals(0.85f, hit.hitRate, 0.001f)
        assertTrue(hit.humanStatusTitle().contains("85%"))
        assertTrue(hit.humanStatusHint().isNotBlank())
    }

    // ============ P1-1: Lossless Structured Soul & Ordinary Chat Gate ============

    @Test
    fun personalizationStructuredSoulToggleNeverLosesOrDisablesOriginalAboutUser() {
        val ctx: Context = RuntimeEnvironment.getApplication()
        val mgr = PersonalizationManager(ctx)
        val originalText = "我是一名资深 Kotlin 工程师，请直接给可执行代码，不要废话。"
        mgr.saveSettings(
            PersonalizationSettings(
                aboutUser = originalText,
                structuredSoulEnabled = false,
                soulIdentity = "独立开发者",
                soulToneStyle = "简明干练",
                soulBoundaries = "禁止总分总"
            )
        )
        val promptOff = mgr.buildPrompt().orEmpty()
        assertTrue(promptOff.contains(originalText))
        assertFalse(promptOff.contains("独立开发者"))

        mgr.saveSettings(mgr.getSettings().copy(structuredSoulEnabled = true))
        val promptOn = mgr.buildPrompt().orEmpty()
        assertTrue(promptOn.contains(originalText))
        assertTrue(promptOn.contains("独立开发者"))
        assertTrue(promptOn.contains("简明干练"))
        assertTrue(promptOn.contains("禁止总分总"))

        mgr.saveSettings(mgr.getSettings().copy(structuredSoulEnabled = false))
        val afterToggleOff = mgr.getSettings()
        assertEquals(originalText, afterToggleOff.aboutUser)
        assertEquals("独立开发者", afterToggleOff.soulIdentity)
        assertEquals("简明干练", afterToggleOff.soulToneStyle)
        assertEquals("禁止总分总", afterToggleOff.soulBoundaries)
        assertTrue(mgr.buildPrompt().orEmpty().contains(originalText))
    }

    @Test
    fun ordinaryChatToneToolsDefaultOffBlocksDirectorNoteAndChipsInOrdinaryChat() {
        val conv = Conversation(
            id = 1L,
            title = "测试",
            apiConfigId = 1L,
            modelName = "gpt-5",
            directorNote = "导演指令",
            activeModeChips = EchoModeChip.DIRECT.id
        )
        val (noteOff, chipsOff) = AiWorkbenchRuntimeHelper.resolveDirectorAndModeTail(
            conversation = conv,
            options = ChatRequestOptions(),
            isRoleplay = false,
            settings = PersonalizationSettings(ordinaryChatToneToolsEnabled = false)
        )
        assertNull(noteOff)
        assertNull(chipsOff)

        val (noteStory, chipsStory) = AiWorkbenchRuntimeHelper.resolveDirectorAndModeTail(
            conversation = conv,
            options = ChatRequestOptions(),
            isRoleplay = true,
            settings = PersonalizationSettings(ordinaryChatToneToolsEnabled = false)
        )
        assertEquals("导演指令", noteStory)
        assertTrue(chipsStory.orEmpty().contains(EchoModeChip.DIRECT.label))
    }

    // ============ P1-2: Sampling & ExtraBodyJson ============

    @Test
    fun mergeExtraBodyJsonPreservesProtectedCoreFieldsAndMergesCustomKeys() {
        val base = """{"model":"gpt-5","messages":[{"role":"user","content":"hi"}],"stream":true}"""
        val merged = AiWorkbenchRuntimeHelper.mergeExtraBodyJson(
            baseJson = base,
            extraBodyJson = """{"model":"hacked","messages":[],"top_a":0.25,"custom_flag":true}"""
        )
        val obj = Gson().fromJson(merged, JsonObject::class.java)
        assertEquals("gpt-5", obj.get("model").asString)
        assertEquals(1, obj.getAsJsonArray("messages").size())
        assertEquals(0.25, obj.get("top_a").asDouble, 0.001)
        assertTrue(obj.get("custom_flag").asBoolean)
    }

    // ============ P1-3: Full Lorebook Engine & Lossless Export/Import ============

    @Test
    fun worldBookAdvancedSupportsSecondaryLogicRegexStickyCooldownRecursionAndRollbackSafety() {
        val convId = 998_101L
        WorldBookActivation.clearConversationState(convId)

        val primaryWithSecondary = WorldBookEntry(
            id = 1L, bookId = 1L, name = "雨夜秘阁",
            keys = """["秘阁"]""",
            secondaryKeys = """["雨夜"]""",
            selectiveLogic = WorldBookSelectiveLogic.AND_ANY.code,
            content = "秘阁只有在雨夜才显现，里面藏着古钟。",
            scanDepth = 1,
            sticky = 2, cooldown = 1, priority = 30
        )
        val recursiveTarget = WorldBookEntry(
            id = 2L, bookId = 1L, name = "古钟秘密",
            keys = """["古钟"]""",
            content = "古钟敲响三声会开启暗道。",
            priority = 20
        )
        val regexEntry = WorldBookEntry(
            id = 3L, bookId = 1L, name = "港湾正则",
            keys = """["/harbor\\d+/i"]""",
            useRegex = true,
            content = "编号港湾实行宵禁。",
            insertionPosition = WorldBookInsertionPosition.AT_DEPTH.code,
            insertionDepth = 2,
            priority = 10
        )
        val entries = listOf(primaryWithSecondary, recursiveTarget, regexEntry)

        // Turn 1: 未提「雨夜」→ 副键 AND_ANY 过滤掉 primaryWithSecondary；命中 regexEntry
        val r1 = WorldBookActivation.selectAdvanced(
            entries = entries,
            currentMessage = "我们走进了秘阁，旁边是 HARBOR42",
            historyMessages = emptyList(),
            tokenBudget = 2000,
            conversationId = convId,
            commitState = true
        )
        assertFalse(r1.entries.any { it.id == 1L })
        assertTrue(r1.entries.any { it.id == 3L })
        assertEquals(1, r1.atDepthEntries.size)

        // Turn 2: 同时提「秘阁」和「雨夜」→ 命中 primaryWithSecondary + 递归触发 recursiveTarget(古钟)!
        val h1 = listOf(Message(id = 1L, conversationId = convId, role = "user", content = "开篇进入港湾"))
        val r2 = WorldBookActivation.selectAdvanced(
            entries = entries,
            currentMessage = "雨夜里推开了秘阁大门",
            historyMessages = h1,
            tokenBudget = 2000,
            conversationId = convId,
            commitState = true
        )
        assertTrue(r2.entries.any { it.id == 1L })
        assertTrue(r2.entries.any { it.id == 2L })
        assertTrue(r2.decisions.any { it.entry.id == 2L && it.reason == WorldBookActivation.Reason.RECURSIVE })

        // Turn 3: 完全不提「秘阁」且仅前进 2 条消息（在 sticky=2 留存窗口内，已超出 scanDepth=1），靠 Sticky 留存！
        val h2 = h1 + listOf(
            Message(id = 2L, conversationId = convId, role = "user", content = "雨夜里推开了秘阁大门"),
            Message(id = 3L, conversationId = convId, role = "assistant", content = "众人进入院子坐下喝茶")
        )
        val r3 = WorldBookActivation.selectAdvanced(
            entries = entries,
            currentMessage = "大家坐下来喝茶",
            historyMessages = h2,
            tokenBudget = 2000,
            conversationId = convId,
            commitState = true
        )
        assertTrue(r3.entries.any { it.id == 1L })
        assertTrue(r3.decisions.any { it.entry.id == 1L && it.reason == WorldBookActivation.Reason.STICKY })

        // 回滚历史（前缀哈希不匹配）→ 自动重置粘滞状态，防串线！
        val rRollback = WorldBookActivation.selectAdvanced(
            entries = entries,
            currentMessage = "完全无关的新分支开场白",
            historyMessages = listOf(Message(id = 99L, conversationId = convId, role = "user", content = "另一条分支")),
            tokenBudget = 2000,
            conversationId = convId,
            commitState = true
        )
        assertFalse(rRollback.entries.any { it.id == 1L })
    }

    @Test
    fun worldBookLosslessSillyTavernExportAndReimportRoundTrip() {
        val book = WorldBook(id = 1L, name = "霜港设定集", description = "测试导出")
        val entry = WorldBookEntry(
            id = 10L, bookId = 1L, name = "潮汐钟",
            keys = """["潮汐钟","/tide\\d+/i"]""",
            secondaryKeys = """["黑雾"]""",
            selectiveLogic = WorldBookSelectiveLogic.NOT_ANY.code,
            useRegex = true, caseSensitive = true, matchWholeWords = true,
            probability = 75, scanDepth = 6, sticky = 3, cooldown = 2, delay = 1,
            excludeRecursion = true, preventRecursion = true, delayUntilRecursion = false,
            insertionPosition = WorldBookInsertionPosition.AT_DEPTH.code,
            insertionDepth = 3, insertionRole = "user",
            content = "潮汐钟每逢满月鸣响。",
            priority = 42, isConstant = false, isEnabled = true
        )
        val exported = WorldBookImport.exportToSillyTavernJson(book, listOf(entry))
        val reimported = WorldBookImport.parse(exported)
        assertEquals("霜港设定集", reimported.name)
        val draft = reimported.entries.single().draft
        assertEquals(listOf("潮汐钟", "/tide\\d+/i"), draft.getKeyList())
        assertEquals(listOf("黑雾"), draft.getSecondaryKeyList())
        assertEquals(WorldBookSelectiveLogic.NOT_ANY.code, draft.selectiveLogic)
        assertTrue(draft.useRegex)
        assertTrue(draft.caseSensitive)
        assertTrue(draft.matchWholeWords)
        assertEquals(75, draft.probability)
        assertEquals(6, draft.scanDepth)
        assertEquals(3, draft.sticky)
        assertEquals(2, draft.cooldown)
        assertEquals(1, draft.delay)
        assertTrue(draft.excludeRecursion)
        assertTrue(draft.preventRecursion)
        assertEquals(WorldBookInsertionPosition.AT_DEPTH.code, draft.insertionPosition)
        assertEquals(3, draft.insertionDepth)
        assertEquals("user", draft.insertionRole)
    }

    // ============ P1-4: Macros & Dual-Mode Regex ============

    @Test
    fun echoMacroEngineExpandsStandardAndVarMacrosWithoutTimeTick() {
        val ctx = EchoMacroEngine.MacroContext(
            charName = "林砚",
            userName = "阿七",
            scenarioName = "雾港旧站",
            storyTime = "第三夜·子时",
            envVars = mapOf("city" to "霜港"),
            chatVars = mutableMapOf("affinity" to "10")
        )
        val rendered = EchoMacroEngine.render(
            "欢迎{{user}}来到{{scenario}}（{{env::city}}），{{char}}的好感度={{addvar::affinity::5}}{{getvar::affinity}}，时间={{story_time}}",
            ctx
        )
        assertTrue(rendered.mutatedChatVars)
        assertTrue(rendered.text.contains("欢迎阿七来到雾港旧站（霜港）"))
        assertTrue(rendered.text.contains("林砚的好感度=15"))
        assertTrue(rendered.text.contains("时间=第三夜·子时"))
        assertEquals("15", ctx.chatVars["affinity"])
    }

    @Test
    fun echoRegexEngineSeparatesVisualCardFoldingFromPromptDepthCleaning() {
        val visualRule = RegexRuleEntity(
            name = "折叠状态栏",
            pattern = "<status>([\\s\\S]*?)</status>",
            replacement = "",
            visualOnly = true,
            promptOnly = false,
            renderAsCard = true,
            cardTitle = "角色状态"
        )
        val promptRule = RegexRuleEntity(
            name = "剥离旧楼OOC",
            pattern = "<ooc>[\\s\\S]*?</ooc>",
            replacement = "",
            visualOnly = false,
            promptOnly = true,
            minDepth = 1
        )
        val raw = "她推开雨伞。<status>体力：80\n心情：警觉</status><ooc>本段伏笔已埋</ooc>"

        val visual = EchoRegexEngine.applyVisualRules(raw, listOf(visualRule, promptRule), isStory = true, conversationId = 1L)
        assertFalse(visual.displayContent.contains("<status>"))
        assertTrue(visual.displayContent.contains("她推开雨伞。"))
        assertEquals(1, visual.cards.size)
        assertEquals("角色状态", visual.cards.single().title)
        assertTrue(visual.cards.single().body.contains("体力：80"))

        val promptDepth0 = EchoRegexEngine.applyPromptRules(raw, listOf(visualRule, promptRule), isStory = true, conversationId = 1L, depth = 0)
        val promptDepth2 = EchoRegexEngine.applyPromptRules(raw, listOf(visualRule, promptRule), isStory = true, conversationId = 1L, depth = 2)
        assertTrue(promptDepth0.contains("<ooc>"))
        assertFalse(promptDepth2.contains("<ooc>"))
        assertTrue(promptDepth2.contains("<status>"))
    }

    // ============ P1-5: Memory FTS, Trace Recorder & M3 HypaV3 Upgrades ============

    @Test
    fun memoryFtsIndexAndTraceRecorderWorkEndToEnd() {
        val ctx: Context = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val sdb = db.openHelper.writableDatabase
            MemoryFtsIndexHelper.rebuildAll(
                sdb,
                listOf(
                    MemoryItem(id = 101L, scope = "user", content = "我最喜欢手冲埃塞俄比亚耶加雪菲咖啡"),
                    MemoryItem(id = 102L, scope = "user", content = "日常主力编程语言是 Kotlin 与 Rust")
                )
            )
            val hits = MemoryFtsIndexHelper.searchCandidateIds(sdb, "耶加雪菲咖啡", limit = 10)
            assertTrue(101L in hits)

            MemoryTraceRecorder.clear()
            MemoryTraceRecorder.record(1L, "GATEKEEPER", "SKIP", "你好", "寒暄无有效信息")
            assertEquals(1, MemoryTraceRecorder.tracesFlow.value.size)
            assertEquals("GATEKEEPER", MemoryTraceRecorder.tracesFlow.value.first().stage)
            assertEquals("SKIP", MemoryTraceRecorder.tracesFlow.value.first().decision)
        } finally {
            db.close()
        }
    }

    @Test
    fun hypaV3SupportsMultiQueryChildToParentRrfAndRandomBucket() {
        val chunks = (1..8).map { idx ->
            ConversationSummaryChunk(
                id = idx.toLong(),
                conversationId = 1L,
                chunkIndex = idx,
                summaryText = when (idx) {
                    2 -> "第一段铺垫雨夜码头。\n\n第二段主角在灯塔下捡到银色怀表。"
                    5 -> "众人乘火车离开雾城。\n\n车厢里发现密信。"
                    else -> "普通日常第 $idx 段情节推进与对话记录。"
                },
                tokenCount = 40
            )
        }
        val split = LongTermMemoryEngine.selectPlotChunksForContext(
            chunks = chunks,
            query = "银色怀表",
            recentQueries = listOf("灯塔", "银色怀表"),
            staticTokenBudget = 200,
            dynamicTokenBudget = 260,
            randomMemoryRatio = 0.2f,
            randomSeed = 42L
        )
        val allSelected = split.pinnedChunks + split.recentChunks + split.recalledDistantChunks + split.randomAwakenedChunks
        assertTrue(allSelected.isNotEmpty())
        assertTrue(split.recalledDistantChunks.any { it.id == 2L })
        assertTrue(split.randomAwakenedChunks.isNotEmpty())
    }

    // ============ P2: Diff, Codex Progression, Style DNA, Cliches, Export & Book Split ============

    @Test
    fun textDiffHelperSlicesParagraphsComputesDiffAndReplacesLosslessly() {
        val original = "第一段开篇交代雾夜。\n\n第二段主角推开铁门，空气仿佛凝固。\n\n第三段远方传来钟声。"
        val paras = TextDiffHelper.splitParagraphs(original)
        assertEquals(3, paras.size)
        val replaced = TextDiffHelper.replaceSlice(original, paras[1].startOffset, paras[1].endOffset, "第二段主角推开铁门，铁锈味扑面而来。")
        assertTrue(replaced.startsWith("第一段开篇交代雾夜。"))
        assertTrue(replaced.contains("铁锈味扑面而来。"))
        assertTrue(replaced.endsWith("第三段远方传来钟声。"))

        val diff = TextDiffHelper.computeDiff("空气仿佛凝固", "铁锈味扑面而来")
        assertTrue(diff.any { it.op == TextDiffHelper.DiffOp.DELETE })
        assertTrue(diff.any { it.op == TextDiffHelper.DiffOp.INSERT })
    }

    @Test
    fun codexProgressionFiltersByChapterIndex() {
        val progs = listOf(
            CodexProgression(effectiveFromChapter = 1, label = "初入雾港", deltaNote = "怀揣半枚铜钥匙"),
            CodexProgression(effectiveFromChapter = 4, label = "暗巷重伤", deltaNote = "左臂受伤暂时无法持剑")
        )
        val json = CodexProgressionHelper.encode(progs)
        val parsed = CodexProgressionHelper.parse(json)
        val atCh2 = CodexProgressionHelper.filterActive(parsed, currentChapterIndex = 2)
        val atCh5 = CodexProgressionHelper.filterActive(parsed, currentChapterIndex = 5)
        assertEquals(1, atCh2.size)
        assertEquals(2, atCh5.size)
        assertTrue(CodexProgressionHelper.formatPromptPatch(parsed, currentChapterIndex = 5).orEmpty().contains("左臂受伤"))
    }

    @Test
    fun proseStyleEngineDetectsClichesAndParsesStyleDna() {
        val matches = ProseStyleEngine.findClicheMatches("他眼中闪过一丝复杂，嘴角勾起一抹弧度，空气仿佛凝固。")
        assertTrue(matches.size >= 3)
        val dna = ProseStyleEngine.parseStyleDnaResponse(
            """{"title":"冷冽短句","sentenceRhythm":"短句推进","sensoryFocus":"金属与雨声","dialogueRatio":"留白克制","avoidHabits":"禁情绪副词"}""",
            fallbackSample = "示例样章"
        )
        assertNotNull(dna)
        assertTrue(ProseStyleEngine.formatStyleDnaPromptBlock(dna, ProsePriorityMode.STYLE_FIRST).orEmpty().contains("文风优先"))
    }

    @Test
    fun storyExportHelperBuildsMarkdownAndValidEpub3Zip() {
        val chapters = listOf(
            StoryChapter(id = 1L, conversationId = 1L, chapterIndex = 1, title = "雾夜启程", outline = "登上蒸汽列车", status = ChapterStatus.COMPLETED.code)
        )
        val messages = listOf(
            Message(id = 1L, conversationId = 1L, role = "assistant", content = "站台上的煤气灯在雾里晕开昏黄的光圈。")
        )
        val md = StoryExportHelper.exportMarkdown(bookTitle = "雾港列车", chapters = chapters, messages = messages)
        assertTrue(md.contains("# 雾港列车"))
        assertTrue(md.contains("站台上的煤气灯"))

        val epubBytes = StoryExportHelper.exportEpubBytes(bookTitle = "雾港列车", chapters = chapters, messages = messages)
        assertTrue(epubBytes.isNotEmpty())
        val entryNames = mutableListOf<String>()
        var firstEntryMethod = -1
        ZipInputStream(ByteArrayInputStream(epubBytes)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                if (entryNames.isEmpty()) firstEntryMethod = entry.method
                entryNames += entry.name
                entry = zis.nextEntry
            }
        }
        assertEquals("mimetype", entryNames.first())
        assertEquals(ZipEntry.STORED, firstEntryMethod)
        assertTrue("META-INF/container.xml" in entryNames)
        assertTrue("OEBPS/content.opf" in entryNames)
        assertTrue("OEBPS/nav.xhtml" in entryNames)
    }

    @Test
    fun bookChapterSplitterHandlesChineseHeadingsAndLongTextFallback() {
        val text = """
            第一章 雾港夜雨
            雨水顺着石砖流进排水沟，港口钟声在雾里显得遥远。

            第二章 失踪的信使
            清晨的旧车站空无一人，只有候车椅上留着一张折角车票。
        """.trimIndent()
        val chapters = RoleplaySmartAnalyzer.splitBookIntoChapters(text)
        assertEquals(2, chapters.size)
        assertTrue(chapters[0].title.contains("第一章"))
        assertTrue(chapters[1].title.contains("第二章"))
    }

    @Test
    fun roomV39DatabaseSupportsNewWorkbenchTables() {
        val ctx: Context = RuntimeEnvironment.getApplication()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java)
            .addMigrations(AppDatabaseMigrations.MIGRATION_38_39)
            .allowMainThreadQueries()
            .build()
        try {
            assertNotNull(db.storyChapterDao())
            assertNotNull(db.foreshadowingDao())
            assertNotNull(db.regexRuleDao())
        } finally {
            db.close()
        }
    }

    @Test
    fun aboutScreenCurrentUpdatesAndHighlightsReflectV298() {
        val updates = com.aiassistant.ui.screens.settings.CurrentVersionUserUpdates
        val highlights = com.aiassistant.ui.screens.settings.CurrentFeatureHighlights
        assertTrue(updates.size >= 8)
        assertTrue(updates.any { it.contains("前缀缓存") && it.contains("同前缀") })
        assertTrue(updates.any { it.contains("三段式人格") && it.contains("高级采样参数") })
        assertTrue(updates.any { it.contains("世界书引擎") && it.contains("命中透视") })
        assertTrue(updates.any { it.contains("原地 Diff 改写") })
        assertTrue(updates.any { it.contains("EPUB 3") && it.contains("伏笔台账") })
        assertTrue(updates.any { it.contains("创作对话 UI") && it.contains("5 分区") })

        assertTrue(highlights.size >= 10)
        assertTrue(highlights.any { it.contains("原地 Diff 改写") })
        assertTrue(highlights.any { it.contains("EPUB 3") })
        assertTrue(highlights.any { it.contains("前缀缓存") })
    }
}
