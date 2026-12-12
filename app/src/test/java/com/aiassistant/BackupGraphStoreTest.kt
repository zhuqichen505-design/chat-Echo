package com.aiassistant

import android.app.Application
import androidx.room.Room
import com.aiassistant.data.local.AppDatabase
import com.aiassistant.data.local.migrations.AppDatabaseMigrations
import com.aiassistant.domain.model.*
import com.aiassistant.utils.BackupGraphStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class BackupGraphStoreTest {
    @Test fun streamingZipFlushesSnapshotAndLeavesStreamOpenForFollowingEntries() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "ZIP round trip")
            val text = "小说正文😀\n".repeat(4096)
            source.messageDao().insertMessage(Message(conversationId = id, role = "assistant", content = text))
            val bytes = java.io.ByteArrayOutputStream()
            java.util.zip.ZipOutputStream(bytes).use { zip ->
                zip.putNextEntry(java.util.zip.ZipEntry("snapshot.json"))
                BackupGraphStore.writeFullSnapshot(source, zip.writer(Charsets.UTF_8).buffered(), { it })
                zip.closeEntry()
                zip.putNextEntry(java.util.zip.ZipEntry("backup_info.json"))
                zip.write("{\"version\":2}".toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            java.util.zip.ZipInputStream(bytes.toByteArray().inputStream()).use { zip ->
                assertEquals("snapshot.json", zip.nextEntry.name)
                val snapshot = com.google.gson.JsonParser.parseString(zip.readBytes().toString(Charsets.UTF_8)).asJsonObject
                BackupGraphStore.restore(target, snapshot, { it }, {})
                assertEquals(text, target.messageDao().getMessagesList(id).single().content)
                assertEquals("backup_info.json", zip.nextEntry.name)
                assertEquals("{\"version\":2}", zip.readBytes().toString(Charsets.UTF_8))
                assertNull(zip.nextEntry)
            }
        } }
    }

    @Test fun streamingSnapshotPreservesFormatIdentitiesAndRestores() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "streamed")
            source.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "引号\"换行\n与emoji😀"))
            val output = java.io.StringWriter()
            BackupGraphStore.writeFullSnapshot(source, output) { "decoded:$it" }
            val streamed = com.google.gson.JsonParser.parseString(output.toString()).asJsonObject
            val previous = BackupGraphStore.export(source, decryptKey = { "decoded:$it" })
            streamed.remove("exportedAt")
            previous.remove("exportedAt")
            assertEquals(previous, streamed)
            repeat(2) { BackupGraphStore.restore(target, streamed, { it }, {}) }
            assertEquals("引号\"换行\n与emoji😀", target.messageDao().getMessagesList(id).single().content)
            assertEquals("decoded:test", target.apiConfigDao().getConfigById(1)!!.apiKey)
        } }
    }

    @Test fun largeSnapshotUsesBoundedWritesInsteadOfOneWholeDatabaseString() = runBlocking {
        database().use { db ->
            val id = seed(db, "large history")
            val body = "x".repeat(128 * 1024)
            repeat(256) { db.messageDao().insertMessage(Message(conversationId = id, role = "user", content = body)) }
            var written = 0L
            val sink = object : java.io.Writer() {
                override fun write(buffer: CharArray, offset: Int, length: Int) {
                    assertTrue("whole snapshot was materialized", length <= 256 * 1024)
                    written += length
                }
                override fun flush() = Unit
                override fun close() = Unit
            }
            BackupGraphStore.writeFullSnapshot(db, sink, { it })
            assertTrue(written > 32L * 1024 * 1024)
            db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM backup_identities WHERE entityTable='messages'").use {
                it.moveToFirst(); assertEquals(256, it.getInt(0))
            }
        }
    }

    @Test fun failedStreamingFlushRollsBackNewIdentitiesAndKeepsMessages() = runBlocking {
        database().use { db ->
            val id = seed(db, "retained")
            db.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "retained"))
            val sink = object : java.io.StringWriter() {
                override fun flush() { throw java.io.IOException("disk full") }
            }
            try { BackupGraphStore.writeFullSnapshot(db, sink, { it }); fail("write must fail") }
            catch (_: java.io.IOException) { }
            db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM backup_identities").use {
                it.moveToFirst(); assertEquals(0, it.getInt(0))
            }
            assertEquals("retained", db.messageDao().getMessagesList(id).single().content)
        }
    }

    private inline fun <T> AppDatabase.use(block: (AppDatabase) -> T): T = try { block(this) } finally { close() }
    private fun database() = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), AppDatabase::class.java)
        .allowMainThreadQueries().build()

    private suspend fun seed(db: AppDatabase, title: String): Long {
        val api = db.apiConfigDao().insertConfig(ApiConfig(name = "Test", provider = "openai", baseUrl = "https://example.invalid", apiKey = "test", modelName = "gpt-5.2"))
        return db.conversationDao().insertConversation(Conversation(title = title, apiConfigId = api, modelName = "gpt-5.2"))
    }

    @Test fun roundTripReplacesEditsAndDeletesKeepsIdentityAndUnrelatedConversation() = runBlocking {
        database().use { a -> database().use { b ->
            val aId = seed(a, "小说交流")
            val first = a.messageDao().insertMessage(Message(conversationId = aId, role = "user", content = "original", createdAt = 100))
            val removed = a.messageDao().insertMessage(Message(conversationId = aId, role = "assistant", content = "remove", createdAt = 200))
            val unrelated = seed(b, "小说交流")
            val initial = BackupGraphStore.export(a, aId, { it })
            BackupGraphStore.restore(b, initial, { it }, {})
            val bId = b.openHelper.readableDatabase.query("SELECT id FROM conversations WHERE id != $unrelated").use { assertTrue(it.moveToFirst()); it.getLong(0) }
            assertNotEquals(aId, bId)
            val imported = b.messageDao().getMessagesList(bId)
            b.messageDao().updateMessage(imported.first().copy(content = "edited"))
            b.openHelper.writableDatabase.execSQL("DELETE FROM messages WHERE id=?", arrayOf(imported.last().id))
            b.messageDao().insertMessage(Message(conversationId = bId, role = "assistant", content = "continued on B", createdAt = 300))
            val returned = BackupGraphStore.export(b, bId, { it })
            repeat(2) { BackupGraphStore.restore(a, returned, { it }, {}) }
            val messages = a.messageDao().getMessagesList(aId)
            assertEquals(listOf("edited", "continued on B"), messages.map { it.content })
            assertEquals(first, messages.first().id)
            assertFalse(messages.any { it.id == removed })
            assertEquals(2, a.conversationDao().getConversationById(aId)!!.messageCount)
            a.messageDao().insertMessage(Message(conversationId = aId, role = "user", content = "continued on A", createdAt = 400))
            BackupGraphStore.restore(b, BackupGraphStore.export(a, aId, { it }), { it }, {})
            assertEquals(3, b.messageDao().getMessagesList(bId).size)
            assertTrue(b.messageDao().getMessagesList(unrelated).isEmpty())
            assertNotNull(b.conversationDao().getConversationById(unrelated))
        } }
    }

    @Test fun invalidForeignReferenceRollsBackEntireImport() = runBlocking {
        database().use { a -> database().use { b ->
            val id = seed(a, "source")
            val target = seed(b, "target")
            val snapshot = BackupGraphStore.export(a, id, { it })
            snapshot.getAsJsonObject("tables").getAsJsonArray("conversations")[0].asJsonObject.addProperty("folderId", 999)
            try { BackupGraphStore.restore(b, snapshot, { it }, {}); fail("invalid reference accepted") } catch (_: IllegalStateException) { }
            b.openHelper.readableDatabase.query("SELECT COUNT(*) FROM conversations").use { it.moveToFirst(); assertEquals(1, it.getInt(0)) }
            assertEquals("target", b.conversationDao().getConversationById(target)!!.title)
        } }
    }

    @Test fun migrationCreatesPortableIdentityWithoutChangingMessages() = runBlocking {
        database().use { db ->
            val id = seed(db, "existing")
            db.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "preserved"))
            val sql = db.openHelper.writableDatabase
            sql.execSQL("DROP TABLE backup_identities")
            AppDatabaseMigrations.MIGRATION_32_33.migrate(sql)
            sql.execSQL("INSERT INTO backup_identities VALUES('conversations', ?, 'portable')", arrayOf(id))
            assertEquals("preserved", db.messageDao().getMessagesList(id).single().content)
            sql.query("PRAGMA table_info(backup_identities)").use { assertEquals(3, it.count) }
            try { sql.execSQL("INSERT INTO backup_identities VALUES('messages', 99, 'portable')"); fail("uuid must be unique") }
            catch (_: android.database.sqlite.SQLiteConstraintException) { }
        }
    }

    @Test fun storyLocalIdentitiesSurviveBackupWithoutGlobalCharacterRows() = runBlocking {
        database().use { source -> database().use { destination ->
            val conversation = seed(source, "Synthetic story")
            source.roleplaySessionDao().insertSession(RoleplaySession(conversationId = conversation,
                characterIds = "[-1,-2]", customCharacterData = com.google.gson.Gson().toJson(listOf(
                    CharacterProfile(id = -1, name = "Synthetic A"), CharacterProfile(id = -2, name = "Synthetic B"))),
                customScenarioData = com.google.gson.Gson().toJson(RoleplayScenario(id = -1, name = "Synthetic local world"))))
            val snapshot = BackupGraphStore.export(source, null, { it })
            BackupGraphStore.restore(destination, snapshot, { it }, {})
            val restoredConversation = destination.conversationDao().getAllConversations().first().single()
            val restored = destination.roleplaySessionDao().getSessionByConversationId(restoredConversation.id)!!
            assertEquals(listOf(-1L, -2L), restored.getEffectiveCharacterIds())
            assertEquals(listOf("Synthetic A", "Synthetic B"), restored.getCustomizedCharacters(emptyList()).map { it.name })
            assertEquals(-1L, restored.getCustomizedScenario(null)?.id)
            assertNull(restored.characterId)
            assertNull(restored.scenarioId)
            destination.openHelper.readableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        } }
    }

    @Test fun fullSnapshotRemapsWorldBooksTagsSummaryAndBranches() = runBlocking {
        database().use { a -> database().use { b ->
            val parent = seed(a, "parent")
            val child = a.conversationDao().insertConversation(Conversation(title = "child", apiConfigId = 1, modelName = "gpt-5.2"))
            val message = a.messageDao().insertMessage(Message(conversationId = parent, role = "user", content = "branch point"))
            val sql = a.openHelper.writableDatabase
            // Use Room's real schema defaults by inserting model data via generated DAOs.
            val book = a.worldBookDao().insertBook(WorldBook(name = "source book"))
            a.worldBookDao().insertEntry(WorldBookEntry(bookId = book, name = "entry", keys = "lore", content = "lore"))
            val character = a.characterProfileDao().insertCharacter(CharacterProfile(name = "hero"))
            val session = a.roleplaySessionDao().insertSession(RoleplaySession(conversationId = parent, characterId = character, characterIds = "[$character]", activeWorldBookIds = "$book"))
            a.roleplayMemoryDao().insertMemory(RoleplayMemory(sessionId = session, content = "memory", sourceMessageId = message))
            sql.execSQL("UPDATE conversations SET activeWorldBookIds=?, summaryUpdatedMessageId=? WHERE id=?", arrayOf("$book", message, parent))
            sql.execSQL("INSERT INTO character_tags(id,name,createdAt) VALUES(1,'shared tag',0)")
            sql.execSQL("INSERT INTO character_tag_cross_ref VALUES(?,1)", arrayOf(character))
            sql.execSQL("INSERT INTO conversation_branches(parentConversationId,childConversationId,branchMessageId,createdAt) VALUES(?,?,?,0)", arrayOf(parent, child, message))
            seed(b, "unrelated")
            b.worldBookDao().insertBook(WorldBook(name = "unrelated book"))
            b.characterProfileDao().insertCharacter(CharacterProfile(name = "unrelated hero"))
            b.messageDao().insertMessage(Message(conversationId = 1, role = "user", content = "unrelated message"))
            b.openHelper.writableDatabase.execSQL("INSERT INTO character_tags(id,name,createdAt) VALUES(1,'shared tag',0)")
            val snapshot = BackupGraphStore.export(a, null, { it })
            repeat(2) { BackupGraphStore.restore(b, snapshot, { it }, {}) }
            val target = b.openHelper.readableDatabase
            target.query("SELECT e.content,b.name FROM world_book_entries e JOIN world_books b ON b.id=e.bookId").use {
                assertTrue(it.moveToFirst()); assertEquals("lore", it.getString(0)); assertEquals("source book", it.getString(1)); assertFalse(it.moveToNext())
            }
            target.query("SELECT m.content,c.title FROM conversations c JOIN messages m ON m.id=c.summaryUpdatedMessageId WHERE c.title='parent'").use {
                assertTrue(it.moveToFirst()); assertEquals("branch point", it.getString(0))
            }
            target.query("SELECT c.name,t.name FROM character_tag_cross_ref r JOIN character_profiles c ON c.id=r.characterId JOIN character_tags t ON t.id=r.tagId").use {
                assertTrue(it.moveToFirst()); assertEquals("hero", it.getString(0)); assertEquals("shared tag", it.getString(1)); assertFalse(it.moveToNext())
            }
            target.query("SELECT m.content,c.title FROM conversation_branches b JOIN messages m ON b.branchMessageId=m.id JOIN conversations c ON b.childConversationId=c.id").use {
                assertTrue(it.moveToFirst()); assertEquals("branch point", it.getString(0)); assertEquals("child", it.getString(1)); assertFalse(it.moveToNext())
            }
            target.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        } }
    }

    @Test fun roomOpensVersion32WithMigrationAndValidatesSchema() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "migration-${java.util.UUID.randomUUID()}.db"
        val initial = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
        val id = seed(initial, "before migration")
        initial.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "retained"))
        initial.close()
        android.database.sqlite.SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, 0).use { sql ->
            // v32 has precisely the same 19 application tables; v33 only adds backup_identities.
            sql.execSQL("DROP TABLE backup_identities")
            sql.version = 32
        }
        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabaseMigrations.MIGRATION_32_33, AppDatabaseMigrations.MIGRATION_33_34, AppDatabaseMigrations.MIGRATION_34_35, AppDatabaseMigrations.MIGRATION_35_36, AppDatabaseMigrations.MIGRATION_36_37, AppDatabaseMigrations.MIGRATION_37_38, AppDatabaseMigrations.MIGRATION_38_39, AppDatabaseMigrations.MIGRATION_39_40, AppDatabaseMigrations.MIGRATION_40_41).allowMainThreadQueries().build()
        try {
            assertEquals("retained", upgraded.messageDao().getMessagesList(id).single().content)
            assertEquals(41, upgraded.openHelper.readableDatabase.version)
            upgraded.openHelper.readableDatabase.query("SELECT COUNT(*) FROM backup_identities").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
        } finally { upgraded.close(); context.deleteDatabase(name) }
    }

    @Test fun replyDirectionMigrationPreservesOldRowsAndRoomValidatesRealV33Schema() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "directions-${java.util.UUID.randomUUID()}.db"
        val oldSchema = com.google.gson.JsonParser.parseString(java.io.File("schemas/com.aiassistant.data.local.AppDatabase/33.json").readText()).asJsonObject.getAsJsonObject("database")
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { sql ->
            val setup = oldSchema.getAsJsonArray("setupQueries")
            oldSchema.getAsJsonArray("entities").forEach { entity ->
                val obj = entity.asJsonObject
                val table = obj.get("tableName").asString
                sql.execSQL(obj.get("createSql").asString.replace("\${TABLE_NAME}", table))
                obj.getAsJsonArray("indices")?.forEach { index -> sql.execSQL(index.asJsonObject.get("createSql").asString.replace("\${TABLE_NAME}", table)) }
            }
            setup.forEach { sql.execSQL(it.asString) }
            fun insert(table: String, model: Any) {
                val entity = oldSchema.getAsJsonArray("entities").first { it.asJsonObject.get("tableName").asString == table }.asJsonObject
                val values = com.google.gson.Gson().toJsonTree(model).asJsonObject
                val cv = android.content.ContentValues()
                entity.getAsJsonArray("fields").forEach { field ->
                    val column = field.asJsonObject.get("columnName").asString
                    val value = values.get(column)
                    when {
                        value == null || value.isJsonNull -> cv.putNull(column)
                        value.asJsonPrimitive.isBoolean -> cv.put(column, if (value.asBoolean) 1 else 0)
                        else -> cv.put(column, value.asString)
                    }
                }
                sql.insertOrThrow(table, null, cv)
            }
            insert("api_configs", ApiConfig(id = 1, name = "old", provider = "proxy", baseUrl = "https://example.invalid", apiKey = "test", modelName = "exact"))
            insert("conversations", Conversation(id = 1, title = "retained", apiConfigId = 1, modelName = "exact"))
            insert("messages", Message(id = 1, conversationId = 1, role = "user", content = "old message"))
            sql.version = 33
        }
        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabaseMigrations.MIGRATION_33_34, AppDatabaseMigrations.MIGRATION_34_35, AppDatabaseMigrations.MIGRATION_35_36, AppDatabaseMigrations.MIGRATION_36_37, AppDatabaseMigrations.MIGRATION_37_38, AppDatabaseMigrations.MIGRATION_38_39, AppDatabaseMigrations.MIGRATION_39_40, AppDatabaseMigrations.MIGRATION_40_41).allowMainThreadQueries().build()
        try {
            val conv = upgraded.conversationDao().getConversationById(1)!!
            assertEquals("retained", conv.title); assertFalse(conv.enableReplyDirections); assertEquals(2, conv.replyDirectionCount)
            assertFalse(conv.enablePersonalization)
            assertEquals(41, upgraded.openHelper.readableDatabase.version)
            assertEquals("old message", upgraded.messageDao().getMessagesList(1).single().content)
            assertNull(upgraded.messageDao().getMessagesList(1).single().replyDirection)
        } finally { upgraded.close(); context.deleteDatabase(name) }
    }

    @Test fun usageMigrationPreservesV34StatisticsAndMarksUnknownMetadata() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "usage-${java.util.UUID.randomUUID()}.db"
        val schema = com.google.gson.JsonParser.parseString(java.io.File("schemas/com.aiassistant.data.local.AppDatabase/34.json").readText()).asJsonObject.getAsJsonObject("database")
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { sql ->
            schema.getAsJsonArray("entities").forEach { entity ->
                val obj = entity.asJsonObject
                val table = obj.get("tableName").asString
                sql.execSQL(obj.get("createSql").asString.replace("\${TABLE_NAME}", table))
                obj.getAsJsonArray("indices")?.forEach { index -> sql.execSQL(index.asJsonObject.get("createSql").asString.replace("\${TABLE_NAME}", table)) }
            }
            schema.getAsJsonArray("setupQueries").forEach { sql.execSQL(it.asString) }
            sql.execSQL("INSERT INTO api_usage_stats(id,apiConfigId,provider,modelName,inputTokens,outputTokens,thinkingTokens,totalTokens,cachedTokens,responseTime,success,timestamp) VALUES(1,1,'synthetic','model-test',100,20,5,125,40,900,1,100)")
            sql.version = 34
        }
        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabaseMigrations.MIGRATION_34_35, AppDatabaseMigrations.MIGRATION_35_36, AppDatabaseMigrations.MIGRATION_36_37, AppDatabaseMigrations.MIGRATION_37_38, AppDatabaseMigrations.MIGRATION_38_39, AppDatabaseMigrations.MIGRATION_39_40, AppDatabaseMigrations.MIGRATION_40_41).allowMainThreadQueries().build()
        try {
            val stat = upgraded.usageStatDao().getStatsListByTimeRange(0, 200).single()
            assertEquals(125, stat.totalTokens)
            assertEquals(40, stat.cachedTokens)
            assertEquals("legacy", stat.tokenSource)
            assertEquals("legacy", stat.requestKind)
            assertEquals("legacy", stat.completionStatus)
            assertEquals(0L, stat.firstTokenTimeMs)
            assertEquals(41, upgraded.openHelper.readableDatabase.version)
        } finally { upgraded.close(); context.deleteDatabase(name) }
    }

    @Test fun replyDirectionSettingsAndChosenRoundMetadataSurvivePortableBackup() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "directions")
            val conv = source.conversationDao().getConversationById(id)!!
            source.conversationDao().updateConversation(conv.copy(enableReplyDirections = true, replyDirectionCount = 4))
            source.messageDao().insertMessage(Message(conversationId = id, role = "assistant", content = "real reply", replyDirection = "one-round direction"))
            BackupGraphStore.restore(target, BackupGraphStore.export(source, id, { it }), { it }, {})
            val restored = target.openHelper.readableDatabase
            restored.query("SELECT enableReplyDirections,replyDirectionCount FROM conversations WHERE title='directions'").use {
                assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0)); assertEquals(4, it.getInt(1))
            }
            restored.query("SELECT content,replyDirection FROM messages WHERE role='assistant'").use {
                assertTrue(it.moveToFirst()); assertEquals("real reply", it.getString(0)); assertEquals("one-round direction", it.getString(1)); assertFalse(it.moveToNext())
            }
        } }
    }

    @Test fun inputInjectionMigrationKeepsV36ContentAndSummaryWhileDefaultingOff() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "injection-${java.util.UUID.randomUUID()}.db"
        val schema = com.google.gson.JsonParser.parseString(java.io.File("schemas/com.aiassistant.data.local.AppDatabase/36.json").readText()).asJsonObject.getAsJsonObject("database")
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { sql ->
            schema.getAsJsonArray("entities").forEach { entity ->
                val obj = entity.asJsonObject
                val table = obj.get("tableName").asString
                sql.execSQL(obj.get("createSql").asString.replace("\${TABLE_NAME}", table))
                obj.getAsJsonArray("indices")?.forEach { index -> sql.execSQL(index.asJsonObject.get("createSql").asString.replace("\${TABLE_NAME}", table)) }
            }
            schema.getAsJsonArray("setupQueries").forEach { sql.execSQL(it.asString) }
            fun insert(table: String, model: Any) {
                val entity = schema.getAsJsonArray("entities").first { it.asJsonObject.get("tableName").asString == table }.asJsonObject
                val values = com.google.gson.Gson().toJsonTree(model).asJsonObject
                val cv = android.content.ContentValues()
                entity.getAsJsonArray("fields").forEach { field ->
                    val column = field.asJsonObject.get("columnName").asString
                    val value = values.get(column)
                    when {
                        value == null || value.isJsonNull -> cv.putNull(column)
                        value.asJsonPrimitive.isBoolean -> cv.put(column, if (value.asBoolean) 1 else 0)
                        else -> cv.put(column, value.asString)
                    }
                }
                sql.insertOrThrow(table, null, cv)
            }
            insert("conversations", Conversation(id = 1, title = "legacy", apiConfigId = 1, modelName = "synthetic",
                rollingSummary = "retained summary", summaryUpdatedMessageId = 1, summaryUpdatedAt = 100))
            insert("messages", Message(id = 1, conversationId = 1, role = "assistant", content = "retained display", createdAt = 100))
            sql.version = 36
        }
        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabaseMigrations.MIGRATION_36_37, AppDatabaseMigrations.MIGRATION_37_38, AppDatabaseMigrations.MIGRATION_38_39, AppDatabaseMigrations.MIGRATION_39_40, AppDatabaseMigrations.MIGRATION_40_41).allowMainThreadQueries().build()
        try {
            val conv = upgraded.conversationDao().getConversationById(1)!!
            assertFalse(conv.enableInputInjection)
            assertFalse(conv.enablePersonalization)
            assertNull(conv.inputInjectionTrigger)
            assertEquals("retained summary", conv.rollingSummary)
            assertEquals(1L, conv.summaryUpdatedMessageId)
            assertEquals(100L, conv.summaryUpdatedAt)
            val message = upgraded.messageDao().getMessagesList(1).single()
            assertEquals("retained display", message.content)
            assertNull(message.modelContent)
            assertNull(message.injectionTargetMessageId)
            assertEquals(41, upgraded.openHelper.readableDatabase.version)
        } finally { upgraded.close(); context.deleteDatabase(name) }
    }

    @Test fun memoryMigrationFromV37ValidatesSchema() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "m37.db"
        val dbFile = context.getDatabasePath(name)
        dbFile.parentFile?.mkdirs()
        val schema = com.google.gson.JsonParser.parseString(java.io.File("schemas/com.aiassistant.data.local.AppDatabase/37.json").readText()).asJsonObject.getAsJsonObject("database")
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sql ->
            schema.getAsJsonArray("entities").forEach { entity ->
                val obj = entity.asJsonObject
                val table = obj.get("tableName").asString
                sql.execSQL(obj.get("createSql").asString.replace("\${TABLE_NAME}", table))
                obj.getAsJsonArray("indices")?.forEach { index -> sql.execSQL(index.asJsonObject.get("createSql").asString.replace("\${TABLE_NAME}", table)) }
            }
            schema.getAsJsonArray("setupQueries").forEach { sql.execSQL(it.asString) }
            sql.execSQL("INSERT INTO memory_items(id,scope,conversationId,content,keywords,sourceMessageId,confidence,isEnabled,createdAt,updatedAt) VALUES(1,'global',NULL,'严禁使用敬语称呼我',NULL,NULL,0.9,1,100,100)")
            sql.execSQL("INSERT INTO memory_items(id,scope,conversationId,content,keywords,sourceMessageId,confidence,isEnabled,createdAt,updatedAt) VALUES(2,'user',NULL,'常住在杭州西湖区',NULL,NULL,0.8,1,100,100)")
            sql.version = 37
        }
        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabaseMigrations.MIGRATION_37_38, AppDatabaseMigrations.MIGRATION_38_39, AppDatabaseMigrations.MIGRATION_39_40, AppDatabaseMigrations.MIGRATION_40_41).allowMainThreadQueries().build()
        try {
            assertEquals(41, upgraded.openHelper.readableDatabase.version)
            val memories = upgraded.memoryDao().getAllActiveGlobalMemories()
            assertEquals(2, memories.size)
            val m1 = memories.first { it.id == 1L }
            val m2 = memories.first { it.id == 2L }
            assertEquals("旧版 global 必须归一为 user", "user", m1.scope)
            assertEquals("INSTRUCTION", m1.category)
            assertEquals(5, m1.importance)
            assertEquals("IDENTITY", m2.category)
            assertEquals(4, m2.importance)
            assertTrue(upgraded.summaryChunkDao().getChunksList(1L).isEmpty())
            assertTrue(upgraded.vectorEmbeddingDao().getByTypeAndSpace("memory", "none").isEmpty())
        } finally { upgraded.close(); context.deleteDatabase(name) }
    }

    @Test fun personalizationMigrationFromV39ValidatesSchemaAndDefaultsOff() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "m39-${java.util.UUID.randomUUID()}.db"
        val dbFile = context.getDatabasePath(name)
        dbFile.parentFile?.mkdirs()
        val schema = com.google.gson.JsonParser.parseString(java.io.File("schemas/com.aiassistant.data.local.AppDatabase/39.json").readText()).asJsonObject.getAsJsonObject("database")
        android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sql ->
            schema.getAsJsonArray("entities").forEach { entity ->
                val obj = entity.asJsonObject
                val table = obj.get("tableName").asString
                sql.execSQL(obj.get("createSql").asString.replace("\${TABLE_NAME}", table))
                obj.getAsJsonArray("indices")?.forEach { index -> sql.execSQL(index.asJsonObject.get("createSql").asString.replace("\${TABLE_NAME}", table)) }
            }
            schema.getAsJsonArray("setupQueries").forEach { sql.execSQL(it.asString) }
            sql.execSQL("INSERT INTO conversations(id,title,apiConfigId,modelName,totalTokens,messageCount,isPinned,enableReplyDirections,replyDirectionCount,compressionTier,compressionRecentRounds,compressionCustomPercent,createdAt,updatedAt,enableInputInjection) VALUES(1,'v39会话',1,'synthetic-model',0,0,0,0,2,0,8,30,100,100,0)")
            sql.version = 39
        }
        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(AppDatabaseMigrations.MIGRATION_39_40, AppDatabaseMigrations.MIGRATION_40_41).allowMainThreadQueries().build()
        try {
            assertEquals(41, upgraded.openHelper.readableDatabase.version)
            val conv = upgraded.conversationDao().getConversationById(1L)!!
            assertEquals("v39会话", conv.title)
            assertFalse("从 v39 升级后的旧会话 enablePersonalization 必须默认关闭", conv.enablePersonalization)
            upgraded.conversationDao().updateConversation(conv.copy(enablePersonalization = true))
            assertTrue(upgraded.conversationDao().getConversationById(1L)!!.enablePersonalization)
        } finally { upgraded.close(); context.deleteDatabase(name) }
    }

    @Test fun portableBackupPreservesEnablePersonalizationAndDefaultsLegacySnapshotsOff() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "personalization-portable")
            val conv = source.conversationDao().getConversationById(id)!!
            assertFalse(conv.enablePersonalization)
            source.conversationDao().updateConversation(conv.copy(enablePersonalization = true))
            val exported = BackupGraphStore.export(source, id, { it })
            BackupGraphStore.restore(target, exported, { it }, {})
            val restored = target.conversationDao().getAllConversationsList().single { it.title == "personalization-portable" }
            assertTrue("开启的 enablePersonalization 应通过便携备份保留", restored.enablePersonalization)

            // 移除字段模拟旧版备份，恢复后必须回退为 false（关闭）
            val legacySnapshot = exported.deepCopy()
            legacySnapshot.getAsJsonObject("tables").getAsJsonArray("conversations").forEach {
                it.asJsonObject.remove("enablePersonalization")
            }
            BackupGraphStore.restore(target, legacySnapshot, { it }, {})
            val legacyRestored = target.conversationDao().getConversationById(restored.id)!!
            assertFalse("旧版备份缺失 enablePersonalization 字段时必须恢复为 false", legacyRestored.enablePersonalization)
        } }
    }

    @Test fun portableBackupPreservesV38MemoryFieldsSummaryChunksAndRestoresLegacyV37Snapshots() = runBlocking {
        database().use { source -> database().use { target ->
            val convId = seed(source, "v38-portable")
            val m1 = source.messageDao().insertMessage(Message(conversationId = convId, role = "user", content = "开场白"))
            val m2 = source.messageDao().insertMessage(Message(conversationId = convId, role = "assistant", content = "回应"))
            val memId = source.memoryDao().insertMemory(MemoryItem(
                scope = "user", content = "对海鲜过敏", category = "IDENTITY", importance = 5, isPinned = true,
                accessCount = 3, lastAccessedAt = 999L
            ))
            source.memoryDao().insertMemory(MemoryItem(
                scope = "user", content = "旧过敏记录", category = "IDENTITY", isEnabled = false,
                archivedAt = 888L, supersededById = memId
            ))
            source.summaryChunkDao().insertChunk(ConversationSummaryChunk(
                conversationId = convId, chunkIndex = 0, startMessageId = m1, endMessageId = m2,
                messageCount = 2, summaryText = "第一段合成剧情", isPinned = true, sourceKind = "MODEL_NEUTRAL"
            ))

            val snapshot = BackupGraphStore.export(source, null, { it })
            BackupGraphStore.restore(target, snapshot, { it }, {})
            val restoredActive = target.memoryDao().getAllActiveGlobalMemories().single()
            assertEquals("IDENTITY", restoredActive.category)
            assertEquals(5, restoredActive.importance)
            assertTrue(restoredActive.isPinned)
            assertEquals(3, restoredActive.accessCount)
            val restoredChunk = target.summaryChunkDao().getChunksList(
                target.conversationDao().getAllConversations().first().single().id
            ).single()
            assertEquals("第一段合成剧情", restoredChunk.summaryText)
            assertTrue(restoredChunk.isPinned)
            assertEquals("MODEL_NEUTRAL", restoredChunk.sourceKind)

            // 模拟旧版 v37 备份（缺少 conversation_summary_chunks 表与新 memory_items 字段），仍须无缝导入
            val legacySnapshot = snapshot.deepCopy()
            legacySnapshot.getAsJsonObject("tables").remove("conversation_summary_chunks")
            legacySnapshot.getAsJsonObject("tables").getAsJsonArray("memory_items").forEach { el ->
                val obj = el.asJsonObject
                listOf("category", "importance", "isPinned", "archivedAt", "supersededById", "relatedIdsJson", "accessCount", "lastAccessedAt").forEach {
                    obj.remove(it)
                }
            }
            database().use { targetLegacy ->
                BackupGraphStore.restore(targetLegacy, legacySnapshot, { it }, {})
                assertTrue(targetLegacy.memoryDao().getAllActiveGlobalMemories().isNotEmpty())
            }
        } }
    }

    @Test fun inputInjectionPortableBackupRemapsTargetAndRetainsDisplayAndModelBodies() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "injection")
            val original = source.conversationDao().getConversationById(id)!!
            source.conversationDao().updateConversation(original.copy(enableInputInjection = true, inputInjectionTrigger = "custom trigger"))
            val assistant = source.messageDao().insertMessage(Message(conversationId = id, role = "assistant", content = "visible assistant",
                modelContent = "visible assistant\n\nvisible input", createdAt = 100))
            source.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "visible input", modelContent = "custom trigger",
                injectionTargetMessageId = assistant, createdAt = 200))
            val unrelated = seed(target, "unrelated")
            target.messageDao().insertMessage(Message(conversationId = unrelated, role = "assistant", content = "local unrelated"))
            val output = java.io.StringWriter()
            BackupGraphStore.writeFullSnapshot(source, output) { it }
            val snapshot = com.google.gson.JsonParser.parseString(output.toString()).asJsonObject
            repeat(2) { BackupGraphStore.restore(target, snapshot, { it }, {}) }
            val restored = target.conversationDao().getAllConversations().first().single { it.title == "injection" }
            assertTrue(restored.enableInputInjection)
            assertEquals("custom trigger", restored.inputInjectionTrigger)
            val messages = target.messageDao().getMessagesList(restored.id)
            assertEquals(listOf("visible assistant", "visible input"), messages.map { it.content })
            assertEquals(listOf("visible assistant\n\nvisible input", "custom trigger"), messages.map { it.modelContent })
            assertNotEquals(assistant, messages.first().id)
            assertEquals(messages.first().id, messages.last().injectionTargetMessageId)
            assertEquals("local unrelated", target.messageDao().getMessagesList(unrelated).single().content)
        } }
    }

    @Test fun olderSnapshotResetsInjectionMetadataWhenReplacingPortableIdentities() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "old format")
            val assistant = source.messageDao().insertMessage(Message(conversationId = id, role = "assistant", content = "base", createdAt = 100))
            source.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "input", createdAt = 200))
            val snapshot = BackupGraphStore.export(source, id, { it })
            snapshot.getAsJsonObject("tables").getAsJsonArray("conversations").forEach {
                it.asJsonObject.remove("enableInputInjection"); it.asJsonObject.remove("inputInjectionTrigger")
            }
            snapshot.getAsJsonObject("tables").getAsJsonArray("messages").forEach {
                it.asJsonObject.remove("modelContent"); it.asJsonObject.remove("injectionTargetMessageId")
            }
            BackupGraphStore.restore(target, snapshot, { it }, {})
            val conv = target.conversationDao().getAllConversations().first().single()
            target.conversationDao().updateConversation(conv.copy(enableInputInjection = true, inputInjectionTrigger = "new trigger"))
            val messages = target.messageDao().getMessagesList(conv.id)
            target.messageDao().updateMessage(messages.first().copy(modelContent = "base\n\ninput"))
            target.messageDao().updateMessage(messages.last().copy(modelContent = "new trigger", injectionTargetMessageId = messages.first().id))
            BackupGraphStore.restore(target, snapshot, { it }, {})
            assertFalse(target.conversationDao().getConversationById(conv.id)!!.enableInputInjection)
            assertNull(target.conversationDao().getConversationById(conv.id)!!.inputInjectionTrigger)
            target.messageDao().getMessagesList(conv.id).forEach { assertNull(it.modelContent); assertNull(it.injectionTargetMessageId) }
            assertEquals(assistant, messages.first().id)
        } }
    }

    @Test fun invalidInputInjectionTargetRejectsSnapshotBeforeMutatingTarget() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "invalid source")
            val user = source.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "source"))
            val snapshot = BackupGraphStore.export(source, id, { it })
            snapshot.getAsJsonObject("tables").getAsJsonArray("messages")[0].asJsonObject.addProperty("injectionTargetMessageId", user)
            val unrelated = seed(target, "unrelated")
            try { BackupGraphStore.restore(target, snapshot, { it }, {}); fail("user cannot be an injection target") }
            catch (_: IllegalArgumentException) { }
            assertEquals(listOf("unrelated"), target.conversationDao().getAllConversations().first().map { it.title })
            assertTrue(target.messageDao().getMessagesList(unrelated).isEmpty())
        } }
    }

    @Test fun conversationBundleRemapsInjectionAndSummaryWithoutChangingReadableExport() = runBlocking {
        database().use { db ->
            val id = seed(db, "bundle injection")
            val assistant = db.messageDao().insertMessage(Message(conversationId = id, role = "assistant", content = "base text",
                modelContent = "base text\n\ninput text", createdAt = 100))
            val user = db.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "input text", modelContent = "private trigger",
                injectionTargetMessageId = assistant, createdAt = 200))
            db.messageDao().insertMessage(Message(conversationId = id, role = "assistant", content = "new response", variantGroupId = "turn_$user", createdAt = 300))
            val conv = db.conversationDao().getConversationById(id)!!
            db.conversationDao().updateConversation(conv.copy(enableInputInjection = true, inputInjectionTrigger = "private trigger",
                rollingSummary = "saved summary", summaryUpdatedMessageId = assistant, summaryUpdatedAt = 100))
            val converter = com.aiassistant.utils.ConversationConverter(db.conversationDao(), db.messageDao(), db.roleplaySessionDao(),
                db.characterProfileDao(), db.roleplayScenarioDao(), db.memoryDao(), db.timelineNodeDao())
            val imported = converter.importBundle(converter.exportBundle(id))
            val restored = db.messageDao().getMessagesList(imported)
            assertEquals(restored.first().id, restored[1].injectionTargetMessageId)
            assertNotEquals(assistant, restored.first().id)
            assertEquals("turn_${restored[1].id}", restored.last().variantGroupId)
            assertEquals("base text\n\ninput text", restored.first().modelContent)
            assertEquals("private trigger", restored[1].modelContent)
            assertEquals(restored.first().id, db.conversationDao().getConversationById(imported)!!.summaryUpdatedMessageId)
            assertTrue(db.conversationDao().getConversationById(imported)!!.enableInputInjection)
            val markdown = converter.exportAsMarkdown(imported)
            val plain = converter.exportAsPlainText(imported)
            listOf(markdown, plain).forEach {
                assertFalse(it.contains("private trigger"))
                assertEquals(1, Regex("input text").findAll(it).count())
                assertTrue(it.indexOf("base text") < it.indexOf("input text"))
            }
        }
    }

    @Test fun legacyConversationBundleWithMissingOrZeroMessageIdsImportsEachEntryIndependently() = runBlocking {
        database().use { db ->
            val originalId = seed(db, "legacy no message IDs")
            val original = db.conversationDao().getConversationById(originalId)!!
            val source = listOf(
                Message(conversationId = originalId, role = "user", content = "synthetic old input one", createdAt = 100),
                Message(conversationId = originalId, role = "assistant", content = "synthetic old reply one", createdAt = 200),
                Message(conversationId = originalId, role = "user", content = "synthetic old input two", variantGroupId = "turn_0_user", createdAt = 300),
                Message(conversationId = originalId, role = "assistant", content = "synthetic old reply two", variantGroupId = "turn_0_assistant", createdAt = 400)
            )
            val gson = com.google.gson.Gson()
            val json = gson.toJsonTree(com.aiassistant.utils.ConversationExportBundle(
                conversation = original.copy(rollingSummary = "synthetic legacy summary", summaryUpdatedMessageId = 0),
                messages = source
            )).asJsonObject
            // Exercise both omitted IDs and explicit zero, as accepted before injection metadata existed.
            json.getAsJsonArray("messages")[0].asJsonObject.remove("id")
            json.getAsJsonArray("messages")[2].asJsonObject.remove("id")
            json.getAsJsonObject("conversation").remove("enableInputInjection")
            json.getAsJsonObject("conversation").remove("inputInjectionTrigger")
            val converter = com.aiassistant.utils.ConversationConverter(db.conversationDao(), db.messageDao(), db.roleplaySessionDao(),
                db.characterProfileDao(), db.roleplayScenarioDao(), db.memoryDao(), db.timelineNodeDao())
            val importedId = converter.importBundle(json.toString())
            val imported = db.messageDao().getMessagesList(importedId)
            assertEquals(source.map { it.content }, imported.map { it.content })
            assertEquals(source.map { it.role }, imported.map { it.role })
            assertEquals(source.map { it.variantGroupId }, imported.map { it.variantGroupId })
            assertEquals(4, imported.map { it.id }.distinct().size)
            assertTrue(imported.all { it.id > 0 && it.conversationId == importedId && it.modelContent == null && it.injectionTargetMessageId == null })
            val conversation = db.conversationDao().getConversationById(importedId)!!
            assertFalse(conversation.enableInputInjection)
            assertNull(conversation.inputInjectionTrigger)
            assertEquals("synthetic legacy summary", conversation.rollingSummary)
            assertNull(conversation.summaryUpdatedMessageId)
            assertTrue(db.messageDao().getMessagesList(originalId).isEmpty())
        }
    }

    @Test fun legacySingleJsonImportsIdempotentlyWithoutOverwritingSameLocalId() = runBlocking {
        database().use { target ->
            val unrelated = seed(target, "小说交流")
            val old = com.aiassistant.utils.BackupManager.SingleConversationExport(
                conversation = Conversation(id = unrelated, title = "小说交流", apiConfigId = 999, modelName = "old-model"),
                messages = listOf(Message(id = 42, conversationId = unrelated, role = "user", content = "legacy text", createdAt = 100))
            )
            val json = com.google.gson.Gson().toJson(old)
            repeat(2) { BackupGraphStore.restore(target, BackupGraphStore.legacySingle(json), { it }, {}) }
            assertTrue(target.messageDao().getMessagesList(unrelated).isEmpty())
            target.openHelper.readableDatabase.query("SELECT m.content,c.apiConfigId FROM messages m JOIN conversations c ON c.id=m.conversationId").use {
                assertTrue(it.moveToFirst()); assertEquals("legacy text", it.getString(0)); assertEquals(1L, it.getLong(1)); assertFalse(it.moveToNext())
            }
        }
    }

    @Test fun streamingFileRestoreHandlesLargeRowsAndRepeatedImportsWithoutWholeText() = runBlocking {
        database().use { source -> database().use { target ->
            val conversation = seed(source, "stream file")
            // One 1.5 MB row stays inside the Android CursorWindow limit; the rest adds row count.
            val large = "ascii-" + "x".repeat(1536 * 1024)
            source.messageDao().insertMessage(Message(conversationId = conversation, role = "assistant", content = large, createdAt = 100))
            repeat(1200) { source.messageDao().insertMessage(Message(conversationId = conversation, role = "user", content = "row-$it-" + "y".repeat(2048), createdAt = 200L + it)) }
            val file = java.io.File.createTempFile("echo-snapshot-", ".json")
            try {
                file.writer(Charsets.UTF_8).buffered().use { BackupGraphStore.writeFullSnapshot(source, it, { key -> key }) }
                assertTrue("fixture must span many rows", file.length() > 3L * 1024 * 1024)
                repeat(2) {
                    BackupGraphStore.restoreStream(target, openReader = { file.reader(Charsets.UTF_8) }, encryptKey = { it }, cancelRequest = {})
                }
                val restoredId = target.conversationDao().getAllConversations().first().single().id
                val restored = target.messageDao().getMessagesList(restoredId)
                assertEquals(1201, restored.size)
                assertEquals(large, restored.first { it.content.startsWith("ascii-") }.content)
                assertEquals(1201, target.conversationDao().getConversationById(restoredId)!!.messageCount)
                target.openHelper.readableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
            } finally { file.delete() }
        } }
    }

    @Test fun streamingRestoreRejectsIncompleteSnapshotBeforeTouchingDatabase() = runBlocking {
        database().use { target ->
            val existing = seed(target, "keep")
            val file = java.io.File.createTempFile("echo-bad-", ".json")
            try {
                file.writeText("""{"formatVersion":2,"complete":false,"tables":{}}""")
                try {
                    BackupGraphStore.restoreStream(target, openReader = { file.reader(Charsets.UTF_8) }, encryptKey = { it }, cancelRequest = {})
                    fail("incomplete snapshot accepted")
                } catch (_: IllegalArgumentException) { }
                assertEquals(listOf("keep"), target.conversationDao().getAllConversations().first().map { it.title })
                assertNotNull(target.conversationDao().getConversationById(existing))
            } finally { file.delete() }
        }
    }

    @Test fun restoreGuardRejectsEmptyOversizedAndLowHeapSnapshots() {
        assertNull(com.aiassistant.utils.BackupManager.guardSnapshot(16L * 1024 * 1024, 128L * 1024 * 1024))
        assertNotNull(com.aiassistant.utils.BackupManager.guardSnapshot(0L, 128L * 1024 * 1024))
        assertNotNull(com.aiassistant.utils.BackupManager.guardSnapshot(600L * 1024 * 1024, 512L * 1024 * 1024))
        assertNotNull(com.aiassistant.utils.BackupManager.guardSnapshot(4L * 1024 * 1024, 16L * 1024 * 1024))
    }

    @Test fun tolerantRestoreClearsDanglingNullableReferenceAndKeepsData() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "dangling folder")
            source.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "kept"))
            val snapshot = BackupGraphStore.export(source, null, { it })
            snapshot.getAsJsonObject("tables").getAsJsonArray("conversations")[0].asJsonObject.addProperty("folderId", 999)
            val file = java.io.File.createTempFile("echo-dangling-", ".json")
            try {
                file.writeText(snapshot.toString(), Charsets.UTF_8)
                try {
                    BackupGraphStore.restoreStream(target, openReader = { file.reader(Charsets.UTF_8) }, encryptKey = { it }, cancelRequest = {})
                    fail("strict restore accepted a dangling reference")
                } catch (_: IllegalStateException) { }
                assertTrue(target.conversationDao().getAllConversations().first().isEmpty())
                val report = BackupGraphStore.restoreStream(target, openReader = { file.reader(Charsets.UTF_8) },
                    tolerant = true, encryptKey = { it }, cancelRequest = {})
                assertEquals(1, report.clearedRefs)
                assertEquals(0, report.skippedRows)
                assertTrue(report.describe()!!.contains("conversations.folderId"))
                val restored = target.conversationDao().getAllConversations().first().single()
                assertNull(restored.folderId)
                assertEquals(listOf("kept"), target.messageDao().getMessagesList(restored.id).map { it.content })
            } finally { file.delete() }
        } }
    }

    @Test fun tolerantRestoreSkipsRowsWhoseRequiredReferenceIsGone() = runBlocking {
        database().use { source -> database().use { target ->
            val id = seed(source, "dangling stat")
            source.messageDao().insertMessage(Message(conversationId = id, role = "user", content = "kept"))
            // api_usage_stats.apiConfigId carries no foreign key, so a deleted config leaves a dangling row.
            source.openHelper.writableDatabase.execSQL(
                "INSERT INTO api_usage_stats(id,apiConfigId,provider,modelName,inputTokens,outputTokens,thinkingTokens," +
                    "totalTokens,cachedTokens,responseTime,success,timestamp,requestKind,tokenSource,completionStatus,firstTokenTimeMs) " +
                    "VALUES(1,999,'synthetic','model-test',0,0,0,0,0,0,1,100,'chat','exact','completed',0)"
            )
            val snapshot = BackupGraphStore.export(source, null, { it })
            val file = java.io.File.createTempFile("echo-orphan-", ".json")
            try {
                file.writeText(snapshot.toString(), Charsets.UTF_8)
                try {
                    BackupGraphStore.restoreStream(target, openReader = { file.reader(Charsets.UTF_8) }, encryptKey = { it }, cancelRequest = {})
                    fail("strict restore accepted a dangling required reference")
                } catch (_: IllegalStateException) { }
                val report = BackupGraphStore.restoreStream(target, openReader = { file.reader(Charsets.UTF_8) },
                    tolerant = true, encryptKey = { it }, cancelRequest = {})
                assertEquals(1, report.skippedRows)
                assertEquals(0, report.clearedRefs)
                assertTrue(report.describe()!!.contains("api_usage_stats.apiConfigId"))
                val restored = target.conversationDao().getAllConversations().first().single()
                assertEquals("dangling stat", restored.title)
                assertEquals(listOf("kept"), target.messageDao().getMessagesList(restored.id).map { it.content })
                target.openHelper.readableDatabase.query("SELECT COUNT(*) FROM api_usage_stats").use {
                    it.moveToFirst(); assertEquals(0, it.getInt(0))
                }
                target.openHelper.readableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
            } finally { file.delete() }
        } }
    }
}
