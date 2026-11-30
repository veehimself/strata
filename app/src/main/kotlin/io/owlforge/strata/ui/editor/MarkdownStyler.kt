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

/** A task-list box. Offsets are in the displayed text; [markIndex] is the index of the space or x in the source. */
data class CheckBox(val start: Int, val end: Int, val checked: Boolean, val markIndex: Int)

/** A tappable wikilink. Offsets are in the displayed text, [end] is exclusive. */
data class LinkSpan(val target: String, val start: Int, val end: Int)

/** The result of rendering a note: what to display, plus what the editor must draw or hit-test on top. */
class Rendered(
    val source: String,
    val display: AnnotatedString,
    val map: OffsetMap,
    /** Displayed offsets of horizontal rules to draw as lines. */
    val rules: List<Int>,
    val boxes: List<CheckBox>,
    val links: List<LinkSpan>,
)

class MarkdownTransformation(
    private val colors: StrataColors,
    private val knownTitles: Set<String>,
    /** Lines being edited. They keep their raw markdown. */
    private val active: IntRange,
) : VisualTransformation {

    private var cached: Pair<Rendered, TransformedText>? = null

    /** The most recent render, for drawing and hit-testing. */
    val rendered: Rendered? get() = cached?.first

    override fun filter(text: AnnotatedString): TransformedText {
        cached?.let { (previous, previousTransformed) ->
            if (previous.source == text.text) return previousTransformed
        }
        val fresh = MarkdownStyler.render(text.text, colors, knownTitles, active)
        val map = fresh.map
        val transformed = TransformedText(
            fresh.display,
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = map.toTransformed(offset)
                override fun transformedToOriginal(offset: Int): Int = map.toOriginal(offset)
            },
        )
        cached = fresh to transformed
        return transformed
    }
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

    // Everything below is collected in source offsets, then translated once the hidden ranges are known.
    private class Op(val style: SpanStyle, val start: Int, val end: Int)
    private class RawBox(val start: Int, val checked: Boolean, val markIndex: Int)
    private class RawLink(val target: String, val start: Int, val end: Int)

    private class Collector {
        val ops = ArrayList<Op>()
        val hidden = ArrayList<IntRange>()
        val bullets = ArrayList<Int>()
        val rules = ArrayList<Int>()
        val boxes = ArrayList<RawBox>()
        val links = ArrayList<RawLink>()
    }

    fun lineIndexAt(text: String, offset: Int): Int {
        var count = 0
        for (i in 0 until offset.coerceIn(0, text.length)) {
            if (text[i] == '\n') count++
        }
        return count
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

    /**
     * Renders [text]. Markers (hashes, asterisks, backticks, brackets) are removed from lines outside
     * [active] and shown dimmed on the lines inside it.
     */
    fun render(text: String, c: StrataColors, knownTitles: Set<String>, active: IntRange): Rendered {
        val out = Collector()
        for ((index, line) in scan(text).withIndex()) {
            when (line.kind) {
                Kind.FENCE -> out.ops.add(Op(fenceStyle(c), line.start, line.end))
                Kind.CODE -> {
                    out.ops.add(Op(codeStyle(c), line.start, line.end))
                    for (s in CodeHighlighter.spans(line.text, line.lang.orEmpty())) {
                        out.ops.add(Op(CodeHighlighter.style(s.kind, c), line.start + s.start, line.start + s.end))
                    }
                }
                Kind.TEXT -> renderLine(line, index in active, c, knownTitles, out)
            }
        }

        val map = OffsetMap(text.length, out.hidden)
        val chars = text.toCharArray()
        for (p in out.bullets) chars[p] = BULLET

        val display = buildAnnotatedString {
            append(map.filter(String(chars)))
            for (op in out.ops) {
                val s = map.toTransformed(op.start)
                val e = map.toTransformed(op.end)
                if (e > s) addStyle(op.style, s, e)
            }
        }

        return Rendered(
            source = text,
            display = display,
            map = map,
            rules = out.rules.map { map.toTransformed(it) },
            boxes = out.boxes.map {
                CheckBox(
                    start = map.toTransformed(it.start),
                    end = map.toTransformed(it.start + 3),
                    checked = it.checked,
                    markIndex = it.markIndex,
                )
            },
            links = out.links.mapNotNull { l ->
                val s = map.toTransformed(l.start)
                val e = map.toTransformed(l.end)
                if (e > s) LinkSpan(l.target, s, e) else null
            },
        )
    }

    private fun fenceStyle(c: StrataColors) = SpanStyle(color = c.textFaint, fontFamily = CodeFont)

    private fun codeStyle(c: StrataColors) = SpanStyle(
        fontFamily = CodeFont,
        fontSize = 14.sp,
        color = c.text,
        background = c.panel,
        fontFeatureSettings = CodeFontFeatures,
    )

    private fun renderLine(
        line: Line,
        active: Boolean,
        c: StrataColors,
        knownTitles: Set<String>,
        out: Collector,
    ) {
        val text = line.text
        val base = line.start
        val faint = SpanStyle(color = c.textFaint)

        // Dimmed while the line is being edited, hidden otherwise.
        fun mark(from: Int, to: Int) {
            if (to <= from) return
            if (active) {
                out.ops.add(Op(faint, base + from, base + to))
            } else {
                out.hidden.add((base + from) until (base + to))
            }
        }

        if (RULE.matches(text)) {
            if (active) {
                out.ops.add(Op(faint, base, base + text.length))
            } else {
                // The editor draws the line itself; the raw dashes become invisible.
                out.ops.add(Op(SpanStyle(color = Color.Transparent), base, base + text.length))
                out.rules.add(base)
            }
            return
        }

        HEADING.find(text)?.let { m ->
            val size = when (m.groupValues[1].length) {
                1 -> 28.sp
                2 -> 22.sp
                3 -> 19.sp
                else -> 17.sp
            }
            out.ops.add(Op(SpanStyle(fontWeight = FontWeight.Bold, fontSize = size), base, base + text.length))
            mark(0, m.value.length)
        }

        val todo = TODO_ITEM.find(text)
        if (todo != null) {
            val indent = todo.groupValues[1].length
            val box = todo.groups[2]!!.range
            val checked = text[box.first + 1] != ' '
            val afterBox = box.last + 1
            val textStart = todo.range.last + 1
            if (active) {
                out.ops.add(
                    Op(SpanStyle(color = c.signal, fontWeight = FontWeight.Bold), base + indent, base + afterBox),
                )
            } else {
                // "- " and the space after "]" go away; the three box characters stay as invisible
                // placeholders and the editor draws the checkbox over them.
                out.hidden.add((base + indent) until (base + box.first))
                out.hidden.add((base + afterBox) until (base + textStart))
                out.ops.add(Op(SpanStyle(color = Color.Transparent), base + box.first, base + afterBox))
                out.boxes.add(RawBox(base + box.first, checked, base + box.first + 1))
            }
            if (checked) {
                out.ops.add(
                    Op(
                        SpanStyle(color = c.textFaint, textDecoration = TextDecoration.LineThrough),
                        base + textStart,
                        base + text.length,
                    ),
                )
            }
        } else {
            LIST.find(text)?.let { m ->
                val listMarker = m.groupValues[2]
                val markerStart = base + m.groupValues[1].length
                if (!active && listMarker.first() in "-*+") out.bullets.add(markerStart)
                out.ops.add(
                    Op(
                        SpanStyle(color = c.signal, fontWeight = FontWeight.Bold),
                        markerStart,
                        markerStart + listMarker.length,
                    ),
                )
            }
        }

        QUOTE.find(text)?.let { m -> out.ops.add(Op(faint, base, base + m.value.length)) }

        val code = INLINE_CODE.findAll(text).map { it.range }.toList()
        fun inCode(r: IntRange) = code.any { r.first <= it.last && r.last >= it.first }

        for (m in BOLD.findAll(text)) {
            if (inCode(m.range)) continue
            val a = m.range.first
            val b = m.range.last + 1
            out.ops.add(Op(SpanStyle(fontWeight = FontWeight.Bold), base + a, base + b))
            mark(a, a + 2)
            mark(b - 2, b)
        }
        for (m in ITALIC.findAll(text)) {
            if (inCode(m.range)) continue
            val a = m.range.first
            val b = m.range.last + 1
            out.ops.add(Op(SpanStyle(fontStyle = FontStyle.Italic), base + a, base + b))
            mark(a, a + 1)
            mark(b - 1, b)
        }
        for (m in TagParser.TAG_REGEX.findAll(text)) {
            if (inCode(m.range) || TagParser.normalize(m.groupValues[1]) == null) continue
            out.ops.add(Op(SpanStyle(color = c.signal), base + m.range.first, base + m.range.last + 1))
        }
        for (m in WikiLinks.REGEX.findAll(text)) {
            if (inCode(m.range)) continue
            val inner = m.groupValues[1]
            val target = WikiLinks.target(inner)
            if (target.isEmpty()) continue
            val a = m.range.first
            val b = m.range.last + 1
            val pipe = inner.indexOf('|')
            // [[target|alias]] shows only the alias; [[target]] shows the target.
            val openEnd = if (pipe >= 0) a + 2 + pipe + 1 else a + 2
            val known = target.lowercase() in knownTitles
            out.ops.add(
                Op(
                    SpanStyle(color = if (known) c.signal else c.warn, textDecoration = TextDecoration.Underline),
                    base + a,
                    base + b,
                ),
            )
            mark(a, openEnd)
            mark(b - 2, b)
            out.links.add(RawLink(target, base + a, base + b))
        }
        // Inline code goes last so it wins over tag and emphasis colours inside backticks.
        for (m in INLINE_CODE.findAll(text)) {
            val a = m.range.first
            val b = m.range.last + 1
            out.ops.add(
                Op(SpanStyle(fontFamily = CodeFont, color = c.text, background = c.panel), base + a, base + b),
            )
            mark(a, a + 1)
            mark(b - 1, b)
        }
    }
}
