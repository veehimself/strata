package io.owlforge.strata.ui.code

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import io.owlforge.strata.ui.theme.StrataColors

object CodeHighlighter {
    enum class Kind { KEYWORD, STRING, NUMBER, COMMENT, TYPE }

    data class Span(val start: Int, val end: Int, val kind: Kind)

    fun style(kind: Kind, c: StrataColors): SpanStyle = when (kind) {
        Kind.KEYWORD -> SpanStyle(color = c.signal)
        Kind.STRING -> SpanStyle(color = c.synString)
        Kind.NUMBER -> SpanStyle(color = c.synNumber, fontWeight = FontWeight.Medium)
        Kind.COMMENT -> SpanStyle(color = c.synComment, fontStyle = FontStyle.Italic)
        Kind.TYPE -> SpanStyle(color = c.synType)
    }

    fun annotate(code: String, lang: String, c: StrataColors): AnnotatedString = buildAnnotatedString {
        append(code)
        var pos = 0
        for (line in code.split('\n')) {
            for (s in spans(line, lang)) {
                addStyle(style(s.kind, c), pos + s.start, pos + s.end)
            }
            pos += line.length + 1
        }
    }

    /** Single-line tokenizer: comments, strings, numbers, keywords, capitalised types and @annotations. */
    fun spans(line: String, lang: String): List<Span> {
        val out = ArrayList<Span>()
        val hashComments = lang in HASH_COMMENT_LANGS
        val n = line.length
        var i = 0
        while (i < n) {
            val ch = line[i]
            when {
                ch == '/' && i + 1 < n && line[i + 1] == '/' -> {
                    out.add(Span(i, n, Kind.COMMENT))
                    return out
                }
                hashComments && ch == '#' -> {
                    out.add(Span(i, n, Kind.COMMENT))
                    return out
                }
                ch == '"' || ch == '\'' -> {
                    val end = closingQuote(line, i)
                    if (end == -1) {
                        i++
                    } else {
                        out.add(Span(i, end + 1, Kind.STRING))
                        i = end + 1
                    }
                }
                ch.isDigit() && (i == 0 || !(line[i - 1].isLetterOrDigit() || line[i - 1] == '_')) -> {
                    var j = i + 1
                    while (j < n && (line[j].isLetterOrDigit() || line[j] == '_' || line[j] == '.')) j++
                    out.add(Span(i, j, Kind.NUMBER))
                    i = j
                }
                ch == '@' || ch == '_' || ch.isLetter() -> {
                    var j = i + 1
                    while (j < n && (line[j].isLetterOrDigit() || line[j] == '_')) j++
                    val word = line.substring(i, j)
                    when {
                        ch == '@' && word.length > 1 -> out.add(Span(i, j, Kind.TYPE))
                        word in KEYWORDS -> out.add(Span(i, j, Kind.KEYWORD))
                        ch.isUpperCase() -> out.add(Span(i, j, Kind.TYPE))
                    }
                    i = j
                }
                else -> i++
            }
        }
        return out
    }

    private fun closingQuote(line: String, start: Int): Int {
        val quote = line[start]
        var i = start + 1
        while (i < line.length) {
            when (line[i]) {
                '\\' -> i++
                quote -> return i
            }
            i++
        }
        return -1
    }

    private val HASH_COMMENT_LANGS = setOf(
        "python", "py", "sh", "bash", "zsh", "shell", "yaml", "yml", "toml",
        "nim", "ruby", "rb", "r", "make", "makefile", "dockerfile", "conf", "ini",
    )

    private val KEYWORDS = setOf(
        "abstract", "actual", "and", "as", "async", "await", "break", "by", "case", "catch", "class",
        "companion", "comptime", "const", "constructor", "continue", "crate", "data", "def", "default",
        "defer", "do", "elif", "else", "enum", "errdefer", "except", "expect", "export", "extends",
        "extern", "false", "final", "finally", "fn", "for", "from", "fun", "func", "go", "if", "impl",
        "implements", "import", "in", "inline", "init", "interface", "internal", "is", "lambda",
        "lateinit", "let", "macro", "match", "mod", "module", "mut", "new", "nil", "none", "not",
        "null", "object", "open", "operator", "or", "orelse", "override", "package", "packed", "pass",
        "private", "proc", "protected", "pub", "public", "raise", "return", "sealed", "select", "self",
        "static", "struct", "super", "suspend", "switch", "template", "test", "this", "throw", "trait",
        "true", "try", "type", "typealias", "undefined", "union", "unreachable", "unsafe", "use",
        "usingnamespace", "val", "var", "void", "volatile", "when", "where", "while", "with", "yield",
    )
}
