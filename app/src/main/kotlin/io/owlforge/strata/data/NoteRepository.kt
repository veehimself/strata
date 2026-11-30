package io.owlforge.strata.data

import androidx.room.withTransaction
import io.owlforge.strata.domain.SearchQuery
import io.owlforge.strata.domain.TagParser
import io.owlforge.strata.domain.TimeFormat
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class NoteRepository(private val db: AppDatabase) {
    private val dao = db.noteDao()

    val summaries: Flow<List<NoteSummary>> = dao.observeSummaries()
    val tags: Flow<List<NoteTagEntity>> = dao.observeTags()
    val titles: Flow<List<String>> = dao.observeTitles()
    val versions: Flow<List<NoteVersion>> = dao.observeVersions()

    fun search(query: SearchQuery): Flow<List<NoteSummary>> =
        dao.search(buildSearchSql(query, TimeFormat.startOfToday()))

    suspend fun get(id: String): NoteEntity? = dao.get(id)

    suspend fun count(): Int = dao.count()

    suspend fun findIdByTitle(title: String): String? = dao.findIdByTitle(title.trim())

    suspend fun findOrCreateByTitle(title: String): String =
        findIdByTitle(title) ?: create(title = title.trim())

    suspend fun create(title: String = "", initialBody: String = ""): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.upsert(NoteEntity(id = id, title = title, body = initialBody, createdAt = now, updatedAt = now))
            dao.insertTags(TagParser.extract(initialBody).map { NoteTagEntity(id, it) })
        }
        return id
    }

    suspend fun importNote(
        title: String,
        body: String,
        createdAt: Long,
        updatedAt: Long,
        pinned: Boolean = false,
    ) {
        val id = UUID.randomUUID().toString()
        db.withTransaction {
            dao.upsert(
                NoteEntity(
                    id = id,
                    title = title,
                    body = body,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    pinned = pinned,
                ),
            )
            dao.insertTags(TagParser.extract(body).map { NoteTagEntity(id, it) })
        }
    }

    /** Saves a note and re-derives its tags in one transaction. No-op when nothing changed. */
    suspend fun save(id: String, title: String, body: String) {
        db.withTransaction {
            val existing = dao.get(id) ?: return@withTransaction
            if (existing.title == title && existing.body == body) return@withTransaction
            dao.upsert(
                existing.copy(
                    title = title,
                    body = body,
                    updatedAt = System.currentTimeMillis(),
                    version = existing.version + 1,
                ),
            )
            dao.clearTags(id)
            dao.insertTags(TagParser.extract(body).map { NoteTagEntity(id, it) })
        }
    }

    suspend fun setPinned(id: String, pinned: Boolean) = dao.setPinned(id, pinned)

    suspend fun setPinnedAll(ids: List<String>, pinned: Boolean) {
        ids.chunked(CHUNK).forEach { dao.setPinnedAll(it, pinned) }
    }

    suspend fun trash(id: String) = dao.trash(id, System.currentTimeMillis())

    suspend fun trashAll(ids: List<String>) {
        val now = System.currentTimeMillis()
        ids.chunked(CHUNK).forEach { dao.trashAll(it, now) }
    }

    suspend fun restoreAll(ids: List<String>) {
        ids.chunked(CHUNK).forEach { dao.restoreAll(it) }
    }

    suspend fun deleteForever(id: String) = dao.deleteForever(id)

    private companion object {
        const val CHUNK = 500 // stays well under SQLite's bind-variable limit
    }
}
