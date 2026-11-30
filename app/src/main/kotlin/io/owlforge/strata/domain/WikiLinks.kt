package io.owlforge.strata.domain

data class WikiLink(val target: String, val range: IntRange)

object WikiLinks {
    val REGEX = Regex("\\[\\[([^\\]\\n]+)\\]\\]")

    /** "[[Note#Section|alias]]" links to the note called "Note". */
    fun target(inner: String): String = inner.substringBefore('|').substringBefore('#').trim()

    /** Wikilinks in [text], ignoring code. Ranges include the brackets. */
    fun find(text: String): List<WikiLink> =
        REGEX.findAll(TagParser.maskCode(text))
            .mapNotNull { m ->
                val target = target(m.groupValues[1])
                if (target.isEmpty()) null else WikiLink(target, m.range)
            }
            .toList()
}
