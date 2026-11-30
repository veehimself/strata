package io.owlforge.strata.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Query(
        "SELECT id, title, SUBSTR(body, 1, 400) AS preview, updatedAt, pinned " +
            "FROM notes WHERE deleted = 0 ORDER BY pinned DESC, updatedAt DESC",
    )
    fun observeSummaries(): Flow<List<NoteSummary>>

    @Query(
        "SELECT t.noteId AS noteId, t.path AS path FROM note_tags t " +
            "JOIN notes n ON n.id = t.noteId WHERE n.deleted = 0",
    )
    fun observeTags(): Flow<List<NoteTagEntity>>

    @Query("SELECT title FROM notes WHERE deleted = 0 AND title != ''")
    fun observeTitles(): Flow<List<String>>

    @Query("SELECT id, title, version FROM notes WHERE deleted = 0 ORDER BY updatedAt DESC")
    fun observeVersions(): Flow<List<NoteVersion>>

    @RawQuery(observedEntities = [NoteEntity::class, NoteTagEntity::class])
    fun search(query: SupportSQLiteQuery): Flow<List<NoteSummary>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun get(id: String): NoteEntity?

    @Query("SELECT id FROM notes WHERE deleted = 0 AND title = :title COLLATE NOCASE LIMIT 1")
    suspend fun findIdByTitle(title: String): String?

    @Query("SELECT COUNT(*) FROM notes WHERE deleted = 0")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(note: NoteEntity)

    @Query("DELETE FROM note_tags WHERE noteId = :id")
    suspend fun clearTags(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTags(tags: List<NoteTagEntity>)

    @Query("UPDATE notes SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE notes SET pinned = :pinned WHERE id IN (:ids)")
    suspend fun setPinnedAll(ids: List<String>, pinned: Boolean)

    @Query("UPDATE notes SET deleted = 1, deletedAt = :now WHERE id = :id")
    suspend fun trash(id: String, now: Long)

    @Query("UPDATE notes SET deleted = 1, deletedAt = :now WHERE id IN (:ids)")
    suspend fun trashAll(ids: List<String>, now: Long)

    @Query("UPDATE notes SET deleted = 0, deletedAt = NULL WHERE id IN (:ids)")
    suspend fun restoreAll(ids: List<String>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteForever(id: String)
}
