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
import io.owlforge.strata.domain.find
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
data class ChipItem(val path: String, val name: String)

@Immutable
data class HomeState(
    val ready: Boolean = false,
    val total: Int = 0,
    val scope: String? = null,
    val scopeCount: Int = 0,
    val chip: String? = null,
    val chips: List<ChipItem> = emptyList(),
    val rows: List<NoteRowModel> = emptyList(),
    val explorerOpen: Boolean = false,
    val explorerRows: List<ExplorerRow> = emptyList(),
)

class HomeViewModel(private val repo: NoteRepository) : ViewModel() {

    private data class Nav(
        val scope: String? = null,
        val chip: String? = null,
        val explorerOpen: Boolean = false,
        val expanded: Set<String> = emptySet(),
    )

    private val nav = MutableStateFlow(Nav())

    val state: StateFlow<HomeState> =
        combine(repo.summaries, repo.tags, nav) { summaries, tags, n -> compute(summaries, tags, n) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    fun toggleExplorer() = nav.update {
        if (it.explorerOpen) {
            it.copy(explorerOpen = false)
        } else {
            it.copy(explorerOpen = true, expanded = it.expanded + ancestorsOf(it.scope))
        }
    }

    fun selectScope(path: String?) = nav.update {
        it.copy(scope = path, chip = null, explorerOpen = false)
    }

    fun clearScope() = nav.update { it.copy(scope = null, chip = null) }

    fun selectChip(path: String?) = nav.update { it.copy(chip = path) }

    fun toggleExpanded(path: String) = nav.update {
        it.copy(expanded = if (path in it.expanded) it.expanded - path else it.expanded + path)
    }

    /** A new note created inside a folder starts with that folder's tag: folders are just tags. */
    fun createNote(onCreated: (String) -> Unit) {
        val folder = nav.value.chip ?: nav.value.scope
        viewModelScope.launch {
            val body = if (folder != null) "#$folder\n\n" else ""
            onCreated(repo.create(initialBody = body))
        }
    }

    private fun compute(summaries: List<NoteSummary>, tags: List<NoteTagEntity>, n: Nav): HomeState {
        val tagsByNote = tags.groupBy({ it.noteId }, { it.path })

        fun within(noteId: String, base: String?): Boolean =
            base == null || tagsByNote[noteId].orEmpty().any { it == base || it.startsWith("$base/") }

        val inScope = summaries.filter { within(it.id, n.scope) }
        val shown = if (n.chip == null) inScope else inScope.filter { within(it.id, n.chip) }

        val tree = buildTagTree(tags)
        val chipParent = tree.find(n.scope) ?: tree
        val chips = chipParent.children.values.map { ChipItem(it.path, it.name) }
        val now = System.currentTimeMillis()

        return HomeState(
            ready = true,
            total = summaries.size,
            scope = n.scope,
            scopeCount = inScope.size,
            chip = n.chip,
            chips = chips,
            rows = shown.map { it.toRow(tagsByNote[it.id].orEmpty(), now) },
            explorerOpen = n.explorerOpen,
            explorerRows = flattenTree(tree, n.expanded),
        )
    }
}
