package io.owlforge.strata.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import io.owlforge.strata.domain.TagParser
import io.owlforge.strata.domain.WikiLinks
import io.owlforge.strata.ui.code.CodeHighlighter
import io.owlforge.strata.ui.theme.CodeFont
import io.owlforge.strata.ui.theme.CodeFontFeatures
import io.owlforge.strata.ui.theme.StrataColors

/** A horizontal rule line: where it starts in the text and which line number it is. */
data class RuleLine(val offset: Int, val line: Int)

/**
 * Styles markdown as you type. Every substitution keeps the text the same length
 * (a list marker becomes a bullet character one-for-one), so the offset mapping stays the identity.
 *
 * [knownTitles] holds lowercase note titles, used to colour resolved and unresolved wikilinks.
 * [cursorLine] is the line being edited; a horizontal rule shows its raw "---" there.
 */
class MarkdownTransformation(
    private val colors: StrataColors,
    private val knownTitles: Set<String>,
    private val cursorLine: Int,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(
            MarkdownStyler.style(text.text, colors, knownTitles, cursorLine),
            OffsetMapping.Identity,
        )
}

object MarkdownStyler {
    private const val BULLET = '\u2022'

    private val HEADING = Regex("^(#{1,6})\\s+")
    private val TODO_ITEM = Regex("^(\\s*)[-*+]\\s+(\\[[ xX]\\])\\s")
    private val LIST = Regex("^(\\s*)([-*+]|\\d+\\.)\\s+")
    private val QUOTE = Regex("^\\s*>")
    private val RULE = Regex("^\\s*([-*_])(\\s*\\1){2,}\\s*$")
    private val BOLD = Regex("\\*\\*([^*\\n]+)\\*\\*")
    private val ITALIC = Regex("(?<![*\\w])\\*([^*\\n]+)\\*(?![*\\w])|(?<![_\\w])_([^_\\n]+)_(?![_\\w])")
    private val INLINE_CODE = Regex("`[^`\\n]+`")

    private enum class Kind { TEXT, FENCE, CODE }

    private class Line(val text: String, val start: Int, val kind: Kind, val lang: String?) {
        val end: Int get() = start + text.length
    }

    private fun scan(text: String): List<Line> {
        val out = ArrayList<Line>()
        var pos = 0
        var lang: String? = null
        for (line in text.split('\n')) {
            val trimmed = line.trimStart()
            val isFence = trimmed.startsWith("```") || trimmed.startsWith("~~~")
            val kind = when {
                isFence -> {
                    lang = if (lang == null) trimmed.drop(3).trim().lowercase().ifEmpty { "text" } else null
                    Kind.FENCE
                }
                lang != null -> Kind.CODE
                else -> Kind.TEXT
            }
            out.add(Line(line, pos, kind, lang))
            pos += line.length + 1
        }
        return out
    }

    /** Horizontal rules outside code, so the editor can draw a real line across the page. */
    fun ruleLines(text: String): List<RuleLine> =
        scan(text).withIndex()
            .filter { (_, l) -> l.kind == Kind.TEXT && RULE.matches(l.text) }
            .map { (index, l) -> RuleLine(l.start, index) }

    fun lineIndexAt(text: String, offset: Int): Int {
        var count = 0
        for (i in 0 until offset.coerceIn(0, text.length)) {
            if (text[i] == '\n') count++
        }
        return count
    }

    fun style(text: String, c: StrataColors, knownTitles: Set<String>, cursorLine: Int): AnnotatedString {
        val lines = scan(text)
        return buildAnnotatedString {
            append(displayText(text, lines))
            for ((index, line) in lines.withIndex()) {
                when (line.kind) {
                    Kind.FENCE -> addStyle(fenceStyle(c), line.start, line.end)
                    Kind.CODE -> {
                        addStyle(codeStyle(c), line.start, line.end)
                        for (s in CodeHighlighter.spans(line.text, line.lang.orEmpty())) {
                            addStyle(CodeHighlighter.style(s.kind, c), line.start + s.start, line.start + s.end)
                        }
                    }
                    Kind.TEXT -> styleLine(line.text, line.start, c, knownTitles, index == cursorLine)
                }
            }
        }
    }

