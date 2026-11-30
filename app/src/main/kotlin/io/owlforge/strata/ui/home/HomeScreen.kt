package io.owlforge.strata.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.owlforge.strata.ui.components.BottomBar
import io.owlforge.strata.ui.components.ChipButton
import io.owlforge.strata.ui.components.EmptyState
import io.owlforge.strata.ui.components.HRule
import io.owlforge.strata.ui.components.HomeHeader
import io.owlforge.strata.ui.components.NoteRow
import io.owlforge.strata.ui.components.SelectionBar
import io.owlforge.strata.ui.components.SelectionHeader
import io.owlforge.strata.ui.components.StrataIcon
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.components.SyncStatus
import io.owlforge.strata.ui.components.UndoBar
import io.owlforge.strata.ui.theme.Strata
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onOpenNote: (String) -> Unit,
    onNewNote: () -> Unit,
    onSearch: () -> Unit,
    onSyncStatus: () -> Unit,
    onSettings: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val c = Strata.colors
    val selecting = state.selection.isNotEmpty()

    BackHandler(enabled = selecting) { vm.clearSelection() }
    BackHandler(enabled = state.explorerOpen && !selecting) { vm.toggleExplorer() }

    // The undo bar dismisses itself after five seconds; a new delete restarts the timer.
    LaunchedEffect(state.undoToken) {
        val token = state.undoToken
        if (state.undoCount > 0) {
            delay(5_000)
            vm.dismissUndo(token)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding(),
    ) {
        if (selecting) {
            SelectionHeader(count = state.selection.size, onCancel = vm::clearSelection)
        } else {
            HomeHeader(
                count = if (state.scope == null) state.total else state.scopeCount,
                scope = state.scope,
                explorerOpen = state.explorerOpen,
                sync = SyncStatus.LOCAL,
                onToggleExplorer = vm::toggleExplorer,
                onClearScope = vm::clearScope,
                onSync = onSyncStatus,
            )
        }

        if (!state.ready) {
            Box(Modifier.weight(1f))
        } else {
            AnimatedContent(
                targetState = state.explorerOpen,
                modifier = Modifier.weight(1f),
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
                label = "home-body",
            ) { explorerOpen ->
                if (explorerOpen) {
                    ExplorerView(
                        rows = state.explorerRows,
                        total = state.total,
                        scope = state.scope,
                        onSelect = vm::selectScope,
                        onToggle = vm::toggleExpanded,
                    )
                } else {
                    NotesBody(
                        state = state,
                        selecting = selecting,
                        onAll = vm::clearChips,
                        onToggleChip = vm::toggleChip,
                        onRowClick = { id -> if (selecting) vm.toggleSelect(id) else onOpenNote(id) },
                        onRowLongClick = vm::toggleSelect,
                        onSearch = onSearch,
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.undoCount > 0 && !selecting,
            enter = fadeIn(tween(120)) + expandVertically(tween(160)),
            exit = fadeOut(tween(80)) + shrinkVertically(tween(120)),
        ) {
            val noun = if (state.undoCount == 1) "NOTE" else "NOTES"
            UndoBar(
                message = "${state.undoCount.toString().padStart(2, '0')} $noun DELETED",
                onUndo = vm::undoDelete,
            )
        }

        if (selecting) {
            val allPinned = state.rows.filter { it.id in state.selection }.all { it.pinned }
            SelectionBar(
                pinLabel = if (allPinned) "UNPIN" else "PIN",
                onSelectAll = vm::selectAll,
                onPin = vm::pinSelected,
                onDelete = vm::deleteSelected,
            )
        } else {
            BottomBar(onSearch = onSearch, onNew = onNewNote, onSettings = onSettings)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotesBody(
    state: HomeState,
    selecting: Boolean,
    onAll: () -> Unit,
    onToggleChip: (String) -> Unit,
    onRowClick: (String) -> Unit,
    onRowLongClick: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val currentOnSearch by rememberUpdatedState(onSearch)
    val currentSelecting by rememberUpdatedState(selecting)
    val triggerPx = with(density) { 96.dp.toPx() }

    val pull = remember(triggerPx) {
        PullToSearchState(
            triggerPx = triggerPx,
            onTrigger = { if (!currentSelecting) currentOnSearch() },
            onArmed = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) },
        )
    }
    val shown by animateFloatAsState(
        targetValue = if (pull.dragging) pull.distance else 0f,
        animationSpec = if (pull.dragging) snap<Float>() else spring<Float>(stiffness = Spring.StiffnessMediumLow),
        label = "pull-reveal",
    )

    Column(Modifier.fillMaxSize().nestedScroll(pull)) {
        if (state.chips.isNotEmpty()) {
            ChipRow(
                chips = state.chips,
                anySelected = state.chips.any { it.selected },
                onAll = onAll,
                onToggle = onToggleChip,
            )
            HRule()
        }
        PullReveal(heightPx = shown, armed = pull.armed)

        // The stretch overscroll effect would fight the pull gesture, so it is switched off here.
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                if (state.rows.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            headline = if (state.total == 0) "NO NOTES YET" else "NOTHING IN HERE",
                            hint = if (state.total == 0) {
                                "Pull down to search. Tap + NEW to write. Use #tags as folders."
                            } else {
                                "No notes match this filter."
                            },
                            modifier = Modifier.fillParentMaxHeight(0.9f),
                        )
                    }
                } else {
                    items(state.rows, key = { it.id }) { row ->
                        NoteRow(
                            row = row,
                            tagActive = state.scope != null,
                            onClick = { onRowClick(row.id) },
                            modifier = Modifier.animateItem(),
                            selectionMode = selecting,
                            selected = row.id in state.selection,
                            onLongClick = { onRowLongClick(row.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipRow(
    chips: List<ChipItem>,
    anySelected: Boolean,
    onAll: () -> Unit,
    onToggle: (String) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // ALL is active only when no tag is selected, and tapping it while active does nothing.
        item(key = "chip-all") {
            ChipButton(label = "ALL", selected = !anySelected, onClick = { if (anySelected) onAll() })
        }
        items(chips, key = { "tag-${it.name}" }) { chip ->
            Box(Modifier.animateItem()) {
                ChipButton(label = chip.name, selected = chip.selected, onClick = { onToggle(chip.name) })
            }
        }
    }
}

@Composable
private fun PullReveal(heightPx: Float, armed: Boolean) {
    if (heightPx < 1f) return
    val c = Strata.colors
    val height = with(LocalDensity.current) { heightPx.toDp() }
    Box(Modifier.fillMaxWidth().height(height).clipToBounds()) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrataIcon(icon = Icons.Default.Search, tint = if (armed) c.signal else c.textDim, size = 20.dp)
            Spacer(Modifier.width(10.dp))
            StrataText(
                text = "SEARCH NOTES, #TAGS, CODE",
                style = Strata.type.label.copy(color = c.textDim),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            StrataText(
                text = if (armed) "RELEASE" else "PULL",
                style = Strata.type.label.copy(color = if (armed) c.signal else c.textFaint),
                maxLines = 1,
            )
        }
        HRule(modifier = Modifier.align(Alignment.BottomCenter), thick = true)
    }
}
