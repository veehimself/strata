package io.owlforge.strata.ui.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class FormatAction(val label: String) {
    HEADING("H"),
    BOLD("B"),
    ITALIC("I"),
    LIST("-"),
    TODO("[ ]"),
    CODE("</>"),
    RULE("---"),
    TAG("#"),
    LINK("[["),
}

object EditorActions {

    fun apply(action: FormatAction, v: TextFieldValue): TextFieldValue = when (action) {
        FormatAction.HEADING -> togglePrefix(v, "## ")
        FormatAction.BOLD -> wrap(v, "**")
        FormatAction.ITALIC -> wrap(v, "*")
        FormatAction.LIST -> togglePrefix(v, "- ")
        FormatAction.TODO -> togglePrefix(v, "- [ ] ")
        FormatAction.CODE -> {
            val s = v.selection.min
            val lead = if (s > 0 && v.text[s - 1] != '\n') "\n" else ""
            insert(v, lead + "```\n\n```\n", cursorBack = 5)
        }
        FormatAction.RULE -> {
            val s = v.selection.min
            val lead = if (s > 0 && v.text[s - 1] != '\n') "\n" else ""
            insert(v, lead + "---\n")
        }
        FormatAction.TAG -> insert(v, "#")
        FormatAction.LINK -> insert(v, "[[]]", cursorBack = 2)
    }

    /** Wraps the selection in [marker]; with no selection, places the cursor between the markers. */
    fun wrap(v: TextFieldValue, marker: String): TextFieldValue {
        val s = v.selection.min
        val e = v.selection.max
        val selected = v.text.substring(s, e)
        val out = v.text.substring(0, s) + marker + selected + marker + v.text.substring(e)
        val selection = if (s == e) {
            TextRange(s + marker.length)
        } else {
            TextRange(s + marker.length, e + marker.length)
        }
        return v.copy(text = out, selection = selection)
    }

    /** Adds [prefix] at the start of the current line, or removes it when already there. */
    fun togglePrefix(v: TextFieldValue, prefix: String): TextFieldValue {
        val text = v.text
        val cursor = v.selection.min.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', cursor - 1) + 1
        val remove = text.startsWith(prefix, lineStart)
        val out = if (remove) {
            text.removeRange(lineStart, lineStart + prefix.length)
        } else {
            text.substring(0, lineStart) + prefix + text.substring(lineStart)
        }
        val delta = if (remove) -prefix.length else prefix.length
        val selection = TextRange(
            (v.selection.start + delta).coerceAtLeast(lineStart),
            (v.selection.end + delta).coerceAtLeast(lineStart),
        )
        return v.copy(text = out, selection = selection)
    }

    /** Flips a task between "[ ]" and "[x]". [markIndex] is the index of the character inside the brackets. */
    fun toggleTodo(v: TextFieldValue, markIndex: Int): TextFieldValue {
        if (markIndex !in v.text.indices) return v
        val next = if (v.text[markIndex] == ' ') "x" else " "
        return v.copy(
            text = v.text.replaceRange(markIndex, markIndex + 1, next),
            composition = null,
        )
    }

    fun insert(v: TextFieldValue, text: String, cursorBack: Int = 0): TextFieldValue {
        val s = v.selection.min
        val e = v.selection.max
        val out = v.text.substring(0, s) + text + v.text.substring(e)
        return v.copy(text = out, selection = TextRange(s + text.length - cursorBack))
    }
}
