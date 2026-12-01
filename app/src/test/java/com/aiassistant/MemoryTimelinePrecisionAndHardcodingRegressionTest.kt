package com.aiassistant

import androidx.room.Room
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.data.repository.AiRepository
import com.aiassistant.data.repository.RoleplayRepository
import com.aiassistant.domain.model.*
import com.aiassistant.utils.*
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * 长对话记忆精度、M3 独立分块、M2 向量降噪与全池复用、普通对话角色扮演隔离、
 * 称呼冲突覆写、硬编码清理及时间线/设定检索工作台的端到端回归测试。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MemoryTimelinePrecisionAndHardcodingRegressionTest {

    @Before
    fun setUpHttpAccess() {
        HttpTestAccess.start()
    }

    @After
    fun tearDownHttpAccess() {
        HttpTestAccess.stop()
    }

    private class LocalEndpoint(
        private val responder: (path: String, socket: Socket, body: JsonObject) -> Unit
    ) : AutoCloseable {
        private val server = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
        private val executor = Executors.newCachedThreadPool()
        val payloads = CopyOnWriteArrayList<JsonObject>()
        val paths = CopyOnWriteArrayList<String>()
        val failures = CopyOnWriteArrayList<Throwable>()
        val url: String = "http://127.0.0.1:${server.localPort}/v1"

        init {
            HttpTestAccess.allow(url)
            executor.submit {
                while (!server.isClosed) {
                    val socket = try { server.accept() } catch (_: Exception) { break }
                    executor.submit {
                        socket.use {
                            try {
                                val (path, body) = readRequest(it)
                                paths += path
                                payloads += body
                                responder(path, it, body)
                            } catch (e: Throwable) {
                                failures += e
                            }
                        }
                    }
                }
            }
        }

        override fun close() {
            runCatching { server.close() }
            executor.shutdownNow()
        }

        private fun readRequest(socket: Socket): Pair<String, JsonObject> {
            val input = socket.getInputStream()
            val headerBytes = ByteArrayOutputStream()
            while (true) {
                val b = input.read()
                if (b < 0) break
                headerBytes.write(b)
                val arr = headerBytes.toByteArray()
                if (arr.size >= 4 &&
                    arr[arr.size - 4] == '\r'.code.toByte() &&
                    arr[arr.size - 3] == '\n'.code.toByte() &&
                    arr[arr.size - 2] == '\r'.code.toByte() &&
                    arr[arr.size - 1] == '\n'.code.toByte()
                ) break
            }
            val headers = headerBytes.toString(StandardCharsets.UTF_8.name())
            val firstLine = headers.lineSequence().firstOrNull().orEmpty()
            val path = firstLine.split(' ').getOrNull(1).orEmpty()
            val length = headers.lineSequence()
                .firstOrNull { it.startsWith("Content-Length:", ignoreCase = true) }
                ?.substringAfter(":")?.trim()?.toIntOrNull() ?: 0
            val bodyBytes = ByteArray(length)
            var offset = 0
            while (offset < length) {
                val n = input.read(bodyBytes, offset, length - offset)
                if (n < 0) break
                offset += n
            }
            val raw = String(bodyBytes, StandardCharsets.UTF_8).ifBlank { "{}" }
            return path to JsonParser.parseString(raw).asJsonObject
        }
    }

    private fun writeHttp(socket: Socket, body: String, status: String = "200 OK", contentType: String = "application/json") {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val out = socket.getOutputStream()
        out.write(
            "HTTP/1.1 $status\r\nContent-Type: $contentType; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                .toByteArray(StandardCharsets.UTF_8)
        )
        out.write(bytes)
        out.flush()
    }

    private fun chatReply(socket: Socket, content: String) {
        val payload = mapOf(
            "id" to "cmp-reg",
            "choices" to listOf(mapOf("index" to 0, "message" to mapOf("role" to "assistant", "content" to content), "finish_reason" to "stop")),
            "usage" to mapOf("prompt_tokens" to 32, "completion_tokens" to 24, "total_tokens" to 56)
        )
        writeHttp(socket, Gson().toJson(payload))
    }

    private fun streamReply(socket: Socket, text: String = "收到。") {
        val sse = "data: {\"choices\":[{\"delta\":{\"content\":\"$text\"},\"finish_reason\":null}]}\n\n" +
            "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}\n\n" +
            "data: [DONE]\n\n"
        writeHttp(socket, sse, contentType = "text/event-stream")
    }

    private class RepoFixture : AutoCloseable {
        val context = RuntimeEnvironment.getApplication()
        val db: AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val settings = PersonalizationManager(context)
        private val unsafeClass = Class.forName("sun.misc.Unsafe")
        private val unsafe = unsafeClass.getDeclaredField("theUnsafe").let { it.isAccessible = true; it.get(null) }
        private val crypto = unsafeClass.getMethod("allocateInstance", Class::class.java).invoke(unsafe, CryptoManager::class.java) as CryptoManager
        private val prevInstance: AiAssistantApp?
        val repository: AiRepository
        val roleplayRepository: RoleplayRepository

        init {
            val field = AiAssistantApp::class.java.getDeclaredField("instance")
            field.isAccessible = true
            prevInstance = field.get(null) as? AiAssistantApp
            val app = AiAssistantApp()
            val dbField = AiAssistantApp::class.java.getDeclaredField("database")
            dbField.isAccessible = true
            dbField.set(app, db)
            field.set(null, app)

            settings.setModelRetryEnabled(false)
            settings.setBackupKeyFallbackEnabled(false)
            settings.saveSettings(
                PersonalizationSettings(
                    autoMemoryEnabled = true,
                    auxiliaryMemoryEnabled = false,
                    embeddingEnabled = false,
                    enableSettingContinuityAnchor = true,
                    enablePlotChunkRecall = true,
                    sensitiveCompressionMode = EchoSensitiveCompressionMode.ROLEPLAY_AUTO
                )
            )
            repository = AiRepository(
                folderDao = db.folderDao(),
                apiConfigDao = db.apiConfigDao(),
                conversationDao = db.conversationDao(),
                messageDao = db.messageDao(),
                usageStatDao = db.usageStatDao(),
                environmentVariableDao = db.environmentVariableDao(),
                promptTemplateDao = db.promptTemplateDao(),
                memoryDao = db.memoryDao(),
                conversationBranchDao = db.conversationBranchDao(),
                selectedModelDao = db.selectedModelDao(),
                cryptoManager = crypto,
                personalizationManager = settings,
                tavilySearchManager = TavilySearchManager(context, crypto),
                worldBookDao = db.worldBookDao(),
                timelineNodeDao = db.timelineNodeDao(),
                summaryChunkDao = db.summaryChunkDao(),
                vectorEmbeddingDao = db.vectorEmbeddingDao()
            )
            roleplayRepository = RoleplayRepository(
                characterProfileDao = db.characterProfileDao(),
                roleplayScenarioDao = db.roleplayScenarioDao(),
                roleplaySessionDao = db.roleplaySessionDao(),
                roleplayMemoryDao = db.roleplayMemoryDao(),
                characterTagDao = db.characterTagDao(),
                worldBookDao = db.worldBookDao(),
                messageDao = db.messageDao(),
                conversationDao = db.conversationDao(),
                memoryDao = db.memoryDao()
            )
        }

        suspend fun createConversation(
            url: String,
            model: String = "synthetic-model",
            tags: String? = null,
            systemPrompt: String? = null,
            extMem: Boolean = false,
            enableTimeline: Boolean? = null
        ): Pair<ApiConfig, Long> {
            val cfgId = db.apiConfigDao().insertConfig(
                ApiConfig(name = "reg", provider = "openai", apiType = "openai", baseUrl = url, apiKey = "sk-reg", modelName = model, isEnabled = true)
            )
            val cfg = db.apiConfigDao().getConfigById(cfgId)!!
            val convId = db.conversationDao().insertConversation(
                Conversation(
                    title = "reg-conv",
                    apiConfigId = cfgId,
                    modelName = model,
                    tags = tags,
                    systemPrompt = systemPrompt,
                    enableSessionMemory = true,
                    enableTimeline = enableTimeline,
                    enableExternalMemory = extMem,
                    contextWindowTokens = 32768
                )
            )
            return cfg to convId
        }

        override fun close() {
            val field = AiAssistantApp::class.java.getDeclaredField("instance")
            field.isAccessible = true
            field.set(null, prevInstance)
            db.close()
        }
    }

    // ==================== 1. M3 独立分块增量提取 & 旧版累计块自动屏蔽 ====================

    @Test
    fun multiBatchDualCompressionProducesIndependentDeltaChunksWithPerBatchTimeTagsAndUpdatedState() = runBlocking {
        val batchNum = AtomicInteger(0)
        LocalEndpoint { _, socket, _ ->
            val n = batchNum.incrementAndGet()
            val reply = if (n == 1) {
                """
                <segment_time>第1天·傍晚</segment_time>
                <segment_summary>两人在老城区逛完补给站后去夜市吃焖面，当时林岚称呼对方为合成船长。</segment_summary>
                <rolling_summary>
                【当前最新有效状态（最新进展覆盖旧值）】
                - 当前时间与地点：第1天·傍晚，夜市
                - 当前有效称呼：合成船长
                【仍有效的长期约束与未决伏笔】
                - 暂无
                【已完结的过往脉络（仅背景，非今日待办）】
                - 第1天傍晚：采买补给并吃焖面（已结束）。
                </rolling_summary>
                """.trimIndent()
            } else {
                """
                <segment_time>两周后·周三晚</segment_time>
                <segment_summary>两人关系拉近，合成领航员明确要求林岚今后改口称呼自己为“阿航”，不再叫“合成船长”。</segment_summary>
                <rolling_summary>
                【当前最新有效状态（最新进展覆盖旧值）】
                - 当前时间与地点：两周后·周三晚，公寓书房
                - 当前有效称呼：阿航（原“合成船长”已作废，禁止再用）
                【仍有效的长期约束与未决伏笔】
                - 称呼必须严格使用“阿航”
                【已完结的过往脉络（仅背景，非今日待办）】
                - 第1天傍晚：采买补给并吃焖面（已完结，非今日计划）。
                </rolling_summary>
                """.trimIndent()
            }
            chatReply(socket, reply)
        }.use { ep -> RepoFixture().use { f ->
            val (_, convId) = f.createConversation(ep.url, systemPrompt = "你是一个细腻的角色扮演搭档")
            f.db.conversationDao().updateConversation(
                f.db.conversationDao().getConversationById(convId)!!.copy(
                    currentStoryTime = "两周后·周三晚",
                    compressionTier = CompressionTier.L4.level
                )
            )
            // 38 条消息 -> 普通对话角色扮演每批上限 18 条，压 36 条留 2 条 -> 严格拆 2 批
            (1..38).forEach { i ->
                f.db.messageDao().insertMessage(
                    Message(
                        conversationId = convId,
                        role = if (i % 2 == 1) "user" else "assistant",
                        content = if (i <= 18) "第${i}段开篇剧情：采买补给买菜再去吃焖面，喊你合成船长。"
                        else "第${i}段后续剧情：两周后正式改口，以后只叫阿航。",
                        createdAt = i.toLong()
                    )
                )
            }
            val result = f.repository.compressConversationContext(convId)
            assertTrue("双段分批压缩应成功: ${result.exceptionOrNull()?.message}", result.isSuccess)

            val chunks = f.db.summaryChunkDao().getChunksList(convId)
            assertEquals(2, chunks.size)
            assertTrue("第 1 段应存独立增量块", chunks[0].sourceKind.endsWith("_DELTA"))
            assertTrue("第 2 段应存独立增量块", chunks[1].sourceKind.endsWith("_DELTA"))
            assertEquals("第 1 段必须保留自身时间标签而非被最新故事时间污染", "第1天·傍晚", chunks[0].timeRangeTag)
            assertEquals("第 2 段应记录自身时间标签", "两周后·周三晚", chunks[1].timeRangeTag)
            assertFalse("第 1 段不应包含第 2 段之后的改口内容", chunks[0].summaryText.contains("阿航"))
            assertFalse("第 2 段独立摘要不应复述第 1 段吃焖面", chunks[1].summaryText.contains("吃焖面"))

            val rolling = f.db.conversationDao().getConversationById(convId)!!.rollingSummary.orEmpty()
            assertTrue("滚动摘要必须反映最新称呼状态", rolling.contains("当前有效称呼：阿航"))
            assertEquals("独立分块均应通过独立性校验", 2, LongTermMemoryEngine.filterIndependentPlotChunks(chunks).size)
        } }
    }

    @Test
    fun legacyCumulativeChunksAreFilteredOutAndDailyGenericQueryDoesNotFalseRecallOpeningBbq() {
        val baseText = "两人第1天傍晚一起去补给站采购并吃了焖面，林岚称呼对方为合成船长，随后约定周末整理档案。"
        val legacyChunks = listOf(
            ConversationSummaryChunk(id = 1, conversationId = 1, chunkIndex = 0, startMessageId = 1, endMessageId = 18, summaryText = baseText, sourceKind = "MODEL"),
            ConversationSummaryChunk(id = 2, conversationId = 1, chunkIndex = 1, startMessageId = 19, endMessageId = 36, summaryText = "$baseText 后来两人去了医院复查。", sourceKind = "MODEL"),
            ConversationSummaryChunk(id = 3, conversationId = 1, chunkIndex = 2, startMessageId = 37, endMessageId = 54, summaryText = "$baseText 后来两人去了医院复查，并在车站道别。", sourceKind = "MODEL"),
            ConversationSummaryChunk(id = 4, conversationId = 1, chunkIndex = 3, startMessageId = 55, endMessageId = 72, summaryText = "$baseText 后来两人去了医院复查，并在车站道别，改口叫阿航。", sourceKind = "MODEL")
        )
        val filtered = LongTermMemoryEngine.filterIndependentPlotChunks(legacyChunks)
        assertTrue("旧版高重叠累计块应被自动过滤，不进入 M3 四分召回", filtered.size < 4)

        // 构造 4 个真正独立的分块，测试日常闲聊不会误触发早期吃焖面召回
        val independentChunks = listOf(
            ConversationSummaryChunk(id = 11, conversationId = 1, chunkIndex = 0, startMessageId = 1, endMessageId = 18, timeRangeTag = "第1天·傍晚", summaryText = "两人去夜市吃铁锅焖面，路过码头补给站买了柠檬水。", sourceKind = "MODEL_DELTA"),
            ConversationSummaryChunk(id = 12, conversationId = 1, chunkIndex = 1, startMessageId = 19, endMessageId = 36, timeRangeTag = "第4天·上午", summaryText = "在档案馆核对旧城水文地图并复印蓝图。", sourceKind = "MODEL_DELTA"),
            ConversationSummaryChunk(id = 13, conversationId = 1, chunkIndex = 2, startMessageId = 37, endMessageId = 54, timeRangeTag = "两周后·周二", summaryText = "雨夜停电，两人点起应急灯核对账本。", sourceKind = "MODEL_DELTA"),
            ConversationSummaryChunk(id = 14, conversationId = 1, chunkIndex = 3, startMessageId = 55, endMessageId = 72, timeRangeTag = "两周后·周三", summaryText = "明确改口称呼为阿航，讨论明早项目汇报。", sourceKind = "MODEL_DELTA")
        )
        // 日常句 + bge-m3 风格的高基线噪声向量（全部 ~0.38）
        val noisyBgeSims = mapOf(11L to 0.38f, 12L to 0.37f, 13L to 0.39f, 14L to 0.38f)
        val dailyResult = LongTermMemoryEngine.selectPlotChunksForContext(
            chunks = independentChunks,
            query = "今天晚上一起回去吧，好累啊",
            vectorSimilarities = noisyBgeSims,
            currentStateHeader = "当前有效称呼：阿航"
        )
        assertNull("日常通用句+bge高基线噪声不得误召回早期吃焖面/补给站分块", dailyResult.dynamicRecalledBlock)
        assertTrue("Zone 1 应携带最新状态摘要头", dailyResult.staticSummaryBlock.orEmpty().contains("当前有效称呼：阿航"))

        // 明确提及焖面时才召回，且附带过往背景防污染警示
        val explicitResult = LongTermMemoryEngine.selectPlotChunksForContext(
            chunks = independentChunks,
            query = "你还记得上次那家铁锅焖面摊在哪条街吗",
            vectorSimilarities = mapOf(11L to 0.72f, 12L to 0.35f, 13L to 0.34f, 14L to 0.33f)
        )
        assertNotNull("明确询问焖面时应召回早期分块", explicitResult.dynamicRecalledBlock)
        assertTrue(explicitResult.dynamicRecalledBlock!!.contains("铁锅焖面"))
        assertTrue("召回块必须明确声明是已发生的早期回忆而非今日计划", explicitResult.dynamicRecalledBlock!!.contains("非当前时间或今日待办"))
    }

    // ==================== 2. M2 向量降噪（bge-m3 自适应阈值）与单轮一次查询全池复用 ====================

    @Test
    fun adaptiveVectorThresholdRejectsUniformAnisotropicNoiseAndAcceptsTrueMatch() {
        val uniformNoise = listOf(0.37f, 0.38f, 0.39f, 0.40f, 0.38f)
        val noiseFloor = SemanticEmbeddingEngine.adaptiveVectorThreshold(uniformNoise)
        assertTrue("中位数 0.38 场景下阈值应抬升至 ~0.46，彻底过滤 0.40 噪声", noiseFloor > 0.44f)
        assertTrue(uniformNoise.all { it < noiseFloor })

        val withRealHit = listOf(0.37f, 0.38f, 0.39f, 0.38f, 0.64f)
        val hitFloor = SemanticEmbeddingEngine.adaptiveVectorThreshold(withRealHit)
        assertTrue("真实语义命中 0.64 必须高于自适应阈值", 0.64f >= hitFloor)
        assertTrue("背景噪声 0.39 必须被拦截", 0.39f < hitFloor)
    }

    @Test
    fun singleChatTurnEncodesQueryVectorOnceAcrossSessionTimelineGlobalAndPlotChunkPools() = runBlocking {
        val queryEncodeCalls = AtomicInteger(0)
        LocalEndpoint { path, socket, body ->
            if (path.contains("/embeddings")) {
                val inputs = body.getAsJsonArray("input").map { it.asString }
                if (inputs.size == 1 && inputs[0].contains("海滨灯塔钥匙")) {
                    queryEncodeCalls.incrementAndGet()
                }
                val data = inputs.mapIndexed { idx, text ->
                    val vec = when {
                        text.contains("海滨灯塔") || text.contains("灯塔") || text.contains("航标") -> listOf(0.98f, 0.12f, 0.05f, 0.02f)
                        else -> listOf(0.10f, 0.95f, 0.15f, 0.10f)
                    }
                    mapOf("index" to idx, "embedding" to vec)
                }
                writeHttp(socket, Gson().toJson(mapOf("data" to data, "usage" to mapOf("prompt_tokens" to 8, "total_tokens" to 8))))
            } else {
                streamReply(socket)
            }
        }.use { ep -> RepoFixture().use { f ->
            val (cfg, convId) = f.createConversation(ep.url, extMem = true)
            f.db.memoryDao().insertMemory(MemoryItem(scope = "user", content = "用户收藏了复古黄铜航标罗盘", category = "FACT"))
            f.db.memoryDao().insertMemory(MemoryItem(scope = "conversation", conversationId = convId, content = "【地点线索】废弃航标塔底层的铁门需要三叶钥匙", category = "FACT"))
            f.db.timelineNodeDao().insertTimelineNode(
                TimelineNode(conversationId = convId, timeTag = "第1天", event = "在码头拾获刻有航标徽记的铜牌", orderIndex = 1)
            )
            // 预写入 4 个独立分块并设置 rollingSummary
            f.db.conversationDao().updateConversation(
                f.db.conversationDao().getConversationById(convId)!!.copy(rollingSummary = "【当前最新有效状态】\n继续探索港口。")
            )
            listOf(
                "在旧航标值班室发现暗格线索。",
                "前往市集补给淡水和干粮。",
                "雨天休整并抄录旧日记。",
                "准备次日出发核对潮汐表。"
            ).forEachIndexed { idx, summary ->
                f.db.summaryChunkDao().insertChunk(
                    ConversationSummaryChunk(
                        conversationId = convId, chunkIndex = idx, startMessageId = (idx * 2 + 1).toLong(),
                        endMessageId = (idx * 2 + 2).toLong(), timeRangeTag = "第${idx + 1}天",
                        summaryText = summary, sourceKind = "MODEL_DELTA"
                    )
                )
            }

            f.settings.saveSettings(
                f.settings.getSettings().copy(
                    embeddingEnabled = true,
                    embeddingApiConfigId = cfg.id,
                    embeddingModel = "bge-m3"
                )
            )
            // 先全量建索：应一次性覆盖全局记忆 + 会话设定 + 时间线 + 独立剧情块
            val stats = f.repository.rebuildGlobalMemoryEmbeddings().getOrThrow()
            assertEquals(1, stats.indexedGlobalMemories)
            assertEquals(1, stats.indexedSessionItems)
            assertEquals(1, stats.indexedTimelineNodes)
            assertEquals(4, stats.indexedSummaryChunks)
            assertEquals(4, stats.dimension)

            queryEncodeCalls.set(0)
            f.repository.sendChatMessageWithConfig(
                cfg, convId, "我们去看看海滨灯塔钥匙能不能打开那扇门",
                onToken = {}, onComplete = { _, _, _ -> }, onError = { fail(it) }
            )
            assertEquals("单轮请求跨 4 个候选池仅允许编码 1 次查询向量", 1, queryEncodeCalls.get())
            val chatPayload = ep.payloads.last { it.has("messages") }.toString()
            assertTrue("应通过语义向量命中并注入航标罗盘全局记忆", chatPayload.contains("复古黄铜航标罗盘"))
            assertTrue("应通过语义向量召回第1段独立剧情块", chatPayload.contains("旧航标值班室"))
            assertTrue(ep.failures.toString(), ep.failures.isEmpty())
        } }
    }

    // ==================== 3. 普通对话角色扮演称呼冲突覆写 & 镜像同步 ====================

    @Test
    fun ordinaryRoleplayChatRoutesAddressRevisionIntoSessionScopeAndReconcilesOldAddress() = runBlocking {
        val capturedPrompts = CopyOnWriteArrayList<String>()
        LocalEndpoint { _, socket, body ->
            val prompt = body.getAsJsonArray("messages").joinToString { it.asJsonObject.get("content").asString }
            capturedPrompts += prompt
            // 模型收到既有设定后，明确输出 REVISE 将“合成船长”修订为“阿航”
            val idMatch = Regex(""""id"\s*:\s*(\d+)""").find(prompt)
            val oldId = idMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            chatReply(
                socket,
                """{"action":"REVISE","targetMemoryId":$oldId,"category":"角色设定","content":"称呼用户为阿航，不再叫合成船长","evidence":"别再叫合成船长了，以后改叫我阿航","changeReason":"用户明确要求变更称呼"}"""
            )
        }.use { ep -> RepoFixture().use { f ->
            val (cfg, convId) = f.createConversation(
                ep.url,
                systemPrompt = "我们来玩角色扮演，你是我的同事林岚。",
                enableTimeline = false
            )
            val oldId = f.repository.addConversationMemory(convId, "【角色设定】林岚称呼用户为合成船长")
            val msgId = f.repository.saveMessage(
                Message(conversationId = convId, role = "user", content = "以后别再叫合成船长了，改叫我阿航吧")
            )

            // 1. 普通对话角色扮演不得被 isStudioRoleplayConversation 拦截，且强制路由到 conversation 作用域
            val candidate = f.repository.processSavedMessageMemory(msgId, cfg.id, cfg.modelName)
            assertNotNull("普通对话角色扮演应允许提取会话内称呼修订", candidate)
            assertEquals("conversation", candidate!!.suggestedScope)
            assertEquals("REVISE", candidate.action)
            assertEquals(oldId, candidate.targetMemoryId)
            assertTrue("发给模型的候选列表必须包含原合成船长设定 ID", capturedPrompts.single().contains("\"id\":$oldId"))
            assertTrue("全局记忆必须零污染", f.db.memoryDao().getAllActiveGlobalMemories().isEmpty())

            // 2. 确认保存修订后，原设定被覆写为“阿航”，不存在新旧并存
            f.repository.saveConfirmedMemory(
                content = candidate.distilledContent,
                scope = candidate.suggestedScope,
                conversationId = convId,
                sourceMessageId = msgId,
                targetMemoryId = candidate.targetMemoryId,
                previousContent = candidate.previousContent,
                action = candidate.action
            )
            val after = f.db.memoryDao().getAllActiveConversationMemories(convId)
            assertEquals(1, after.size)
            assertTrue(after.single().content.contains("阿航"))
            assertFalse(after.single().content.contains("称呼用户为合成船长"))
        } }
    }

    @Test
    fun detectConflictCatchesThirdPersonAddressChangesAndMirrorSyncPreventsStaleResurrection() = runBlocking {
        // 1. 规则冲突检测覆盖第三人称与提炼句式
        val oldMem = MemoryItem(id = 1, scope = "conversation", conversationId = 1, content = "【角色设定】林岚称呼用户为合成船长")
        assertTrue(
            "第三人称称呼变更必须被识别为排他冲突",
            AdvancedMemoryEngine.detectConflict("【角色设定】称呼用户为阿航", oldMem)
        )

        // 2. Roleplay 镜像同步与过时 currentPlotSummary 屏蔽
        RepoFixture().use { f ->
            val (_, convId) = f.createConversation("https://unused.invalid", tags = "roleplay")
            val sessionId = f.db.roleplaySessionDao().insertSession(
                RoleplaySession(conversationId = convId, currentPlotSummary = "旧静态摘要：第1天准备去吃焖面。")
            )
            val memId = f.repository.addConversationMemory(convId, "【角色设定】称呼用户为合成船长")
            f.db.roleplayMemoryDao().insertMemory(
                RoleplayMemory(sessionId = sessionId, memoryType = "fact", content = "【角色设定】称呼用户为合成船长", isPinned = true)
            )
            f.db.roleplayMemoryDao().insertMemory(
                RoleplayMemory(sessionId = sessionId, memoryType = "fact", content = "原生角色暗线秘密", isPinned = true)
            )

            // 修改会话记忆 -> 镜像同步更新
            val currentMem = f.db.memoryDao().getMemoryById(memId)!!
            f.repository.updateMemory(currentMem.copy(content = "【角色设定】称呼用户为阿航"))
            val mirrorsAfterUpdate = f.db.roleplayMemoryDao().getPinnedFacts(sessionId).map { it.content }
            assertTrue("镜像应同步更新为阿航", mirrorsAfterUpdate.any { it.contains("阿航") })
            assertFalse("旧合成船长镜像必须被替换", mirrorsAfterUpdate.any { it.contains("合成船长") })
            assertTrue("原生非镜像事实必须保留", mirrorsAfterUpdate.any { it.contains("原生角色暗线秘密") })

            // 当存在更新的 rollingSummary 时，assembleRoleplayContext 必须屏蔽过时的 currentPlotSummary
            f.db.conversationDao().updateRollingSummary(convId, "【当前最新有效状态】\n当前称呼为阿航。", 10L, System.currentTimeMillis())
            val ctx = f.roleplayRepository.assembleRoleplayContext(
                sessionId = sessionId,
                globalSystemPrompt = null,
                userMessage = null,
                queryText = null,
                includeHistory = false,
                includeWorldBook = false,
                includeTimelineContext = false,
                includeSessionMemories = false
            )
            assertFalse("存在 rollingSummary 时不得重复注入过时的静态 currentPlotSummary", ctx.contains("旧静态摘要"))
            assertFalse("聊天主链路 includeSessionMemories=false 时应去重已镜像的会话记忆", ctx.contains("称呼用户为阿航"))
            assertTrue("原生角色暗线秘密仍须保留", ctx.contains("原生角色暗线秘密"))

            // 删除会话记忆 -> 对应镜像一并清理
            f.repository.deleteMemory(memId)
            val mirrorsAfterDelete = f.db.roleplayMemoryDao().getPinnedFacts(sessionId).map { it.content }
            assertFalse("删除会话设定后镜像不得残留复活", mirrorsAfterDelete.any { it.contains("阿航") })
            assertTrue("原生角色暗线秘密不受删除影响", mirrorsAfterDelete.any { it.contains("原生角色暗线秘密") })
        }
    }

    // ==================== 4. 硬编码清理回归测试 ====================

    @Test
    fun harmfulHardcodingsRemovedFromPromptsExtractorAndDirectiveClassifier() = runBlocking {
        // 1. 默认辅助记忆提示词不再包含硬编码个人称呼或互相矛盾的 IGNORE 指令
        assertFalse(PersonalizationManager.DEFAULT_AUXILIARY_MEMORY_PROMPT.contains("心爱的哥哥"))
        assertFalse(PersonalizationManager.DEFAULT_AUXILIARY_MEMORY_PROMPT.contains("IGNORE"))

        // 2. SmartMemoryExtractor 不再把普通亲属/朋友关系误判为角色设定
        val (refinedRel, _) = SmartMemoryExtractor.refineMemoryContent("我哥哥在上海一家医院工作")
        assertFalse("日常亲属提及不得被硬编码强行归类为角色设定", refinedRel.startsWith("角色设定："))

        // 3. “老板”不再让普通叙事事实被强行提权到 Zone 1 <confirmed_constraints>
        LocalEndpoint { _, socket, _ -> streamReply(socket) }.use { ep -> RepoFixture().use { f ->
            val (cfg, convId) = f.createConversation(ep.url)
            f.db.memoryDao().insertMemory(
                MemoryItem(scope = "conversation", conversationId = convId, content = "巷口书店老板很热情", category = "FACT")
            )
            f.repository.sendChatMessageWithConfig(
                cfg, convId, "继续聊天吧",
                onToken = {}, onComplete = { _, _, _ -> }, onError = { fail(it) }
            )
            val payload = ep.payloads.last { it.has("messages") }.toString()
            assertFalse("包含“老板”的普通事实不得被硬编码塞进 confirmed_constraints", payload.contains("<confirmed_constraints>"))
            assertTrue("该普通事实应正常归入 session_memory", payload.contains("巷口书店老板很热情"))
        } }
    }

    // ==================== 5. 长对话时间线与设定检索/排序/快速定位 UI 引擎测试 ====================

    @Test
    fun browseHelperHandlesHundredsOfSettingsAndTimelineNodesWithFastSearchAndStageJump() {
        val settings = (1..150).map { i ->
            MemoryItem(
                id = i.toLong(),
                scope = "conversation",
                conversationId = 1L,
                content = when (i) {
                    12 -> "【角色设定】称呼用户为阿航"
                    88 -> "行为约束：严禁使用过时称呼合成船长"
                    else -> "【世界规则】第${i}条常规补充条款"
                },
                isPinned = (i == 12),
                isEnabled = (i != 99),
                createdAt = i.toLong() * 1000L,
                updatedAt = i.toLong() * 1000L
            )
        }
        val categories = MemoryTimelineBrowseHelper.extractDistinctSettingCategories(settings)
        assertEquals("世界规则", categories.first().first)
        assertEquals(148, categories.first().second)

        val searchHit = MemoryTimelineBrowseHelper.filterAndSortSessionMemories(
            items = settings,
            query = "称呼 阿航"
        )
        assertEquals(listOf(12L), searchHit.map { it.id })

        val pinnedOnly = MemoryTimelineBrowseHelper.filterAndSortSessionMemories(
            items = settings,
            statusFilter = MemoryTimelineBrowseHelper.MemoryStatusFilter.PINNED
        )
        assertEquals(listOf(12L), pinnedOnly.map { it.id })

        val disabledOnly = MemoryTimelineBrowseHelper.filterAndSortSessionMemories(
            items = settings,
            statusFilter = MemoryTimelineBrowseHelper.MemoryStatusFilter.DISABLED
        )
        assertEquals(listOf(99L), disabledOnly.map { it.id })

        // 时间线 200 节点：倒序展示下仍保留真实时序编号 #1..#200，且支持 #序号 精确定位与阶段直达
        val nodes = (1..200).map { i ->
            TimelineNode(
                id = i.toLong(),
                conversationId = 1L,
                timeTag = "第${(i - 1) / 20 + 1}阶段",
                event = if (i == 42) "在码头确认航标钥匙并约定次日出发" else "第${i}幕剧情推进记录",
                category = if (i == 42) TimelineCategory.TURNING_POINT.key else TimelineCategory.PLOT_EVENT.key,
                orderIndex = i
            )
        }
        val reversed = MemoryTimelineBrowseHelper.filterAndSortTimelineNodes(
            chronologicalNodes = nodes,
            sortOrder = MemoryTimelineBrowseHelper.BrowseSortOrder.NEWEST_FIRST
        )
        assertEquals(200, reversed.first().chronologicalNumber)
        assertEquals(1, reversed.last().chronologicalNumber)

        val stages = MemoryTimelineBrowseHelper.extractTimelineJumpStages(reversed)
        assertEquals(10, stages.size)
        assertEquals("第10阶段", stages.first().timeTag)
        assertEquals(0, stages.first().firstDisplayIndex)
        assertEquals("第1阶段", stages.last().timeTag)
        assertEquals(180, stages.last().firstDisplayIndex)

        val byHashIndex = MemoryTimelineBrowseHelper.filterAndSortTimelineNodes(
            chronologicalNodes = nodes,
            query = "#42"
        )
        assertEquals(listOf(42), byHashIndex.map { it.chronologicalNumber })

        val ranges = MemoryTimelineBrowseHelper.findHighlightRanges("在码头确认航标钥匙并约定次日出发", "航标 钥匙")
        assertEquals(listOf(5..8), ranges)
    }

    @Test
    fun timelineEnabledOrdinaryChatSkipsChannelBSessionSettingAutoWrite() = runBlocking {
        LocalEndpoint { _, socket, _ ->
            chatReply(socket, """{"action":"ADD","category":"PROJECT","content":"不应由通道B自动写入"}""")
        }.use { ep -> RepoFixture().use { f ->
            // 默认 enableTimeline = null（开启状态）的普通角色扮演或带会话关键词对话：
            // 通道 B 不得静默写入会话设定，也不得发出模型请求。
            val (cfg, convId) = f.createConversation(
                ep.url,
                systemPrompt = "我们来玩角色扮演，你是我的同事林岚。",
                enableTimeline = null
            )
            val msg1 = f.repository.saveMessage(
                Message(conversationId = convId, role = "user", content = "【注意：A应该叫B哥哥】")
            )
            assertNull(f.repository.processSavedMessageMemory(msg1, cfg.id, cfg.modelName))

            val (_, plainConvId) = f.createConversation(ep.url, enableTimeline = true)
            val msg2 = f.repository.saveMessage(
                Message(conversationId = plainConvId, role = "user", content = "请记住当前会话设定：A应该叫B哥哥")
            )
            assertNull(f.repository.processSavedMessageMemory(msg2, cfg.id, cfg.modelName))

            // 刚新建且无角色扮演系统提示词、无时间线节点的普通对话：显式声明【注意：A应该叫B哥哥】同样跳过通道 B
            val msg3 = f.repository.saveMessage(
                Message(conversationId = plainConvId, role = "user", content = "【注意：A应该叫B哥哥】")
            )
            assertNull(f.repository.processSavedMessageMemory(msg3, cfg.id, cfg.modelName))

            assertEquals("开启时间线时不应对通道B发起模型请求", 0, ep.payloads.size)
            assertTrue(f.db.memoryDao().getAllActiveConversationMemories(convId).isEmpty())
            assertTrue(f.db.memoryDao().getAllActiveConversationMemories(plainConvId).isEmpty())
        } }
    }
}
