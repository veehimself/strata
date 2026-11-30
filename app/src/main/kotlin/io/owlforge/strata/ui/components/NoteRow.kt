package io.owlforge.strata.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.owlforge.strata.data.NoteSummary
import io.owlforge.strata.domain.Preview
import io.owlforge.strata.domain.TimeFormat
import io.owlforge.strata.ui.code.CodeHighlighter
import io.owlforge.strata.ui.theme.Strata
import io.owlforge.strata.ui.theme.StrataColors

@Immutable
data class NoteRowModel(
    val id: String,
    val tag: String?,
    val title: String,
    val preview: String,
    val codeLang: String?,
    val code: String?,
    val date: String,
    val pinned: Boolean,
)

fun NoteSummary.toRow(tagPaths: List<String>, now: Long): NoteRowModel {
    val p = Preview.build(preview)
    val sorted = tagPaths.sorted()
    val tag = when {
        sorted.isEmpty() -> null
        sorted.size == 1 -> sorted[0].uppercase()
        else -> "${sorted[0].uppercase()} +${sorted.size - 1}"
    }
    return NoteRowModel(
        id = id,
        tag = tag,
        title = title.ifBlank { "Untitled" },
        preview = p.text,
        codeLang = p.codeLang,
        code = p.code,
        date = TimeFormat.rowDate(updatedAt, now),
        pinned = pinned,
    )
}

@Composable
fun NoteRow(
    row: NoteRowModel,
    tagActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: List<String> = emptyList(),
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val c = Strata.colors
    val shape = RoundedCornerShape(4.dp)

    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (selected) c.signal.copy(alpha = 0.08f) else Color.Transparent)
                .tap(onLongClick = onLongClick, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            AnimatedVisibility(
                visible = selectionMode,
                enter = fadeIn(tween(120)) + expandHorizontally(tween(160)),
                exit = fadeOut(tween(80)) + shrinkHorizontally(tween(120)),
            ) {
                Box(
                    modifier = Modifier
                        .padding(end = 12.dp, top = 2.dp)
                        .size(22.dp)
                        .clip(shape)
                        .background(if (selected) c.signal else Color.Transparent)
                        .border(1.5.dp, if (selected) c.signal else c.textFaint, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        StrataIcon(icon = Icons.Default.Check, tint = c.onSignal, size = 16.dp)
                    }
                }
            }

            Column(Modifier.weight(1f)) {
                if (row.tag != null || row.pinned) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (row.tag != null) {
                            StrataText(
                                text = "[ ${row.tag} ]",
                                style = Strata.type.label.copy(color = if (tagActive) c.signal else c.textDim),
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                            )
                        }
                        if (row.pinned) {
                            Spacer(Modifier.width(8.dp))
                            StrataText(
                                text = "PINNED",
                                style = Strata.type.label.copy(fontSize = 10.sp, color = c.textFaint),
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                StrataText(text = row.title.uppercase(), style = Strata.type.title, maxLines = 2)
                if (row.code != null) {
                    Spacer(Modifier.height(10.dp))
                    CodePreview(lang = row.codeLang ?: "text", code = row.code)
                }
                if (row.preview.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    StrataText(
                        text = highlighted(row.preview, highlight, c),
                        style = Strata.type.body.copy(color = c.textDim),
                        maxLines = 3,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    StrataText(
                        text = row.date,
                        style = Strata.type.label.copy(color = c.textFaint),
                        maxLines = 1,
                    )
                }
            }
        }
        HRule()
    }
}

@Composable
fun CodePreview(lang: String, code: String, modifier: Modifier = Modifier) {
    val c = Strata.colors
    val shape = RoundedCornerShape(4.dp)
    val annotated = remember(code, lang, c) { CodeHighlighter.annotate(code, lang, c) }
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.panel)
            .border(1.dp, c.hairline, shape)
            .padding(12.dp),
    ) {
        StrataText(
            text = lang.uppercase(),
            style = Strata.type.label.copy(fontSize = 10.sp, color = c.textFaint),
            modifier = Modifier.align(Alignment.TopEnd),
            maxLines = 1,
        )
        StrataText(
            text = annotated,
            style = Strata.type.code,
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}

private fun highlighted(text: String, terms: List<String>, c: StrataColors): AnnotatedString {
    if (terms.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val lower = text.lowercase()
        for (term in terms) {
            if (term.isBlank()) continue
            val needle = term.lowercase()
            var from = 0
            while (true) {
                val i = lower.indexOf(needle, from)
                if (i < 0) break
                addStyle(SpanStyle(color = c.signal, background = c.signal.copy(alpha = 0.18f)), i, i + needle.length)
                from = i + needle.length
            }
        }
    }
}
