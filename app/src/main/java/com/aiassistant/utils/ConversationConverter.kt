package com.aiassistant.utils

import androidx.annotation.Keep
import androidx.room.withTransaction
import com.aiassistant.data.local.ApiConfigDao
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.data.local.CharacterProfileDao
import com.aiassistant.data.local.ConversationDao
import com.aiassistant.data.local.MemoryDao
import com.aiassistant.data.local.MessageDao
import com.aiassistant.data.local.RoleplayMemoryDao
import com.aiassistant.data.local.RoleplayScenarioDao
import com.aiassistant.data.local.RoleplaySessionDao
import com.aiassistant.data.local.TimelineNodeDao
import com.aiassistant.domain.model.CharacterProfile
import com.aiassistant.domain.model.Conversation
import com.aiassistant.domain.model.MemoryItem
import com.aiassistant.domain.model.Message
import com.aiassistant.domain.model.NarrativeMode
import com.aiassistant.domain.model.RoleplayScenario
import com.aiassistant.domain.model.RoleplaySession
import com.aiassistant.domain.model.TimelineNode
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Keep
data class ConversationExportBundle(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val conversation: Conversation,
    val messages: List<Message>,
    val isRoleplay: Boolean = false,
    val roleplaySession: RoleplaySession? = null,
    val character: CharacterProfile? = null,
    val scenario: RoleplayScenario? = null,
    val sessionMemories: List<MemoryItem> = emptyList(),
    val timelineNodes: List<TimelineNode> = emptyList()
)

