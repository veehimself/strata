package io.owlforge.strata.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "notes", indices = [Index(value = ["deleted", "updatedAt"])])
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pinned: Boolean = false,
    val deleted: Boolean = false,
    val deletedAt: Long? = null,
    /** Local edit counter. Placeholder for the per-device change log that sync will use. */
    @ColumnInfo(defaultValue = "1") val version: Long = 1,
)

/** One row per (note, tag path). Folders in the explorer are derived from these paths. */
@Entity(
    tableName = "note_tags",
    primaryKeys = ["noteId", "path"],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("path")],
)
data class NoteTagEntity(
    val noteId: String,
    val path: String,
)

/** List projection: never loads full bodies for the home screen. */
data class NoteSummary(
    val id: String,
    val title: String,
    val preview: String,
    val updatedAt: Long,
    val pinned: Boolean,
)

/** Projection for the sync status page. */
data class NoteVersion(
    val id: String,
    val title: String,
    val version: Long,
)
