package io.owlforge.strata.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.owlforge.strata.data.NoteRepository
import io.owlforge.strata.data.NoteSummary
import io.owlforge.strata.data.NoteTagEntity
import io.owlforge.strata.domain.ExplorerRow
import io.owlforge.strata.domain.ancestorsOf
import io.owlforge.strata.domain.buildTagTree
import io.owlforge.strata.domain.flattenTree
import io.owlforge.strata.ui.components.NoteRowModel
import io.owlforge.strata.ui.components.toRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ChipItem(val name: String, val selected: Boolean)

@Immutable
data class HomeState(
    val ready: Boolean = false,
    val total: Int = 0,
    val scope: String? = null,
    val scopeCount: Int = 0,
    val chips: List<ChipItem> = emptyList(),
    val rows: List<NoteRowModel> = emptyList(),
    val explorerOpen: Boolean = false,
    val explorerRows: List<ExplorerRow> = emptyList(),
    val selection: Set<String> = emptySet(),
    val undoCount: Int = 0,
    val undoToken: Long = 0,
)

class HomeViewModel(private val repo: NoteRepository) : ViewModel() {

    private data class Nav(
        val scope: String? = null,
        /** Selected filter chips, in tap order. Every segment of a nested tag is its own chip. */
        val tags: List<String> = emptyList(),
        val explorerOpen: Boolean = false,
        val expanded: Set<String> = emptySet(),
        val selected: Set<String> = emptySet(),
        val undo: List<String> = emptyList(),
        val undoToken: Long = 0,
    )

    private val nav = MutableStateFlow(Nav())

    val state: StateFlow<HomeState> =
        combine(repo.summaries, repo.tags, nav) { summaries, tags, n -> compute(summaries, tags, n) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    // Folders (explorer)

    fun toggleExplorer() = nav.update {
        if (it.explorerOpen) {
            it.copy(explorerOpen = false)
        } else {
            it.copy(explorerOpen = true, selected = emptySet(), expanded = it.expanded + ancestorsOf(it.scope))
        }
    }

    fun selectScope(path: String?) = nav.update {
        it.copy(scope = path, tags = emptyList(), selected = emptySet(), explorerOpen = false)
    }

    fun clearScope() = nav.update {
        it.copy(scope = null, tags = emptyList(), selected = emptySet())
    }

    fun toggleExpanded(path: String) = nav.update {
        it.copy(expanded = if (path in it.expanded) it.expanded - path else it.expanded + path)
    }

    // Filter chips

    /** Tap a chip to add it to the filter; tap it again to remove it (back to the previous state). */
    fun toggleChip(name: String) = nav.update {
        it.copy(
            tags = if (name in it.tags) it.tags - name else it.tags + name,
            selected = emptySet(),
        )
    }

    /** The ALL chip: clears every tag filter. */
    fun clearChips() = nav.update {
        if (it.tags.isEmpty()) it else it.copy(tags = emptyList(), selected = emptySet())
    }

    // Multi-select

    fun toggleSelect(id: String) = nav.update {
        it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id)
    }

    fun clearSelection() = nav.update { it.copy(selected = emptySet()) }

    fun selectAll() {
        val ids = state.value.rows.map { it.id }.toSet()
        nav.update { it.copy(selected = ids) }
    }

    fun pinSelected() {
        val current = state.value
        val chosen = current.rows.filter { it.id in current.selection }
        if (chosen.isEmpty()) return
        val pin = chosen.any { !it.pinned }
        viewModelScope.launch {
            repo.setPinnedAll(chosen.map { it.id }, pin)
            nav.update { it.copy(selected = emptySet()) }
        }
    }

    fun deleteSelected() {
        val ids = state.value.selection.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repo.trashAll(ids)
            nav.update { it.copy(selected = emptySet(), undo = ids, undoToken = it.undoToken + 1) }
        }
    }

    fun undoDelete() {
        val ids = nav.value.undo
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repo.restoreAll(ids)
            nav.update { it.copy(undo = emptyList()) }
        }
    }

    fun dismissUndo(token: Long) = nav.update {
        if (it.undoToken == token) it.copy(undo = emptyList()) else it
    }

    /** A new note created inside a folder starts with that folder's tag: folders are just tags. */
    fun createNote(onCreated: (String) -> Unit) {
        val folder = nav.value.scope
        viewModelScope.launch {
            val body = if (folder != null) "#$folder\n\n" else ""
            onCreated(repo.create(initialBody = body))
        }
    }

    private fun compute(summaries: List<NoteSummary>, tags: List<NoteTagEntity>, n: Nav): HomeState {
        val pathsByNote = tags.groupBy({ it.noteId }, { it.path })
        // "dev/os" counts as two tags, "dev" and "os".
        val segmentsByNote = pathsByNote.mapValues { (_, paths) -> paths.flatMap { it.split('/') }.toSet() }

        val scope = n.scope
        fun inScope(id: String): Boolean =
            scope == null || pathsByNote[id].orEmpty().any { it == scope || it.startsWith("$scope/") }

        val inScopeNotes = summaries.filter { inScope(it.id) }
        val shown = if (n.tags.isEmpty()) {
            inScopeNotes
        } else {
            inScopeNotes.filter { s ->
                val segments = segmentsByNote[s.id].orEmpty()
                n.tags.all { it in segments }
            }
        }

        // Chips: the selected tags first, then every other tag still present in the notes on screen.
        val facets = sortedSetOf<String>()
        for (s in shown) segmentsByNote[s.id]?.let { facets.addAll(it) }
        facets.removeAll(scope?.split('/')?.toSet().orEmpty())
        facets.removeAll(n.tags.toSet())
        val chips = n.tags.map { ChipItem(it, true) } + facets.map { ChipItem(it, false) }

        val now = System.currentTimeMillis()
        val rows = shown.map { it.toRow(pathsByNote[it.id].orEmpty(), now) }
        val visibleIds = rows.map { it.id }.toSet()

        return HomeState(
            ready = true,
            total = summaries.size,
            scope = scope,
            scopeCount = inScopeNotes.size,
            chips = chips,
            rows = rows,
            explorerOpen = n.explorerOpen,
            explorerRows = flattenTree(buildTagTree(tags), n.expanded),
            selection = n.selected.filterTo(HashSet()) { it in visibleIds },
            undoCount = n.undo.size,
            undoToken = n.undoToken,
        )
    }
}
