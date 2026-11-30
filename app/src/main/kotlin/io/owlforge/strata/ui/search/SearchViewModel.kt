package io.owlforge.strata.ui.search

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.owlforge.strata.data.NoteRepository
import io.owlforge.strata.domain.SearchQuery
import io.owlforge.strata.ui.components.NoteRowModel
import io.owlforge.strata.ui.components.toRow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SearchState(
    val active: Boolean = false,
    val query: String = "",
    val terms: List<String> = emptyList(),
    val rows: List<NoteRowModel> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repo: NoteRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    // Kept in memory for now; persistence comes with the settings store.
    private val _recents = MutableStateFlow<List<String>>(emptyList())
    val recents: StateFlow<List<String>> = _recents.asStateFlow()

    val results: StateFlow<SearchState> = _query
        .debounce(120)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { q ->
            if (q.isEmpty()) {
                flowOf(SearchState())
            } else {
                val parsed = SearchQuery.parse(q)
                combine(repo.search(parsed), repo.tags) { found, tags ->
                    val byNote = tags.groupBy({ it.noteId }, { it.path })
                    val now = System.currentTimeMillis()
                    SearchState(
                        active = true,
                        query = q,
                        terms = parsed.terms,
                        rows = found.map { it.toRow(byNote[it.id].orEmpty(), now) },
                    )
                }
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchState())

    fun setQuery(value: String) {
        _query.value = value
    }

    /** Adds the token to the query, or removes it when already present (quick filter chips). */
    fun toggleToken(token: String) {
        val parts = _query.value.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val next = if (token in parts) parts.filter { it != token } else parts + token
        _query.value = next.joinToString(" ")
    }

    fun commitRecent(q: String) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        _recents.update { (listOf(clean) + it.filter { r -> r != clean }).take(8) }
    }

    fun removeRecent(q: String) = _recents.update { list -> list.filter { it != q } }

    fun clearRecents() {
        _recents.value = emptyList()
    }

    /** Creates a note from the current query: free text becomes the title, #tags go into the body. */
    fun createFromQuery(onCreated: (String) -> Unit) {
        val raw = _query.value.trim()
        val parsed = SearchQuery.parse(raw)
        val title = parsed.terms.joinToString(" ").ifBlank { raw }
        val tagLine = parsed.tags.joinToString(" ") { "#$it" }
        val body = if (tagLine.isEmpty()) "" else "$tagLine\n\n"
        viewModelScope.launch {
            onCreated(repo.create(title = title, initialBody = body))
        }
    }
}
