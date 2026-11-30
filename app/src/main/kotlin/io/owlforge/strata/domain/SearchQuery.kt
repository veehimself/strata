package io.owlforge.strata.domain

/**
 * Query language:
 *   word            free text (title or body), all words must match
 *   #dev/zig        tag or any sub-tag
 *   lang:zig        notes with a ```zig code block
 *   is:pinned  has:code  has:todo  edited:today  no:tag
 */
data class SearchQuery(
    val terms: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val langs: List<String> = emptyList(),
    val pinnedOnly: Boolean = false,
    val hasCode: Boolean = false,
    val hasTodo: Boolean = false,
    val editedToday: Boolean = false,
    val untagged: Boolean = false,
) {
    companion object {
        private val WHITESPACE = Regex("\\s+")

        fun parse(raw: String): SearchQuery {
            var q = SearchQuery()
            val terms = ArrayList<String>()
            val tags = ArrayList<String>()
            val langs = ArrayList<String>()

            for (token in raw.trim().split(WHITESPACE).filter { it.isNotEmpty() }) {
                val lower = token.lowercase()
                when {
                    lower == "#" -> Unit
                    lower.startsWith("#") -> {
                        TagParser.normalize(lower.drop(1).trimEnd('/'))?.let { tags.add(it) }
                    }
                    lower.startsWith("lang:") && lower.length > 5 -> langs.add(lower.removePrefix("lang:"))
                    lower == "is:pinned" -> q = q.copy(pinnedOnly = true)
                    lower == "has:code" -> q = q.copy(hasCode = true)
                    lower == "has:todo" -> q = q.copy(hasTodo = true)
                    lower == "edited:today" -> q = q.copy(editedToday = true)
                    lower == "no:tag" -> q = q.copy(untagged = true)
                    else -> terms.add(token)
                }
            }
            return q.copy(terms = terms, tags = tags, langs = langs)
        }
    }
}
