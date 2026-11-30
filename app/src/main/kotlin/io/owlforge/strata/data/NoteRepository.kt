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

    fun search(query: SearchQuery): Flow<List<NoteSummary>> =
        dao.search(buildSearchSql(query, TimeFormat.startOfToday()))

    suspend fun get(id: String): NoteEntity? = dao.get(id)

    suspend fun count(): Int = dao.count()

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
            dao.upsert(existing.copy(title = title, body = body, updatedAt = System.currentTimeMillis()))
            dao.clearTags(id)
            dao.insertTags(TagParser.extract(body).map { NoteTagEntity(id, it) })
        }
    }

    suspend fun setPinned(id: String, pinned: Boolean) = dao.setPinned(id, pinned)

    suspend fun trash(id: String) = dao.trash(id, System.currentTimeMillis())

    suspend fun deleteForever(id: String) = dao.deleteForever(id)
}
