package io.owlforge.strata.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagParserTest {

    @Test
    fun findsSimpleAndNestedTags() {
        val tags = TagParser.extract("Notes on #Kotlin and #dev/zig/kernel here")
        assertEquals(setOf("kotlin", "dev/zig/kernel"), tags)
    }

    @Test
    fun ignoresHeadingsIssueNumbersAndUrlAnchors() {
        val text = "# Title\n## Sub\nSee #123 and https://example.dev/page#section"
        assertEquals(emptySet<String>(), TagParser.extract(text))
    }

    @Test
    fun ignoresFencedAndInlineCode() {
        val text = "```\n#notatag\n```\n`#inline` and #real"
        assertEquals(setOf("real"), TagParser.extract(text))
    }

    @Test
    fun tagRangesIncludeTheHash() {
        assertEquals(listOf(2..3), TagParser.ranges("a #x b"))
    }

    @Test
    fun blankIgnoringTags() {
        assertTrue(TagParser.isBlankIgnoringTags("#dev/kotlin\n\n"))
        assertFalse(TagParser.isBlankIgnoringTags("#dev/kotlin\n\nhello"))
    }

    @Test
    fun maskCodeKeepsLengthAndNewlines() {
        val text = "a `b` c\n```\nx\n```\nd"
        val masked = TagParser.maskCode(text)
        assertEquals(text.length, masked.length)
        assertEquals(text.count { it == '\n' }, masked.count { it == '\n' })
    }
}
