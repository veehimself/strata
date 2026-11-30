package io.owlforge.strata.data

import androidx.sqlite.db.SimpleSQLiteQuery
import io.owlforge.strata.domain.SearchQuery

private const val ESCAPE_CLAUSE = "ESCAPE '\\'"

private fun escapeLike(s: String): String =
    s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

/** Builds a parameterised query: every user-supplied value goes through bind args, never into the SQL text. */
fun buildSearchSql(q: SearchQuery, startOfToday: Long): SimpleSQLiteQuery {
    val where = StringBuilder("deleted = 0")
    val args = ArrayList<Any>()

    for (term in q.terms) {
        where.append(" AND (title LIKE ? $ESCAPE_CLAUSE OR body LIKE ? $ESCAPE_CLAUSE)")
        val pattern = "%${escapeLike(term)}%"
        args.add(pattern)
        args.add(pattern)
    }
    for (tag in q.tags) {
        where.append(" AND id IN (SELECT noteId FROM note_tags WHERE path = ? OR path LIKE ? $ESCAPE_CLAUSE)")
        args.add(tag)
        args.add("${escapeLike(tag)}/%")
    }
    for (lang in q.langs) {
        where.append(" AND body LIKE ? $ESCAPE_CLAUSE")
        args.add("%```${escapeLike(lang)}%")
    }
    if (q.pinnedOnly) where.append(" AND pinned = 1")
    if (q.hasCode) where.append(" AND body LIKE '%```%'")
    if (q.hasTodo) where.append(" AND body LIKE '%- [ ]%'")
    if (q.editedToday) {
        where.append(" AND updatedAt >= ?")
        args.add(startOfToday)
    }
    if (q.untagged) where.append(" AND id NOT IN (SELECT noteId FROM note_tags)")

    val sql = "SELECT id, title, SUBSTR(body, 1, 400) AS preview, updatedAt, pinned " +
        "FROM notes WHERE $where ORDER BY pinned DESC, updatedAt DESC"
    return SimpleSQLiteQuery(sql, args.toTypedArray())
}
