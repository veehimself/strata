package io.owlforge.strata.ui.editor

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
import io.owlforge.strata.ui.code.CodeHighlighter
import io.owlforge.strata.ui.theme.CodeFont
import io.owlforge.strata.ui.theme.CodeFontFeatures
import io.owlforge.strata.ui.theme.StrataColors

/**
 * Styles markdown as you type. Markers stay visible (dimmed) for now: hiding them on
 * lines without the cursor needs a custom OffsetMapping and comes in the next milestone.
 */
class MarkdownTransformation(private val colors: StrataColors) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(MarkdownStyler.style(text.text, colors), OffsetMapping.Identity)
}

object MarkdownStyler {
    private val HEADING = Regex("^(#{1,6})\\s+")
    private val LIST = Regex("^(\\s*)([-*+]|\\d+\\.)\\s+")
    private val QUOTE = Regex("^\\s*>")
    private val BOLD = Regex("\\*\\*([^*\\n]+)\\*\\*")
    private val ITALIC = Regex("(?<![*\\w])\\*([^*\\n]+)\\*(?![*\\w])|(?<![_\\w])_([^_\\n]+)_(?![_\\w])")
    private val INLINE_CODE = Regex("`[^`\\n]+`")
    private val WIKILINK = Regex("\\[\\[[^\\]\\n]+\\]\\]")

    fun style(text: String, c: StrataColors): AnnotatedString = buildAnnotatedString {
        append(text)
        var pos = 0
        var fenceLang: String? = null

        for (line in text.split('\n')) {
            val start = pos
            val end = start + line.length
            pos = end + 1

            val trimmed = line.trimStart()
            val isFence = trimmed.startsWith("```") || trimmed.startsWith("~~~")
            val lang = fenceLang

            if (lang == null) {
                if (isFence) {
                    fenceLang = trimmed.drop(3).trim().lowercase().ifEmpty { "text" }
                    addStyle(fenceStyle(c), start, end)
                } else {
                    styleLine(line, start, c)
                }
            } else if (isFence) {
                addStyle(fenceStyle(c), start, end)
                fenceLang = null
            } else {
                addStyle(codeStyle(c), start, end)
                for (s in CodeHighlighter.spans(line, lang)) {
                    addStyle(CodeHighlighter.style(s.kind, c), start + s.start, start + s.end)
                }
            }
        }
    }

    private fun fenceStyle(c: StrataColors) = SpanStyle(color = c.textFaint, fontFamily = CodeFont)

    private fun codeStyle(c: StrataColors) = SpanStyle(
        fontFamily = CodeFont,
        fontSize = 14.sp,
        color = c.text,
        background = c.panel,
        fontFeatureSettings = CodeFontFeatures,
    )

    private fun AnnotatedString.Builder.styleLine(line: String, start: Int, c: StrataColors) {
        val faint = SpanStyle(color = c.textFaint)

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
        for (m in WIKILINK.findAll(line)) {
            addStyle(
                SpanStyle(color = c.signal, textDecoration = TextDecoration.Underline),
                start + m.range.first,
                start + m.range.last + 1,
            )
        }
        // Inline code goes last so it wins over tag and emphasis colors inside backticks.
        for (m in INLINE_CODE.findAll(line)) {
            addStyle(
                SpanStyle(fontFamily = CodeFont, color = c.text, background = c.panel),
                start + m.range.first,
                start + m.range.last + 1,
            )
        }
    }
}
