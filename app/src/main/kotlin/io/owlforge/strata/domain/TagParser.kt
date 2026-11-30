package io.owlforge.strata.domain

import java.text.Normalizer

/**
 * Extracts #tag and #parent/child tags from markdown.
 *
 * - A tag starts with '#' not preceded by a letter, digit, '_', '/', '#' or '&'
 *   (so URL anchors and headings never match).
 * - Allowed characters: letters, digits, '_', '-', and '/' as the hierarchy separator.
 * - Must contain at least one letter ("#123" is an issue number, not a tag).
 * - Fenced code and inline code are ignored.
 * - Normalised to lowercase NFC so "#Kotlin" and "#kotlin" are the same folder.
 */
object TagParser {
    val TAG_REGEX = Regex("(?<![\\p{L}\\p{N}_/#&])#([\\p{L}\\p{N}_-]+(?:/[\\p{L}\\p{N}_-]+)*)")
    private val INLINE_CODE = Regex("`[^`\\n]*`")

    fun extract(text: String): Set<String> {
        val out = LinkedHashSet<String>()
        for (m in TAG_REGEX.findAll(maskCode(text))) {
            normalize(m.groupValues[1])?.let { out.add(it) }
        }
        return out
    }

    /** Ranges (including the leading '#') of every tag in [text], skipping code. */
    fun ranges(text: String): List<IntRange> =
        TAG_REGEX.findAll(maskCode(text))
            .filter { normalize(it.groupValues[1]) != null }
            .map { it.range }
            .toList()

    fun normalize(raw: String): String? {
        val t = Normalizer.normalize(raw, Normalizer.Form.NFC).lowercase()
        return if (t.any { it.isLetter() }) t else null
    }

    /** True when the text holds nothing but whitespace and tags. */
    fun isBlankIgnoringTags(text: String): Boolean =
        text.replace(TAG_REGEX, " ").isBlank()

    /** Replaces code with spaces, keeping every offset and newline intact. */
    fun maskCode(text: String): String {
        val sb = StringBuilder(text.length)
        var inFence = false
        var pos = 0
        while (pos <= text.length) {
            val nl = text.indexOf('\n', pos).let { if (it == -1) text.length else it }
            val line = text.substring(pos, nl)
            val trimmed = line.trimStart()
            val isFence = trimmed.startsWith("```") || trimmed.startsWith("~~~")
            when {
                isFence -> {
                    inFence = !inFence
                    sb.append(" ".repeat(line.length))
                }
                inFence -> sb.append(" ".repeat(line.length))
                else -> sb.append(INLINE_CODE.replace(line) { " ".repeat(it.value.length) })
            }
            if (nl < text.length) sb.append('\n')
            pos = nl + 1
        }
        return sb.toString()
    }
}
