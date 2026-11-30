package io.owlforge.strata.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.owlforge.strata.ui.components.ChipButton
import io.owlforge.strata.ui.components.EmptyState
import io.owlforge.strata.ui.components.HRule
import io.owlforge.strata.ui.components.IconAction
import io.owlforge.strata.ui.components.NoteRow
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.components.tap
import io.owlforge.strata.ui.theme.Strata

private val QUICK_FILTERS = listOf(
    "no:tag" to "#UNTAGGED",
    "is:pinned" to "PINNED",
    "edited:today" to "EDITED TODAY",
    "has:code" to "HAS CODE",
    "has:todo" to "HAS TODO",
)

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    vm: SearchViewModel,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
    onCreate: () -> Unit,
) {
    val c = Strata.colors
    val query by vm.query.collectAsStateWithLifecycle()
    val state by vm.results.collectAsStateWithLifecycle()
    val recents by vm.recents.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        SearchField(
            query = query,
            onChange = vm::setQuery,
            onClear = { vm.setQuery("") },
            onBack = onBack,
            focus = focus,
            onSearch = {
                vm.commitRecent(query)
                keyboard?.hide()
            },
        )
        HRule(thick = true)

        if (state.active) {
            Results(
                state = state,
                onOpenNote = { id ->
                    vm.commitRecent(query)
                    onOpenNote(id)
                },
                onCreate = onCreate,
            )
        } else {
            Idle(
                recents = recents,
                query = query,
                onPick = vm::setQuery,
                onRemove = vm::removeRecent,
                onClearRecents = vm::clearRecents,
                onToggle = vm::toggleToken,
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onChange: (String) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit,
    focus: FocusRequester,
    onSearch: () -> Unit,
) {
    val c = Strata.colors
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
        BasicTextField(
            value = query,
            onValueChange = onChange,
            singleLine = true,
            modifier = Modifier.weight(1f).focusRequester(focus),
            textStyle = Strata.type.searchInput,
            cursorBrush = SolidColor(c.signal),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        StrataText(
                            text = "SEARCH NOTES, #TAGS, CODE",
                            style = Strata.type.searchInput.copy(color = c.textFaint),
                            maxLines = 1,
                        )
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconAction(Icons.Default.Close, "Clear search", onClear)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Idle(
    recents: List<String>,
    query: String,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearRecents: () -> Unit,
    onToggle: (String) -> Unit,
) {
    val c = Strata.colors
    val activeTokens = query.trim().split(Regex("\\s+")).toSet()

    LazyColumn(Modifier.fillMaxSize()) {
        if (recents.isNotEmpty()) {
            item(key = "recent-label") {
                SectionLabel("RECENT", trailing = "CLEAR", onTrailing = onClearRecents)
            }
            items(recents, key = { "recent-$it" }) { recent ->
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .tap { onPick(recent) }
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StrataText(
                            text = recent,
                            style = Strata.type.mono.copy(fontSize = 16.sp),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        IconAction(Icons.Default.Close, "Remove recent search", { onRemove(recent) }, tint = c.textFaint)
                    }
                    HRule()
                }
            }
        }

        item(key = "filters") {
            Column {
                SectionLabel("QUICK FILTERS")
                FlowRow(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_FILTERS.forEach { (token, label) ->
                        ChipButton(label = label, selected = token in activeTokens, onClick = { onToggle(token) })
                    }
                }
            }
        }

        item(key = "tips") {
            Column {
                SectionLabel("TIPS")
                TipRow("#tag", "filter by tag")
                TipRow("lang:zig", "search code in a language")
                TipRow("has:code", "notes with code blocks")
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, trailing: String? = null, onTrailing: () -> Unit = {}) {
    val labelStyle = Strata.type.label.copy(fontWeight = FontWeight.Bold)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrataText(text = text, style = labelStyle)
            Spacer(Modifier.weight(1f))
            if (trailing != null) {
                StrataText(text = trailing, style = labelStyle, modifier = Modifier.tap(onClick = onTrailing))
            }
        }
        HRule(thick = true)
    }
}

@Composable
private fun TipRow(token: String, description: String) {
    val c = Strata.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        StrataText(text = token, style = Strata.type.mono.copy(color = c.signal), modifier = Modifier.width(112.dp))
        StrataText(text = description, style = Strata.type.mono.copy(color = c.textDim))
    }
}

@Composable
private fun Results(
    state: SearchState,
    onOpenNote: (String) -> Unit,
    onCreate: () -> Unit,
) {
    val c = Strata.colors
    if (state.rows.isEmpty()) {
        EmptyState(
            headline = "NOTHING MATCHES",
            hint = "No note matches \"${state.query}\".",
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, c.signal, RoundedCornerShape(4.dp))
                    .tap(onClick = onCreate)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                StrataText(
                    text = "+ CREATE NOTE '${state.query.uppercase()}'",
                    style = Strata.type.mono.copy(fontWeight = FontWeight.Bold, color = c.signal),
                    maxLines = 1,
                )
            }
        }
        return
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "count") {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    StrataText(
                        text = state.rows.size.toString().padStart(2, '0'),
                        style = Strata.type.numeral.copy(fontSize = 44.sp, lineHeight = 44.sp),
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(10.dp))
                    StrataText(
                        text = "RESULTS",
                        style = Strata.type.headerLabel,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                HRule(thick = true)
            }
        }
        items(state.rows, key = { it.id }) { row ->
            NoteRow(
                row = row,
                tagActive = false,
                onClick = { onOpenNote(row.id) },
                modifier = Modifier.animateItem(),
                highlight = state.terms,
            )
        }
    }
}
