package io.owlforge.strata.ui.editor

/**
 * Maps between a text and the same text with some character ranges removed (hidden markdown markers).
 * Offsets that fall inside a hidden range collapse onto the next visible character.
 */
class OffsetMap(private val originalLength: Int, hidden: List<IntRange>) {
    private val toTransformedTable = IntArray(originalLength + 1)
    private val toOriginalTable: IntArray
    val transformedLength: Int

    init {
        val isHidden = BooleanArray(originalLength)
        for (range in hidden) {
            for (i in range) {
                if (i in 0 until originalLength) isHidden[i] = true
            }
        }
        val kept = IntArray(originalLength + 1)
        var t = 0
        for (i in 0 until originalLength) {
            toTransformedTable[i] = t
            if (!isHidden[i]) {
                kept[t] = i
                t++
            }
        }
        toTransformedTable[originalLength] = t
        kept[t] = originalLength
        transformedLength = t
        toOriginalTable = kept.copyOf(t + 1)
    }

    fun toTransformed(offset: Int): Int = toTransformedTable[offset.coerceIn(0, originalLength)]

    fun toOriginal(offset: Int): Int = toOriginalTable[offset.coerceIn(0, transformedLength)]

    /** [text] without the hidden characters. */
    fun filter(text: String): String {
        val sb = StringBuilder(transformedLength)
        for (t in 0 until transformedLength) sb.append(text[toOriginalTable[t]])
        return sb.toString()
    }
}