    /** Same length as [text]: list markers are swapped for a bullet character one-for-one. */
    private fun displayText(text: String, lines: List<Line>): String {
        val chars = text.toCharArray()
        for (l in lines) {
            if (l.kind != Kind.TEXT) continue
            if (RULE.matches(l.text) || TODO_ITEM.containsMatchIn(l.text)) continue
            val m = LIST.find(l.text) ?: continue
            val marker = m.groupValues[2]
            if (marker == "-" || marker == "*" || marker == "+") {
                chars[l.start + m.groupValues[1].length] = BULLET
            }
        }
        return String(chars)
    }

    private fun fenceStyle(c: StrataColors) = SpanStyle(color = c.textFaint, fontFamily = CodeFont)

    private fun codeStyle(c: StrataColors) = SpanStyle(
        fontFamily = CodeFont,
        fontSize = 14.sp,
        color = c.text,
        background = c.panel,
        fontFeatureSettings = CodeFontFeatures,
    )

    private fun AnnotatedString.Builder.styleLine(
        line: String,
        start: Int,
        c: StrataColors,
        knownTitles: Set<String>,
        active: Boolean,
    ) {
        val faint = SpanStyle(color = c.textFaint)

        if (RULE.matches(line)) {
            // Hidden: the editor draws the line itself. Raw text returns while the cursor is on it.
            addStyle(SpanStyle(color = if (active) c.textFaint else Color.Transparent), start, start + line.length)
            return
        }

        HEADING.find(line)?.let { m ->
            val level = m.groupValues[1].length
            val size = when (level) {
                1 -> 28.sp
                2 -> 22.sp
                3 -> 19.sp
                else -> 17.sp
            }
            addStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = size), start, start + line.length)
            addStyle(faint, start, start + level)
        }
        LIST.find(line)?.let { m ->
            val s = start + m.groupValues[1].length
            addStyle(SpanStyle(color = c.signal, fontWeight = FontWeight.Bold), s, s + m.groupValues[2].length)
        }
        TODO_ITEM.find(line)?.let { m ->
            val box = m.groups[2]!!.range
            addStyle(SpanStyle(color = c.signal, fontWeight = FontWeight.Bold), start + box.first, start + box.last + 1)
            if (line[box.first + 1] != ' ') {
                addStyle(
                    SpanStyle(color = c.textFaint, textDecoration = TextDecoration.LineThrough),
                    start + m.range.last + 1,
                    start + line.length,
                )
            }
        }
        QUOTE.find(line)?.let { m ->
            addStyle(faint, start, start + m.value.length)
        }
        for (m in BOLD.findAll(line)) {
            val a = start + m.range.first
            val b = start + m.range.last + 1
            addStyle(SpanStyle(fontWeight = FontWeight.Bold), a, b)
            addStyle(faint, a, a + 2)
            addStyle(faint, b - 2, b)
        }
        for (m in ITALIC.findAll(line)) {
            val a = start + m.range.first
            val b = start + m.range.last + 1
            addStyle(SpanStyle(fontStyle = FontStyle.Italic), a, b)
            addStyle(faint, a, a + 1)
            addStyle(faint, b - 1, b)
        }
        for (m in TagParser.TAG_REGEX.findAll(line)) {
            if (TagParser.normalize(m.groupValues[1]) == null) continue
            addStyle(SpanStyle(color = c.signal), start + m.range.first, start + m.range.last + 1)
        }
        for (m in WikiLinks.REGEX.findAll(line)) {
            val target = WikiLinks.target(m.groupValues[1]).lowercase()
            val known = target in knownTitles
            addStyle(
                SpanStyle(color = if (known) c.signal else c.warn, textDecoration = TextDecoration.Underline),
                start + m.range.first,
                start + m.range.last + 1,
            )
        }
        // Inline code goes last so it wins over tag and emphasis colours inside backticks.
        for (m in INLINE_CODE.findAll(line)) {
            addStyle(
                SpanStyle(fontFamily = CodeFont, color = c.text, background = c.panel),
                start + m.range.first,
                start + m.range.last + 1,
            )
        }
    }
}
