package io.owlforge.strata.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import io.owlforge.strata.ui.components.StrataIcon
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.components.SyncStatus
import io.owlforge.strata.ui.theme.Strata

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onOpenNote: (String) -> Unit,
    onNewNote: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val c = Strata.colors

    BackHandler(enabled = state.explorerOpen) { vm.toggleExplorer() }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding(),
    ) {
        HomeHeader(
            count = if (state.scope == null) state.total else state.scopeCount,
            scope = state.scope,
            explorerOpen = state.explorerOpen,
            sync = SyncStatus.LOCAL,
            onToggleExplorer = vm::toggleExplorer,
            onClearScope = vm::clearScope,
            onSync = onSettings,
        )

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
                        onChip = vm::selectChip,
                        onOpenNote = onOpenNote,
                        onSearch = onSearch,
                    )
                }
            }
        }

        BottomBar(onSearch = onSearch, onNew = onNewNote, onSettings = onSettings)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotesBody(
    state: HomeState,
    onChip: (String?) -> Unit,
    onOpenNote: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val currentOnSearch by rememberUpdatedState(onSearch)
    val triggerPx = with(density) { 96.dp.toPx() }

    val pull = remember(triggerPx) {
        PullToSearchState(
            triggerPx = triggerPx,
            onTrigger = { currentOnSearch() },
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
            ChipRow(chips = state.chips, selected = state.chip, onSelect = onChip)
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
                                "No notes match this folder."
                            },
                            modifier = Modifier.fillParentMaxHeight(0.9f),
                        )
                    }
                } else {
                    items(state.rows, key = { it.id }) { row ->
                        NoteRow(
                            row = row,
                            tagActive = state.scope != null,
                            onClick = { onOpenNote(row.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipRow(chips: List<ChipItem>, selected: String?, onSelect: (String?) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "all") {
            ChipButton(label = "ALL", selected = selected == null, onClick = { onSelect(null) })
        }
        items(chips, key = { it.path }) { chip ->
            ChipButton(label = chip.name, selected = selected == chip.path, onClick = { onSelect(chip.path) })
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
