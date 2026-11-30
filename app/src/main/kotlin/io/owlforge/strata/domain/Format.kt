package io.owlforge.strata.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class RowPreview(
    val text: String,
    val codeLang: String?,
    val code: String?,
)

/** Turns the first 400 characters of a note into a short multi-line preview plus an optional code snippet. */
object Preview {
    private const val MAX_LINES = 4

    private val WIKILINK = Regex("\\[\\[([^\\]]+)\\]\\]")
    private val HEADING_OR_QUOTE = Regex("^\\s*(#{1,6}|>)\\s+")
    private val LIST_MARKER = Regex("^\\s*[-*+]\\s+")
    private val INLINE_SPACES = Regex("[ \\t]+")

    fun build(body: String): RowPreview {
        var lang: String? = null
        val code = ArrayList<String>()
        val lines = ArrayList<String>()
        var inFence = false
        var firstDone = false

        for (raw in body.lines()) {
            val t = raw.trimStart()
            val isFence = t.startsWith("```") || t.startsWith("~~~")
            if (isFence) {
                if (!inFence) {
                    inFence = true
                    if (!firstDone && lang == null) {
                        lang = t.drop(3).trim().lowercase().ifEmpty { "text" }
                    }
                } else {
                    inFence = false
                    if (lang != null) firstDone = true
                }
                continue
            }
            if (inFence) {
                if (!firstDone && code.size < 2) code.add(raw)
                continue
            }
            val clean = cleanLine(raw)
            if (clean.isNotEmpty() && lines.size < MAX_LINES) lines.add(clean)
        }

        return RowPreview(
            text = lines.joinToString("\n").take(240),
            codeLang = if (code.isEmpty()) null else lang,
            code = if (code.isEmpty()) null else code.joinToString("\n"),
        )
    }

    private fun cleanLine(line: String): String =
        line
            .replace(TagParser.TAG_REGEX, " ")
            .replace(WIKILINK) { it.groupValues[1] }
            .replace(HEADING_OR_QUOTE, "")
            .replace(LIST_MARKER, "\u2022 ")
            .replace("**", "")
            .replace("`", "")
            .replace(INLINE_SPACES, " ")
            .trim()
}
object TimeFormat {
    private val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd", Locale.ENGLISH)

    fun rowDate(ts: Long, now: Long = System.currentTimeMillis()): String {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(date, today)
        return when {
            days <= 0L -> "TODAY"
            days == 1L -> "YESTERDAY"
            days < 7L -> "$days DAYS AGO"
            else -> MONTH_DAY.format(date).uppercase()
        }
    }

    fun ago(ts: Long, now: Long = System.currentTimeMillis()): String {
        val minutes = (now - ts) / 60_000
        return when {
            minutes < 1 -> "JUST NOW"
            minutes < 60 -> "${minutes}M AGO"
            minutes < 60 * 24 -> "${minutes / 60}H AGO"
            else -> "${minutes / (60 * 24)}D AGO"
        }
    }

    fun startOfToday(): Long =
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
