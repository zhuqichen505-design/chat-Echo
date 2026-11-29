package com.aiassistant.data.local

import androidx.room.*
import com.aiassistant.domain.model.ForeshadowingItem
import com.aiassistant.domain.model.RegexRuleEntity
import com.aiassistant.domain.model.StoryChapter
import kotlinx.coroutines.flow.Flow

@Dao
interface StoryChapterDao {
    @Query("SELECT * FROM story_chapters WHERE conversationId = :conversationId ORDER BY chapterIndex ASC, id ASC")
    fun getChaptersFlow(conversationId: Long): Flow<List<StoryChapter>>

    @Query("SELECT * FROM story_chapters WHERE conversationId = :conversationId ORDER BY chapterIndex ASC, id ASC")
    suspend fun getChaptersList(conversationId: Long): List<StoryChapter>

    @Query("SELECT * FROM story_chapters WHERE id = :id")
    suspend fun getChapterById(id: Long): StoryChapter?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: StoryChapter): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<StoryChapter>): List<Long>

    @Update
    suspend fun updateChapter(chapter: StoryChapter)

    @Delete
    suspend fun deleteChapter(chapter: StoryChapter)

    @Query("DELETE FROM story_chapters WHERE id = :id")
    suspend fun deleteChapterById(id: Long)

    @Query("DELETE FROM story_chapters WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: Long)
}

@Dao
interface ForeshadowingDao {
    @Query("SELECT * FROM foreshadowing_items WHERE conversationId = :conversationId ORDER BY CASE status WHEN 'OPEN' THEN 0 WHEN 'PROGRESSED' THEN 1 ELSE 2 END, updatedAt DESC, id DESC")
    fun getItemsFlow(conversationId: Long): Flow<List<ForeshadowingItem>>

    @Query("SELECT * FROM foreshadowing_items WHERE conversationId = :conversationId ORDER BY CASE status WHEN 'OPEN' THEN 0 WHEN 'PROGRESSED' THEN 1 ELSE 2 END, updatedAt DESC, id DESC")
    suspend fun getItemsList(conversationId: Long): List<ForeshadowingItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ForeshadowingItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ForeshadowingItem>): List<Long>

    @Update
    suspend fun updateItem(item: ForeshadowingItem)

    @Delete
    suspend fun deleteItem(item: ForeshadowingItem)

    @Query("DELETE FROM foreshadowing_items WHERE id = :id")
    suspend fun deleteItemById(id: Long)

    @Query("DELETE FROM foreshadowing_items WHERE conversationId = :conversationId")
    suspend fun deleteByConversation(conversationId: Long)
}

@Dao
interface RegexRuleDao {
    @Query("SELECT * FROM regex_rules ORDER BY sortOrder ASC, id ASC")
    fun getAllRulesFlow(): Flow<List<RegexRuleEntity>>

    @Query("SELECT * FROM regex_rules ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllRulesList(): List<RegexRuleEntity>

    @Query("SELECT * FROM regex_rules WHERE isEnabled = 1 ORDER BY sortOrder ASC, id ASC")
    suspend fun getEnabledRulesList(): List<RegexRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: RegexRuleEntity): Long

    @Update
    suspend fun updateRule(rule: RegexRuleEntity)

    @Delete
    suspend fun deleteRule(rule: RegexRuleEntity)

    @Query("DELETE FROM regex_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)
}