class ConversationConverter(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val roleplaySessionDao: RoleplaySessionDao,
    private val characterProfileDao: CharacterProfileDao,
    private val roleplayScenarioDao: RoleplayScenarioDao,
    private val memoryDao: MemoryDao? = null,
    private val timelineNodeDao: TimelineNodeDao? = null,
    private val gson: Gson = Gson(),
    private val roleplayMemoryDao: RoleplayMemoryDao? = null,
    private val database: AppDatabase? = null,
    private val apiConfigDao: ApiConfigDao? = null
) {

    private suspend fun <T> runAtomic(block: suspend () -> T): T =
        if (database != null) database.withTransaction { block() } else block()

    /**
     * 将普通对话转换为角色扮演/故事创作会话
     */
    suspend fun convertToRoleplay(
        conversationId: Long,
        charName: String? = null,
        charIdentity: String? = null,
        charPersonality: String? = null,
        scenarioName: String? = null,
        scenarioWorld: String? = null
    ): Long = withContext(Dispatchers.IO) {
        runAtomic {
            val conv = conversationDao.getConversationById(conversationId)
                ?: throw IllegalArgumentException("会话不存在: $conversationId")

            // 若已是角色扮演，直接返回 session id
            val existingSession = roleplaySessionDao.getSessionByConversationId(conversationId)
            if (existingSession != null) return@runAtomic existingSession.id

            val now = System.currentTimeMillis()

            // 1. 创建关联的角色卡
            val resolvedCharName = charName?.takeIf { it.isNotBlank() } ?: "对话主角 (${conv.title.take(8)})"
            val character = CharacterProfile(
                name = resolvedCharName,
                identity = charIdentity.orEmpty().ifBlank { "故事核心主角" },
                personality = charPersonality.orEmpty().ifBlank { "沉着、智慧、性格鲜明" },
                background = conv.systemPrompt?.take(300).orEmpty().ifBlank { "基于历史对话提炼的角色背景" },
                speakingStyle = "符合角色身份的自然对白",
                createdAt = now,
                updatedAt = now
            )
            val charId = characterProfileDao.insertCharacter(character)

            // 2. 创建关联的世界观/场景卡
            val resolvedScenarioName = scenarioName?.takeIf { it.isNotBlank() } ?: "${conv.title.take(10)} · 世界观"
            val scenario = RoleplayScenario(
                name = resolvedScenarioName,
                worldview = scenarioWorld.orEmpty().ifBlank { "现实与幻想交织的叙事空间" },
                environment = "开阔场景",
                conflict = "双方互动与情节发展",
                atmosphere = "沉浸而引人入胜",
                createdAt = now,
                updatedAt = now
            )
            val scenarioId = roleplayScenarioDao.insertScenario(scenario)

            // 3. 创建 RoleplaySession
            val roleplaySession = RoleplaySession(
                conversationId = conversationId,
                characterId = charId,
                scenarioId = scenarioId,
                characterIds = charId.toString(),
                narrativeMode = NarrativeMode.CHARACTER.value,
                currentPlotSummary = "",
                createdAt = now,
                updatedAt = now
            )
            val sessionId = roleplaySessionDao.insertSession(roleplaySession)

            // 4. 更新对话 tags，加入 "roleplay"
            val existingTags = conv.tags.orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toMutableSet()
            existingTags.add("roleplay")
            conversationDao.updateConversation(conv.copy(tags = existingTags.joinToString(","), updatedAt = now))

            sessionId
        }
    }

    /**
     * 将角色扮演会话转换回普通对话（事务内无损合并）：
     * - 合并全部参与角色（主/副角色与故事专属覆盖）的全部非空字段；
     * - 合并完整场景卡全部非空字段、前序剧情摘要与原补充提示词；
     * - 将 `roleplay_memories` 无损迁移至普通会话 `memory_items` 并同步 FTS 索引；
     * - 最后再移除 `roleplay_session`。
     */
    suspend fun convertToNormal(conversationId: Long): Boolean = withContext(Dispatchers.IO) {
        runAtomic {
            val conv = conversationDao.getConversationById(conversationId) ?: return@runAtomic false
            val session = roleplaySessionDao.getSessionByConversationId(conversationId) ?: return@runAtomic false

            val effectiveIds = buildList {
                session.characterId?.let { add(it) }
                addAll(session.getEffectiveCharacterIds())
            }.distinct()
            val globalChars = effectiveIds.filter { it > 0L }.mapNotNull { characterProfileDao.getCharacterById(it) }
            val allCharacters = session.getParticipatingCharacters(globalChars).ifEmpty { globalChars }

            val globalScenario = session.scenarioId?.let { roleplayScenarioDao.getScenarioById(it) }
            val scenario = session.getCustomizedScenario(globalScenario)

            // 完整转译合并全部角色与世界观设定为常规系统提示词
            val mergedPrompt = buildString {
                if (allCharacters.isNotEmpty()) {
                    append("【角色设定】\n")
                    allCharacters.forEachIndexed { idx, ch ->
                        if (allCharacters.size > 1) {
                            append("### 角色 ${idx + 1}：").append(ch.name).append("\n")
                        } else {
                            append("角色名称：").append(ch.name).append("\n")
                        }
                        if (ch.identity.isNotBlank()) append("身份职业：").append(ch.identity).append("\n")
                        if (ch.personality.isNotBlank()) append("性格特点：").append(ch.personality).append("\n")
                        if (ch.background.isNotBlank()) append("背景故事：").append(ch.background).append("\n")
                        if (ch.speakingStyle.isNotBlank()) append("对白风格：").append(ch.speakingStyle).append("\n")
                        if (ch.goals.isNotBlank()) append("目标动机：").append(ch.goals).append("\n")
                        if (ch.relationships.isNotBlank()) append("人物关系：").append(ch.relationships).append("\n")
                        if (ch.knowledge.isNotBlank()) append("已知信息：").append(ch.knowledge).append("\n")
                        if (ch.constraints.isNotBlank()) append("核心禁忌：").append(ch.constraints).append("\n")
                        if (ch.behaviorRules.isNotBlank()) append("行为规则：").append(ch.behaviorRules).append("\n")
                        if (ch.greeting.isNotBlank()) append("初始问候：").append(ch.greeting).append("\n")
                        if (ch.exampleDialogue.isNotBlank()) append("示例对白：").append(ch.exampleDialogue).append("\n")
                        append("\n")
                    }
                }
                if (scenario != null) {
                    append("【世界观与场景】\n")
                    append("场景名称：").append(scenario.name).append("\n")
                    if (scenario.worldview.isNotBlank()) append("世界观：").append(scenario.worldview).append("\n")
                    if (scenario.time.isNotBlank()) append("时代时间：").append(scenario.time).append("\n")
                    if (scenario.location.isNotBlank()) append("地点：").append(scenario.location).append("\n")
                    if (scenario.environment.isNotBlank()) append("环境描写：").append(scenario.environment).append("\n")
                    if (scenario.premise.isNotBlank()) append("剧情前提：").append(scenario.premise).append("\n")
                    if (scenario.rules.isNotBlank()) append("世界规则：").append(scenario.rules).append("\n")
                    if (scenario.relationshipState.isNotBlank()) append("关系状态：").append(scenario.relationshipState).append("\n")
                    if (scenario.conflict.isNotBlank()) append("当前冲突：").append(scenario.conflict).append("\n")
                    if (scenario.plotGoal.isNotBlank()) append("剧情目标：").append(scenario.plotGoal).append("\n")
                    if (scenario.atmosphere.isNotBlank()) append("叙事氛围：").append(scenario.atmosphere).append("\n")
                    if (scenario.narrativePerspective.isNotBlank()) append("叙事视角：").append(scenario.narrativePerspective).append("\n")
                    if (scenario.outputFormat.isNotBlank()) append("输出格式：").append(scenario.outputFormat).append("\n")
                    if (scenario.contentRestrictions.isNotBlank()) append("内容限制：").append(scenario.contentRestrictions).append("\n")
                    if (scenario.openingPrompt.isNotBlank()) append("开场提示：").append(scenario.openingPrompt).append("\n")
                    append("\n")
                }
                if (session.currentPlotSummary.isNotBlank()) {
                    append("【前序剧情摘要】\n").append(session.currentPlotSummary).append("\n\n")
                }
                conv.systemPrompt?.takeIf { it.isNotBlank() }?.let {
                    append("【原补充提示词】\n").append(it)
                }
            }.trim()

            val now = System.currentTimeMillis()
            // 迁移 roleplay_memories 至普通会话 memory_items（去重）
            if (roleplayMemoryDao != null && memoryDao != null) {
                val rpMemories = roleplayMemoryDao.getMemoriesListBySession(session.id)
                if (rpMemories.isNotEmpty()) {
                    val existingKeys = memoryDao.getConversationMemories(conversationId)
                        .map { it.content.trim().lowercase() }
                        .toMutableSet()
                    rpMemories.forEach { rpMem ->
                        val text = rpMem.content.trim()
                        if (text.isNotBlank() && existingKeys.add(text.lowercase())) {
                            val inserted = MemoryItem(
                                conversationId = conversationId,
                                content = text,
                                keywords = rpMem.memoryType,
                                scope = "conversation",
                                category = if (rpMem.memoryType == "fact") "FACT" else "EVENT",
                                importance = if (rpMem.isPinned) 5 else 3,
                                isPinned = rpMem.isPinned,
                                sourceMessageId = rpMem.sourceMessageId,
                                createdAt = if (rpMem.createdAt > 0L) rpMem.createdAt else now,
                                updatedAt = now
                            )
                            val newId = memoryDao.insertMemory(inserted)
                            database?.openHelper?.writableDatabase?.let { sqlDb ->
                                runCatching { MemoryFtsIndexHelper.upsertMemory(sqlDb, inserted.copy(id = newId)) }
                            }
                        }
                    }
                }
            }

            // 移除 "roleplay" 标签
            val existingTags = conv.tags.orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "roleplay" }
                .joinToString(",")

            conversationDao.updateConversation(
                conv.copy(
                    systemPrompt = mergedPrompt.ifBlank { null },
                    tags = existingTags.ifBlank { null },
                    updatedAt = now
                )
            )

            // 移除 RoleplaySession 绑定（在事务内最后执行，确保前序数据全部落盘）
            roleplaySessionDao.deleteSession(session)
            true
        }
    }

    /**
     * 导出完整会话（支持常规与角色创作）
     */
    suspend fun exportBundle(conversationId: Long): String = withContext(Dispatchers.IO) {
        val conv = conversationDao.getConversationById(conversationId)
            ?: throw IllegalArgumentException("会话不存在")
        val messages = messageDao.getMessagesList(conversationId)
        val session = roleplaySessionDao.getSessionByConversationId(conversationId)
        val char = session?.characterId?.let { characterProfileDao.getCharacterById(it) }
        val sc = session?.scenarioId?.let { roleplayScenarioDao.getScenarioById(it) }
        val sessionMems = memoryDao?.getConversationMemories(conversationId).orEmpty()
        val nodes = timelineNodeDao?.getTimelineNodes(conversationId).orEmpty()

        val bundle = ConversationExportBundle(
            conversation = conv,
            messages = messages,
            isRoleplay = session != null,
            roleplaySession = session,
            character = char,
            scenario = sc,
            sessionMemories = sessionMems,
            timelineNodes = nodes
        )
        gson.toJson(bundle)
    }

    /**
     * 导出为 Markdown 文档格式
     */
    suspend fun exportAsMarkdown(conversationId: Long): String = withContext(Dispatchers.IO) {
        val conv = conversationDao.getConversationById(conversationId)
            ?: throw IllegalArgumentException("会话不存在: $conversationId")
        val messages = messageDao.getMessagesList(conversationId)
        val session = roleplaySessionDao.getSessionByConversationId(conversationId)
        val character = session?.characterId?.let { characterProfileDao.getCharacterById(it) }
        val scenario = session?.scenarioId?.let { roleplayScenarioDao.getScenarioById(it) }

        buildString {
            append("# ${conv.title}\n\n")
            append("- **导出时间**: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}\n")
            if (conv.modelName != null) {
                append("- **使用模型**: ${conv.modelName}\n")
            }
            if (character != null) {
                append("- **扮演角色**: ${character.name} (${character.identity})\n")
            }
            if (scenario != null) {
                append("- **设定场景**: ${scenario.name}\n")
            }
            if (!conv.systemPrompt.isNullOrBlank()) {
                append("\n> **系统提示词**:\n> ${conv.systemPrompt.replace("\n", "\n> ")}\n")
            }
            append("\n---\n\n")

            for (msg in messages) {
                val roleTitle = when (msg.role) {
                    "user" -> "👤 **用户**"
                    "assistant" -> if (character != null) "🎭 **${character.name}**" else "🤖 **${conv.modelName ?: "AI 助手"}**"
                    "system" -> "⚙️ **系统设定**"
                    else -> "📝 **${msg.role}**"
                }
                append("$roleTitle\n\n")
                if (!msg.thinkingContent.isNullOrBlank()) {
                    append("<details>\n<summary>💭 思考过程</summary>\n\n")
                    append(msg.thinkingContent)
                    append("\n</details>\n\n")
                }
                append(msg.content)
                append("\n\n---\n\n")
            }
        }
    }

    /**
     * 导出为纯文本 TXT 格式
     */
    suspend fun exportAsPlainText(conversationId: Long): String = withContext(Dispatchers.IO) {
        val conv = conversationDao.getConversationById(conversationId)
            ?: throw IllegalArgumentException("会话不存在: $conversationId")
        val messages = messageDao.getMessagesList(conversationId)
        val session = roleplaySessionDao.getSessionByConversationId(conversationId)
        val character = session?.characterId?.let { characterProfileDao.getCharacterById(it) }

        buildString {
            append("【会话标题】: ${conv.title}\n")
            append("【导出时间】: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())}\n")
            if (character != null) {
                append("【角色】: ${character.name}\n")
            }
            append("=".repeat(40)).append("\n\n")

            for (msg in messages) {
                val sender = when (msg.role) {
                    "user" -> "用户"
                    "assistant" -> character?.name ?: "AI"
                    else -> msg.role
                }
                append("[$sender]:\n")
                append(msg.content)
                append("\n\n")
            }
        }
    }

    /**
     * 单张角色卡导出与导入
     */
    fun exportCharacter(character: CharacterProfile): String = gson.toJson(character)
    fun importCharacter(json: String): CharacterProfile? = runCatching { gson.fromJson(json, CharacterProfile::class.java) }.getOrNull()

    /**
     * 单张场景卡导出与导入
     */
    fun exportScenario(scenario: RoleplayScenario): String = gson.toJson(scenario)
    fun importScenario(json: String): RoleplayScenario? = runCatching { gson.fromJson(json, RoleplayScenario::class.java) }.getOrNull()

    /**
     * 单个提示词模板导出与导入
     */
    fun exportTemplate(template: com.aiassistant.domain.model.PromptTemplate): String = gson.toJson(template)
    fun importTemplate(json: String): com.aiassistant.domain.model.PromptTemplate? = runCatching { gson.fromJson(json, com.aiassistant.domain.model.PromptTemplate::class.java) }.getOrNull()

    /**
     * 导入会话 Bundle（原子事务 + 外键重映射 + 附件路径净化）
     */
    suspend fun importBundle(json: String): Long = withContext(Dispatchers.IO) {
        val bundle = gson.fromJson(json, ConversationExportBundle::class.java)
            ?: throw IllegalArgumentException("无效的会话导出数据")
        // Older bundles may omit IDs (Gson reads them as zero). Only positive source
        // identities can participate in relations; every list entry still gets a new row.
        val identifiedMessages = bundle.messages.filter { it.id > 0 }
        val sourceMessages = identifiedMessages.associateBy { it.id }
        require(sourceMessages.size == identifiedMessages.size) { "会话导出数据存在重复消息 ID" }
        bundle.messages.forEach { message ->
            message.injectionTargetMessageId?.let { targetId ->
                val target = sourceMessages[targetId]
                require(targetId > 0 && message.role == "user" && target != null && target.role == "assistant" &&
                    target.conversationId == message.conversationId) { "会话导出数据的输入注入关联无效" }
            }
        }
        runAtomic {
            val now = System.currentTimeMillis()
            val resolvedApiConfigId = if (apiConfigDao != null) {
                val existing = apiConfigDao.getConfigById(bundle.conversation.apiConfigId)
                existing?.id ?: apiConfigDao.getDefaultConfig()?.id ?: bundle.conversation.apiConfigId
            } else {
                bundle.conversation.apiConfigId
            }
            val importedConv = bundle.conversation.copy(
                id = 0,
                title = "${bundle.conversation.title} (导入)",
                apiConfigId = resolvedApiConfigId,
                folderId = null,
                summaryUpdatedMessageId = null,
                createdAt = now,
                updatedAt = now
            )
            val newConvId = conversationDao.insertConversation(importedConv)

            val newCharId = bundle.character?.let { char ->
                characterProfileDao.insertCharacter(char.copy(id = 0, createdAt = now, updatedAt = now))
            }

            val newScenarioId = bundle.scenario?.let { scen ->
                roleplayScenarioDao.insertScenario(scen.copy(id = 0, createdAt = now, updatedAt = now))
            }

            if (bundle.isRoleplay && bundle.roleplaySession != null) {
                val newSession = bundle.roleplaySession.copy(
                    id = 0,
                    conversationId = newConvId,
                    characterId = newCharId,
                    scenarioId = newScenarioId,
                    characterIds = newCharId?.toString(),
                    activeChapterId = null,
                    createdAt = now,
                    updatedAt = now
                )
                roleplaySessionDao.insertSession(newSession)
            }

            val sanitizedMessages = bundle.messages.map { msg ->
                msg.copy(attachments = AttachmentStorage.sanitizeImportedAttachmentsJson(msg.attachments))
            }
            val insertedIds = sanitizedMessages.map { msg ->
                messageDao.insertMessage(
                    msg.copy(
                        id = 0,
                        conversationId = newConvId,
                        injectionTargetMessageId = null
                    )
                )
            }
            val messageIds = sanitizedMessages.mapIndexedNotNull { index, message ->
                message.id.takeIf { it > 0 }?.let { it to insertedIds[index] }
            }.toMap()
            // Allocate all local IDs before translating message-to-message relations.
            sanitizedMessages.forEachIndexed { index, msg ->
                val group = msg.variantGroupId?.let { original ->
                    val match = Regex("^turn_(\\d+)(.*)$").matchEntire(original)
                    val userId = match?.groupValues?.get(1)?.toLongOrNull()?.let(messageIds::get)
                    if (userId != null) "turn_${userId}${match?.groupValues?.get(2).orEmpty()}" else original
                }
                if (msg.injectionTargetMessageId != null || group != msg.variantGroupId) {
                    messageDao.updateMessage(msg.copy(
                        id = insertedIds[index],
                        conversationId = newConvId,
                        injectionTargetMessageId = msg.injectionTargetMessageId?.let(messageIds::get),
                        variantGroupId = group
                    ))
                }
            }
            bundle.conversation.summaryUpdatedMessageId?.takeIf { it > 0 }?.let { sourceId ->
                messageIds[sourceId]?.let { localId ->
                    conversationDao.updateConversation(importedConv.copy(id = newConvId, summaryUpdatedMessageId = localId))
                }
            }

            memoryDao?.let { mDao ->
                bundle.sessionMemories.forEach { mem ->
                    val insertedMem = mem.copy(
                        id = 0,
                        conversationId = newConvId,
                        scope = "conversation",
                        sourceMessageId = mem.sourceMessageId?.let(messageIds::get),
                        supersededById = null,
                        createdAt = if (mem.createdAt > 0) mem.createdAt else now,
                        updatedAt = now
                    )
                    val newMemId = mDao.insertMemory(insertedMem)
                    database?.openHelper?.writableDatabase?.let { sqlDb ->
                        runCatching { MemoryFtsIndexHelper.upsertMemory(sqlDb, insertedMem.copy(id = newMemId)) }
                    }
                }
            }

            timelineNodeDao?.let { tDao ->
                if (bundle.timelineNodes.isNotEmpty()) {
                    val nodesToInsert = bundle.timelineNodes.map { node ->
                        node.copy(
                            id = 0,
                            conversationId = newConvId,
                            createdAt = if (node.createdAt > 0) node.createdAt else now,
                            updatedAt = now
                        )
                    }
                    tDao.insertTimelineNodes(nodesToInsert)
                }
            }

            newConvId
        }
    }
}
