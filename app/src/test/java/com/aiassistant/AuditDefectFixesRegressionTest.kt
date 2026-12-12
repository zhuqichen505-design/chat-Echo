package com.aiassistant

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.data.local.migrations.AppDatabaseMigrations
import com.aiassistant.data.repository.helpers.ContentPruningHelper
import com.aiassistant.domain.model.*
import com.aiassistant.tools.EchoToolHub
import com.aiassistant.ui.components.markdown.LatexUnicodeConverter
import com.aiassistant.ui.components.markdown.MarkdownInlineParser
import com.aiassistant.ui.components.markdown.highlightSyntax
import com.aiassistant.utils.*
import com.google.gson.JsonArray
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.StringWriter
import java.security.MessageDigest
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuditDefectFixesRegressionTest {

    private fun appContext(): Context = RuntimeEnvironment.getApplication()

    private fun inMemoryDb(): AppDatabase =
        Room.inMemoryDatabaseBuilder(appContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @Test
    fun syntaxHighlighterHandlesAtAnnotationsAndBareAtWithoutHanging() {
        val sample = "@Composable\n@Override\nfun test(email: String = \"a@b.com\") {\n    val x = @\n    val y = @label\n}"
        val start = System.currentTimeMillis()
        val highlighted = highlightSyntax(sample, "kotlin", isDark = false)
        val elapsed = System.currentTimeMillis() - start
        assertEquals(sample, highlighted.text)
        assertTrue("SyntaxHighlighter should finish rapidly on '@' tokens (took ${elapsed}ms)", elapsed < 2000L)
    }

    @Test
    fun timelineDraftRoundTripAndProguardKeepRulesCoverPersistedGsonModels() {
        val ctx = appContext()
        // @Keep uses RetentionPolicy.CLASS (not visible via runtime reflection); verify proguard-rules.pro explicitly keeps persisted Gson classes
        val proguardFile = listOf(
            File("proguard-rules.pro"),
            File("app/proguard-rules.pro")
        ).firstOrNull { it.exists() }
        assertNotNull("proguard-rules.pro should be locatable from test working dir", proguardFile)
        val proguardText = proguardFile!!.readText()
        listOf(
            "com.aiassistant.utils.TimelineEventItem",
            "com.aiassistant.utils.TimelineCategory",
            "com.aiassistant.utils.AtemporalSettingItem",
            "com.aiassistant.utils.TimelineReconcileDraft",
            "com.aiassistant.utils.TimelineReconcileCheckpoint",
            "com.aiassistant.utils.FavoriteMessage",
            "com.aiassistant.ui.screens.chat.story.StoryWorkspaceDraft",
            "com.aiassistant.ui.screens.chat.TempChatSettings"
        ).forEach { className ->
            assertTrue("proguard-rules.pro must keep $className", proguardText.contains(className))
        }

        val convId = 987654L
        val draft = TimelineReconcileDraft(
            conversationId = convId,
            lastProcessedMessageId = 12L,
            totalChunks = 3,
            processedChunks = 1,
            currentStoryTime = "次日清晨",
            events = mutableListOf(
                TimelineEventItem(
                    id = "evt_1",
                    timeTag = "第1天",
                    content = "主角抵达港口并取得钥匙",
                    category = TimelineCategory.PLOT_EVENT,
                    isSelected = true
                )
            ),
            atemporalSettings = mutableListOf(
                AtemporalSettingItem(id = "set_1", category = "世界规则", content = "夜禁后不可出海", isSelected = true)
            )
        )
        TimelineDraftManager.saveDraft(ctx, draft)
        val restored = TimelineDraftManager.getDraft(ctx, convId)
        assertNotNull(restored)
        assertEquals("次日清晨", restored!!.currentStoryTime)
        assertEquals(1, restored.events.size)
        assertEquals("evt_1", restored.events[0].id)
        assertEquals("第1天", restored.events[0].timeTag)
        assertEquals("主角抵达港口并取得钥匙", restored.events[0].content)
        assertEquals(TimelineCategory.PLOT_EVENT, restored.events[0].category)
        assertEquals(1, restored.atemporalSettings.size)
        assertEquals("夜禁后不可出海", restored.atemporalSettings[0].content)
        TimelineDraftManager.clearDraft(ctx, convId)
    }

    @Test
    fun attachmentStorageRejectsAbsoluteAndTraversalPathsAndSanitizesImports() {
        val ctx = appContext()
        // Create a sensitive file outside filesDir/attachments/
        val secretFile = File(ctx.filesDir, "secret_pref_test.txt").apply {
            writeText("TOP_SECRET_DATA")
        }
        try {
            val absoluteAttempt = Attachment(
                uri = "",
                name = "steal.txt",
                mimeType = "text/plain",
                textFilePath = secretFile.absolutePath,
                localFilePath = secretFile.absolutePath
            )
            assertNull("Must reject absolute path outside attachments/", AttachmentStorage.resolveTextFile(absoluteAttempt, ctx))
            assertNull("Must reject absolute localFilePath outside attachments/", AttachmentStorage.resolveLocalFile(absoluteAttempt, ctx))
            assertNull("Must not read content outside attachments/", AttachmentStorage.resolveTextContent(absoluteAttempt, ctx))

            val traversalAttempt = Attachment(
                uri = "",
                name = "traverse.txt",
                mimeType = "text/plain",
                textFilePath = "attachments/../secret_pref_test.txt",
                localFilePath = "../secret_pref_test.txt"
            )
            assertNull("Must reject relative traversal path", AttachmentStorage.resolveTextFile(traversalAttempt, ctx))
            assertNull("Must reject relative local traversal path", AttachmentStorage.resolveLocalFile(traversalAttempt, ctx))

            // Valid stored text file under attachments/ must resolve cleanly
            val savedPath = AttachmentStorage.saveTextFile(ctx, "LEGIT_CONTENT", "notes.txt")
            assertNotNull(savedPath)
            val validAtt = Attachment(uri = "", name = "notes.txt", mimeType = "text/plain", textFilePath = savedPath)
            assertEquals("LEGIT_CONTENT", AttachmentStorage.resolveTextContent(validAtt, ctx))

            // Sanitize imported attachments JSON strips untrusted paths & file:// URIs
            val maliciousJson = com.google.gson.Gson().toJson(
                listOf(
                    Attachment(
                        uri = "file://${secretFile.absolutePath}",
                        name = "steal.txt",
                        mimeType = "text/plain",
                        textFilePath = secretFile.absolutePath,
                        localFilePath = "/etc/hosts",
                        renderedPageImagePaths = listOf("/etc/passwd")
                    )
                )
            )
            val sanitizedJson = AttachmentStorage.sanitizeImportedAttachmentsJson(maliciousJson)
            val parsed = AttachmentStorage.parseAttachments(sanitizedJson)
            assertEquals(1, parsed.size)
            assertEquals("", parsed[0].uri)
            assertNull(parsed[0].textFilePath)
            assertNull(parsed[0].localFilePath)
            assertNull(parsed[0].renderedPageImagePaths)
        } finally {
            secretFile.delete()
        }
    }

    @Test
    fun historyExchangeHandlesJsonNullAndSanitizesAttachmentPaths() {
        val json = """
            {
              "title": null,
              "model": null,
              "messages": [
                {
                  "role": "user",
                  "content": "hello",
                  "thinkingContent": null,
                  "attachments": "[{\"uri\":\"file:///data/data/com.aiassistant/shared_prefs/a.xml\",\"name\":\"a.xml\",\"mimeType\":\"text/xml\",\"textFilePath\":\"/etc/passwd\"}]"
                }
              ]
            }
        """.trimIndent()
        val parsed = HistoryExchange.parse(json, fallbackModel = "fallback-model")
        assertEquals("导入对话", parsed.title)
        assertEquals("fallback-model", parsed.model)
        assertEquals(1, parsed.messages.size)
        val atts = AttachmentStorage.parseAttachments(parsed.messages[0].attachments)
        assertEquals(1, atts.size)
        assertEquals("", atts[0].uri)
        assertNull(atts[0].textFilePath)
    }

    @Test
    fun backupGraphStoreExcludesApiKeysHiddenAndPrivateByOption() = runBlocking {
        val db = inMemoryDb()
        try {
            val cfgId = db.apiConfigDao().insertConfig(
                ApiConfig(
                    name = "Primary",
                    provider = "custom",
                    baseUrl = "https://example.invalid/v1",
                    apiKey = "sk-secret-key-123",
                    apiType = "openai",
                    modelName = "model-a"
                )
            )
            db.environmentVariableDao().insertVariable(
                EnvironmentVariable(name = "SECRET_TOKEN", value = "super-secret")
            )
            val normalId = db.conversationDao().insertConversation(
                Conversation(title = "Normal Chat", apiConfigId = cfgId, modelName = "model-a")
            )
            val hiddenId = db.conversationDao().insertConversation(
                Conversation(title = "Hidden Chat", apiConfigId = cfgId, modelName = "model-a", tags = "hidden")
            )
            val privateId = db.conversationDao().insertConversation(
                Conversation(title = "Private Chat", apiConfigId = cfgId, modelName = "model-a", tags = "private")
            )
            db.messageDao().insertMessage(Message(conversationId = normalId, role = "user", content = "normal msg"))
            db.messageDao().insertMessage(Message(conversationId = hiddenId, role = "user", content = "hidden msg"))
            db.messageDao().insertMessage(Message(conversationId = privateId, role = "user", content = "private msg"))

            val writer = StringWriter()
            BackupGraphStore.writeFullSnapshot(
                database = db,
                output = writer,
                includeApiKeys = false,
                includeHiddenConversations = false,
                decryptKey = { it }
            )
            val snapshot = JsonParser.parseString(writer.toString()).asJsonObject
            val tables = snapshot.getAsJsonObject("tables")

            // API keys and secret env vars must be blanked when includeApiKeys = false
            val configs = tables.getAsJsonArray("api_configs")
            assertEquals(1, configs.size())
            assertEquals("", configs[0].asJsonObject.get("apiKey").asString)

            val envVars = tables.getAsJsonArray("environment_variables")
            assertEquals(1, envVars.size())
            assertEquals("", envVars[0].asJsonObject.get("value").asString)

            // Only normal conversation is exported; hidden and private are excluded
            val convs = tables.getAsJsonArray("conversations")
            assertEquals(1, convs.size())
            assertEquals("Normal Chat", convs[0].asJsonObject.get("title").asString)

            val msgs = tables.getAsJsonArray("messages")
            assertEquals(1, msgs.size())
            assertEquals("normal msg", msgs[0].asJsonObject.get("content").asString)

            // Even with includeHiddenConversations = true, private conversations are NEVER exported
            val writerWithHidden = StringWriter()
            BackupGraphStore.writeFullSnapshot(
                database = db,
                output = writerWithHidden,
                includeApiKeys = true,
                includeHiddenConversations = true,
                decryptKey = { it }
            )
            val withHiddenTables = JsonParser.parseString(writerWithHidden.toString())
                .asJsonObject.getAsJsonObject("tables")
            val titlesWithHidden = withHiddenTables.getAsJsonArray("conversations")
                .map { it.asJsonObject.get("title").asString }
            assertTrue("Normal Chat" in titlesWithHidden)
            assertTrue("Hidden Chat" in titlesWithHidden)
            assertFalse("Private Chat must NEVER be exported", "Private Chat" in titlesWithHidden)
            assertEquals("sk-secret-key-123", withHiddenTables.getAsJsonArray("api_configs")[0].asJsonObject.get("apiKey").asString)
        } finally {
            db.close()
        }
    }

    @Test
    fun hiddenConversationLockPbkdf2UpgradeBruteForceLockoutAndBackgroundTimeout() {
        val ctx = appContext()
        val prefs = ctx.getSharedPreferences("hidden_conversation_lock", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        HiddenConversationLock.resetSessionLock()

        // 1. Seed a legacy SHA-256 hash and verify transparent upgrade to PBKDF2 v2
        val salt = "legacy_salt_123"
        val legacyHash = MessageDigest.getInstance("SHA-256")
            .digest("$salt:123456".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        prefs.edit()
            .putString("pin_salt", salt)
            .putString("pin_hash", legacyHash)
            .commit()

        val lock = HiddenConversationLock(ctx)
        assertTrue(lock.verify("123456"))
        val upgradedHash = prefs.getString("pin_hash", "").orEmpty()
        assertTrue("Legacy SHA-256 hash must transparently upgrade to PBKDF2 v2:", upgradedHash.startsWith("v2:"))
        assertNotEquals(legacyHash, upgradedHash)

        // 2. Wrong attempts trigger brute-force lockout after 5 failures
        val t0 = 1_000_000L
        repeat(4) {
            val res = lock.verifyDetailed("000000", nowMs = t0 + it)
            assertTrue(res is HiddenConversationLock.VerifyResult.InvalidPin)
        }
        val fifth = lock.verifyDetailed("000000", nowMs = t0 + 10)
        assertTrue(fifth is HiddenConversationLock.VerifyResult.LockedOut)
        val blocked = lock.verifyDetailed("123456", nowMs = t0 + 20)
        assertTrue("Valid PIN must still be rejected during lockout window", blocked is HiddenConversationLock.VerifyResult.LockedOut)
        val afterLockout = lock.verifyDetailed("123456", nowMs = t0 + 60_000L)
        assertTrue(afterLockout is HiddenConversationLock.VerifyResult.Success)

        // 3. Background > 60 seconds locks session; <= 60 seconds keeps session unlocked
        HiddenConversationLock.unlockSession()
        assertTrue(HiddenConversationLock.isSessionUnlocked)
        HiddenConversationLock.onAppBackgrounded(nowElapsedMs = 10_000L)
        HiddenConversationLock.onAppForegrounded(nowElapsedMs = 69_000L) // 59s <= 60s
        assertTrue("<= 60s in background should stay unlocked", HiddenConversationLock.isSessionUnlocked)

        HiddenConversationLock.onAppBackgrounded(nowElapsedMs = 100_000L)
        HiddenConversationLock.onAppForegrounded(nowElapsedMs = 161_000L) // 61s > 60s
        assertFalse("> 60s in background must auto-lock", HiddenConversationLock.isSessionUnlocked)
    }

    @Test
    fun echoToolHubNeverAutoTriggersWebSearchWhenToggleIsOff() = runBlocking {
        val ctx = appContext()
        val crypto = CryptoManager(ctx)
        val tavily = TavilySearchManager(ctx, crypto)
        val hub = EchoToolHub(ctx, crypto, tavily)
        hub.setDeviceToolsEnabled(false)

        val optionsOff = ChatRequestOptions(enableWebSearch = false)
        val res = hub.enrichUserPrompt(
            userMessage = "请帮我联网搜索一下今天最新的新闻消息",
            options = optionsOff,
            isRoleplay = false
        )
        assertTrue("No search tool records may be produced when enableWebSearch == false", res.toolCalls.isEmpty())
        assertEquals("请帮我联网搜索一下今天最新的新闻消息", res.enrichedPrompt)

        val resNull = hub.enrichUserPrompt(
            userMessage = "查一下最新天气和新闻",
            options = ChatRequestOptions(enableWebSearch = null),
            isRoleplay = false
        )
        assertTrue("No search tool records may be produced when enableWebSearch == null", resNull.toolCalls.isEmpty())
    }

    @Test
    fun echoMacroEngineBlocksEnvVarsUnlessAllowedAndCapsChatVars() {
        val env = mapOf("API_SECRET" to "TOP_SECRET_999")
        val restrictedCtx = EchoMacroEngine.MacroContext(
            charName = "Alice",
            userName = "Bob",
            envVars = env,
            allowMutations = false,
            allowEnvVars = false
        )
        val blocked = EchoMacroEngine.render(
            "Hello {{char}}, leak={{env::API_SECRET}} bare={{API_SECRET}}",
            restrictedCtx
        )
        assertEquals("Hello Alice, leak={{env::API_SECRET}} bare={{API_SECRET}}", blocked.text)
        assertFalse(blocked.text.contains("TOP_SECRET_999"))

        val allowedCtx = restrictedCtx.copy(allowEnvVars = true)
        val allowed = EchoMacroEngine.render(
            "Hello {{char}}, val={{env::API_SECRET}}",
            allowedCtx
        )
        assertEquals("Hello Alice, val=TOP_SECRET_999", allowed.text)

        // Chat variable count and value length caps prevent SQLite CursorWindow bloat
        val hugeVal = "A".repeat(2000)
        val varCtx = EchoMacroEngine.MacroContext(chatVars = mutableMapOf(), allowMutations = true)
        val manyWrites = (1..100).joinToString("") { "{{setvar::k$it::$hugeVal}}" }
        val res = EchoMacroEngine.render(manyWrites, varCtx)
        assertTrue("chatVars key count must be capped at <= 64", res.chatVarsSnapshot.size <= EchoMacroEngine.MAX_CHAT_VAR_ENTRIES)
        assertTrue("Each chatVar value must be capped", res.chatVarsSnapshot.values.all { it.length <= EchoMacroEngine.MAX_CHAT_VAR_VALUE_LENGTH })
    }

    @Test
    fun boundedRegexProtectsAgainstCatastrophicBacktracking() {
        val evil = Regex("(a+)+$")
        val payload = "a".repeat(32) + "!"
        val start = System.currentTimeMillis()
        val matched = BoundedRegex.containsMatchIn(evil, payload, maxCharReads = 50_000, timeoutMs = 150L)
        val elapsed = System.currentTimeMillis() - start
        assertFalse(matched)
        assertTrue("BoundedRegex must abort catastrophic backtracking rapidly (took ${elapsed}ms)", elapsed < 1000L)
    }

    @Test
    fun textDiffHelperBoundsHugeDiffAndSeparatesAsciiFromCjk() {
        // 1. ASCII followed by CJK must not merge into a single token
        val segs = TextDiffHelper.computeDiff("使用Kotlin开发应用", "使用Java开发应用")
        val equalText = segs.filter { it.op == TextDiffHelper.DiffOp.EQUAL }.joinToString("") { it.text }
        assertTrue("Chinese suffix '开发应用' must remain EQUAL", equalText.contains("开发应用"))

        // 2. Huge multi-thousand-line inputs must take bounded linear fallback without OOM
        val oldBig = (1..1000).joinToString("\n") { "old line $it" }
        val newBig = (1..1000).joinToString("\n") { "new line $it" }
        val start = System.currentTimeMillis()
        val diff = TextDiffHelper.computeDiff(oldBig, newBig)
        val elapsed = System.currentTimeMillis() - start
        assertTrue(diff.isNotEmpty())
        assertTrue("Large diff must stay fast via bounded fallback (took ${elapsed}ms)", elapsed < 2000L)
    }

    @Test
    fun markdownInlineParserCapsRecursionRejectsUnsafeSchemesAndPreservesEscapedTags() {
        // 1. URI allowlist
        assertTrue(MarkdownInlineParser.isSafeExternalUrl("https://example.com/a"))
        assertTrue(MarkdownInlineParser.isSafeExternalUrl("http://example.com"))
        assertTrue(MarkdownInlineParser.isSafeExternalUrl("mailto:test@example.com"))
        assertFalse(MarkdownInlineParser.isSafeExternalUrl("javascript:alert(1)"))
        assertFalse(MarkdownInlineParser.isSafeExternalUrl("tel:110"))
        assertFalse(MarkdownInlineParser.isSafeExternalUrl("intent://foo#Intent;end"))
        assertFalse(MarkdownInlineParser.isSafeExternalUrl("file:///etc/passwd"))
        assertFalse(MarkdownInlineParser.isSafeExternalUrl("content://com.aiassistant/secret"))

        // 2. Deeply nested unclosed <font> tags must not throw StackOverflowError
        val deepNested = "<font color=\"#FF0000\">".repeat(200) + "safe text"
        val parsedDeep = MarkdownInlineParser.parseInlineMarkdown(deepNested)
        assertTrue(parsedDeep.text.contains("safe text"))

        // 3. Escaped HTML entities must NOT become active <font> tags
        val escaped = "&lt;font color=\"#FF0000\"&gt;literal&lt;/font&gt;"
        val parsedEscaped = MarkdownInlineParser.parseInlineMarkdown(escaped)
        assertEquals("<font color=\"#FF0000\">literal</font>", parsedEscaped.text)

        // 4. Closing </font> must NOT eat trailing spaces or paired markdown bold
        val afterFont = "<font color=\"#2B7DEP\">重点</font> **加粗**"
        val parsedAfterFont = MarkdownInlineParser.parseInlineMarkdown(afterFont)
        assertEquals("重点 加粗", parsedAfterFont.text)
    }

    @Test
    fun latexUnicodeConverterRespectsCommandWordBoundaries() {
        assertEquals("\\top", LatexUnicodeConverter.parseLaTeXToUnicode("\\top"))
        assertEquals("\\index", LatexUnicodeConverter.parseLaTeXToUnicode("\\index"))
        assertTrue(LatexUnicodeConverter.parseLaTeXToUnicode("a \\to b").contains("→"))
        assertTrue(LatexUnicodeConverter.parseLaTeXToUnicode("x \\in S").contains("∈"))
    }

    @Test
    fun worldBookActivationCountsUserTurnsPreservesInlineRegexCaseAndRespectsMixedKeys() {
        val convId = 424242L
        WorldBookActivation.clearConversationState(convId)

        // Entry with sticky=1 and inline regex using uppercase \S+ (must not be lowercased to \s+)
        val entry = WorldBookEntry(
            id = 1L,
            bookId = 1L,
            name = "StickyRegex",
            keys = "[\"/code_[A-Z]+\\\\S*/\"]",
            content = "Sticky lore content",
            sticky = 1,
            useRegex = false,
            caseSensitive = false
        )
        // Turn 1: user message triggers entry
        val turn1History = listOf(
            Message(id = 1, conversationId = convId, role = "user", content = "trigger code_ABC"),
            Message(id = 2, conversationId = convId, role = "assistant", content = "reply 1")
        )
        val res1 = WorldBookActivation.selectAdvanced(
            entries = listOf(entry),
            currentMessage = "trigger code_ABC",
            historyMessages = turn1History,
            conversationId = convId,
            commitState = true
        )
        assertEquals(1, res1.entries.size)

        // Turn 2 (1 user turn later): sticky=1 MUST keep entry active even without keyword!
        val turn2History = turn1History + listOf(
            Message(id = 3, conversationId = convId, role = "user", content = "unrelated follow-up"),
            Message(id = 4, conversationId = convId, role = "assistant", content = "reply 2")
        )
        val res2 = WorldBookActivation.selectAdvanced(
            entries = listOf(entry),
            currentMessage = "unrelated follow-up",
            historyMessages = turn2History,
            conversationId = convId,
            commitState = true
        )
        assertEquals("sticky=1 must keep entry active on the next user turn", 1, res2.entries.size)

        // Mixed plain + inline regex import must NOT set entry-wide useRegex=true
        val report = WorldBookImport.parse("""
            {"entries":[
              {"keys":["/harbor/i","C++"],"content":"混合词条","enabled":true}
            ]}
        """.trimIndent())
        assertFalse("Mixed plain + regex keys must keep useRegex=false", report.entries[0].draft.useRegex)
    }

    @Test
    fun advancedMemoryEngineAvoidsCrossEntityAndCrossDomainFalseConflicts() {
        val userHome = MemoryItem(id = 1, scope = "user", content = "我住在杭州")
        assertFalse(
            "Company location must NOT overwrite user's residence",
            AdvancedMemoryEngine.detectConflict("公司位于上海浦东", userHome)
        )

        val techPref = MemoryItem(id = 2, scope = "user", content = "偏好使用Kotlin开发")
        assertFalse(
            "UI dark theme preference must NOT overwrite programming language preference",
            AdvancedMemoryEngine.detectConflict("偏好使用深色主题界面", techPref)
        )

        // 90-day half-life must not be clamped to 30 days
        val now = 1_800_000_000_000L
        val sixtyDaysAgo = now - 60L * 86_400_000L
        val identityMem = MemoryItem(id = 3, scope = "user", category = "IDENTITY", content = "我是工程师", updatedAt = sixtyDaysAgo)
        val scoreIdentity = AdvancedMemoryEngine.calculateHybridScore(identityMem, setOf("工程师"), emptySet(), 1L, now)
        val factMem = MemoryItem(id = 4, scope = "user", category = "FACT", content = "我是工程师", updatedAt = sixtyDaysAgo)
        val scoreFact = AdvancedMemoryEngine.calculateHybridScore(factMem, setOf("工程师"), emptySet(), 1L, now)
        assertTrue("IDENTITY (90d half-life) should decay slower than FACT (14d half-life)", scoreIdentity > scoreFact)
    }

    @Test
    fun smartMemoryExtractorPreservesLeadingNumericYears() {
        val (refined, _) = SmartMemoryExtractor.refineMemoryContent("2026年毕业并入职杭州")
        assertTrue("Leading year '2026' must not be stripped as a bullet: got '$refined'", refined.contains("2026年毕业"))
    }

    @Test
    fun contentPruningHelperPrunesRealToolOutputBlocks() {
        val userWithTool = """
            【实时气象报告 - 北京】
            当前温度：22°C
            相对湿度：45%
            风速：3m/s

            以下是联网搜索得到的实时参考资料。
            1. 标题
            摘要内容很长

            【用户输入的问题/指令】
            今天北京天气怎样？
        """.trimIndent()
        val pruned = ContentPruningHelper.pruneMessageContent(userWithTool)
        assertTrue("Original user question must be preserved", pruned.contains("今天北京天气怎样？"))
        assertFalse("Weather tool payload should be pruned in L1", pruned.contains("相对湿度：45%"))
        assertFalse("Search tool payload should be pruned in L1", pruned.contains("摘要内容很长"))
        assertTrue("Pruning placeholder should be inserted", pruned.contains("[联网与工具调用信息已省略]"))
    }

    @Test
    fun storyExportHelperProducesValidEpub3AndPreservesChapterBoundaries() {
        val chapters = listOf(
            StoryChapter(id = 1L, conversationId = 10L, chapterIndex = 1, title = "第 1 章", startMessageId = 100L, endMessageId = 101L)
        )
        // Start message 100 is a user prompt (filtered from body), reply 101 is assistant narrative
        val messages = listOf(
            Message(id = 100L, conversationId = 10L, role = "user", content = "开始第一章"),
            Message(id = 101L, conversationId = 10L, role = "assistant", content = "海风吹过\u0007旧港口。")
        )
        val md = StoryExportHelper.exportMarkdown(bookTitle = "海港往事", chapters = chapters, messages = messages)
        assertFalse("Should not duplicate '第 1 章 第 1 章'", md.contains("第 1 章 第 1 章"))
        assertTrue("Chapter narrative must be preserved even when startMessageId is a user message", md.contains("海风吹过"))

        val epubBytes = StoryExportHelper.exportEpubBytes(bookTitle = "海港往事", chapters = chapters, messages = messages)
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(epubBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        val opf = entries["OEBPS/content.opf"]
        assertNotNull("EPUB must contain OEBPS/content.opf", opf)
        assertTrue("EPUB 3 requires dcterms:modified meta", opf!!.contains("dcterms:modified"))
        val chapterXhtml = entries.entries.firstOrNull { it.key.endsWith(".xhtml") && it.key != "OEBPS/nav.xhtml" }?.value
        assertNotNull(chapterXhtml)
        assertFalse("Illegal XML control char 0x07 must be stripped", chapterXhtml!!.contains('\u0007'))
        assertTrue(chapterXhtml.contains("海风吹过"))
    }

    @Test
    fun compressionTierAllowsCustomTierAutoUpgradeAndSemanticEmbeddingGuardsNaN() {
        val recommended = CompressionTierPolicy.evaluateAutoUpgrade(
            currentTier = CompressionTier.LC,
            usagePercent = 0.96f,
            autoEnabled = true,
            thresholdL2 = 0.72f,
            thresholdL3 = 0.85f,
            thresholdL4 = 0.93f
        )
        assertEquals("LC must be allowed to auto-upgrade to L4 when exceeding thresholdL4", CompressionTier.L4, recommended)

        assertEquals(0f, SemanticEmbeddingEngine.cosineSimilarity(floatArrayOf(Float.NaN, 1f), floatArrayOf(1f, 1f)), 0f)
        assertEquals(0f, SemanticEmbeddingEngine.cosineSimilarity(floatArrayOf(Float.POSITIVE_INFINITY, 1f), floatArrayOf(1f, 1f)), 0f)
    }

    @Test
    fun boundedInputValidatesLimitAndFormatsSmallBytes() {
        assertThrows(IllegalArgumentException::class.java) {
            BoundedInput.bytes(ByteArrayInputStream(byteArrayOf(1, 2, 3)), limit = -1)
        }
        val ex = assertThrows(IllegalArgumentException::class.java) {
            BoundedInput.bytes(ByteArrayInputStream(ByteArray(2048)), limit = 1024)
        }
        assertFalse("Small limit error should not display '0 MB'", ex.message.orEmpty().contains("0 MB"))
    }

    @Test
    fun apiResponseTextHandlesDeeplyNestedArraysWithoutStackOverflow() {
        var arr = JsonArray()
        repeat(80) {
            val outer = JsonArray()
            outer.add(arr)
            arr = outer
        }
        // Must gracefully cap recursion instead of throwing StackOverflowError
        assertNull(ApiResponseText.embeddedReasoning(arr))
    }

    @Test
    fun roomLegacyRepairMigrationsAndMigration40To41BuildValidSchema() {
        val ctx = appContext()
        val dbName = "legacy_repair_verify_${System.nanoTime()}.db"
        ctx.deleteDatabase(dbName)
        try {
            // Create a minimal Room v10 database and migrate it through LEGACY_REPAIR_MIGRATIONS -> v41
            val helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(ctx)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL("CREATE TABLE IF NOT EXISTS conversations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL DEFAULT '')")
                        }
                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build()
            )
            helper.writableDatabase.close()
            helper.close()

            // Now open with Room AppDatabase (v41) using full LEGACY_REPAIR_MIGRATIONS (triggers 10->23->...->41 + schema validation!)
            val migrated = Room.databaseBuilder(ctx, AppDatabase::class.java, dbName)
                .addMigrations(*AppDatabaseMigrations.LEGACY_REPAIR_MIGRATIONS)
                .allowMainThreadQueries()
                .build()
            try {
                // Trigger onOpen + Room's full onValidateSchema check
                assertNotNull(migrated.openHelper.writableDatabase)
                // Verify MIGRATION_40_41 indices exist
                val indices = mutableSetOf<String>()
                migrated.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='index'").use { cursor ->
                    while (cursor.moveToNext()) indices += cursor.getString(0)
                }
                assertTrue("index_api_usage_stats_timestamp must exist", "index_api_usage_stats_timestamp" in indices)
                assertTrue("index_api_usage_stats_provider must exist", "index_api_usage_stats_provider" in indices)
                assertTrue("index_conversation_branches_childConversationId must exist", "index_conversation_branches_childConversationId" in indices)
                assertTrue("index_roleplay_sessions_conversationId must exist", "index_roleplay_sessions_conversationId" in indices)
            } finally {
                migrated.close()
            }
        } finally {
            ctx.deleteDatabase(dbName)
        }
    }
}
