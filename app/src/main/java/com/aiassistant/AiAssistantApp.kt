package com.aiassistant

import android.app.Application
import android.util.Log
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.data.repository.AiRepository
import com.aiassistant.utils.BackupManager
import com.aiassistant.utils.CryptoManager
import com.aiassistant.utils.PersonalizationManager
import com.aiassistant.utils.TavilySearchManager
import com.aiassistant.utils.ThemePreferenceManager
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AiAssistantApp : Application() {
    private val appExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("AiAssistantApp", "Uncaught coroutine exception in applicationScope", throwable)
    }
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + appExceptionHandler)
    private val startupBackup = com.aiassistant.utils.StartupBackupScheduler(applicationScope) {
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            try {
                BackupManager.autoBackup(this@AiAssistantApp)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("AiAssistantApp", "Auto backup failed", e)
            }
        }
    }

    fun onHomeDataLoaded() {
        if (isDatabaseInitialized) startupBackup.onHomeLoaded()
    }

    fun cancelActiveRequestIfInitialized(conversationId: Long) {
        if (::repository.isInitialized) {
            runCatching { repository.cancelActiveRequest(conversationId) }
        }
    }

    lateinit var repository: AiRepository
        private set

    lateinit var roleplayRepository: com.aiassistant.data.repository.RoleplayRepository
        private set

    lateinit var database: AppDatabase
        private set

    lateinit var cryptoManager: CryptoManager
        private set

    lateinit var personalizationManager: PersonalizationManager
        private set

    lateinit var tavilySearchManager: TavilySearchManager
        private set

    lateinit var echoToolHub: com.aiassistant.tools.EchoToolHub
        private set

    lateinit var themePreferenceManager: ThemePreferenceManager
        private set

    var isDatabaseInitialized = false
        private set

    private fun initRepositories(db: AppDatabase) {
        database = db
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
            cryptoManager = cryptoManager,
            personalizationManager = personalizationManager,
            tavilySearchManager = tavilySearchManager,
            echoToolHub = echoToolHub,
            worldBookDao = db.worldBookDao(),
            timelineNodeDao = db.timelineNodeDao(),
            summaryChunkDao = db.summaryChunkDao(),
            vectorEmbeddingDao = db.vectorEmbeddingDao(),
            storyChapterDao = db.storyChapterDao(),
            foreshadowingDao = db.foreshadowingDao(),
            regexRuleDao = db.regexRuleDao()
        )
        roleplayRepository = com.aiassistant.data.repository.RoleplayRepository(
            characterProfileDao = db.characterProfileDao(),
            roleplayScenarioDao = db.roleplayScenarioDao(),
            roleplaySessionDao = db.roleplaySessionDao(),
            roleplayMemoryDao = db.roleplayMemoryDao(),
            characterTagDao = db.characterTagDao(),
            conversationDao = db.conversationDao(),
            messageDao = db.messageDao(),
            worldBookDao = db.worldBookDao(),
            memoryDao = db.memoryDao(),
            storyChapterDao = db.storyChapterDao(),
            foreshadowingDao = db.foreshadowingDao(),
            timelineNodeDao = db.timelineNodeDao()
        )
        isDatabaseInitialized = true
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        val httpAccessSettings = com.aiassistant.utils.HttpAccessSettings(this)
        com.aiassistant.data.remote.HttpAccessPolicy.initialize { httpAccessSettings.getRules() }
        com.aiassistant.utils.ReasoningCapabilityPreferences.initialize(this)

        cryptoManager = CryptoManager(this)
        personalizationManager = PersonalizationManager(this)
        com.aiassistant.data.remote.ClientIdentityPolicy.initialize(
            modeProvider = { personalizationManager.getClientIdentityMode() },
            saltProvider = { personalizationManager.getOrCreateClientIdentitySalt() }
        )
        tavilySearchManager = TavilySearchManager(this, cryptoManager)
        echoToolHub = com.aiassistant.tools.EchoToolHub(this, cryptoManager, tavilySearchManager)
        themePreferenceManager = ThemePreferenceManager(this)

        // 自动备份等待首页首次查询完成；数据库构造阶段不启动全库扫描。

        // 初始化数据库
        try {
            initRepositories(AppDatabase.getDatabase(this))
        } catch (e: Exception) {
            Log.e("AiAssistantApp", "Database initialization failed", e)
            tryRestoreBackup()
        }

        if (isDatabaseInitialized) {
            applicationScope.launch(Dispatchers.IO) {
                runCatching { repository.cleanupOrphanPrivateConversations() }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            com.aiassistant.ui.theme.clearEchoPaperTextureCache()
        }
    }

    private fun tryRestoreBackup() {
        try {
            val backups = BackupManager.getBackupList(this)
            if (backups.isNotEmpty()) {
                val latestBackup = backups.first()
                if (BackupManager.restoreBackup(this, latestBackup.filePath) is BackupManager.RestoreResult.Success) {
                    initRepositories(AppDatabase.getDatabase(this))
                }
            }
        } catch (e: Exception) {
            Log.e("AiAssistantApp", "Backup restore failed", e)
        }

        // 最终兜底：如果依然未初始化成功，确保 repository 被安全创建，杜绝闪退
        if (!isDatabaseInitialized) {
            try {
                initRepositories(AppDatabase.getDatabase(this))
            } catch (fatalEx: Exception) {
                Log.e("AiAssistantApp", "Fatal fallback init failed", fatalEx)
            }
        }
    }

    companion object {
        lateinit var instance: AiAssistantApp
            private set
    }
}
