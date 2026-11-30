package io.owlforge.strata.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.owlforge.strata.data.NoteEntity
import io.owlforge.strata.data.NoteRepository
import io.owlforge.strata.domain.TagParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class EditorViewModel(
    private val id: String,
    private val repo: NoteRepository,
    private val appScope: CoroutineScope,
) : ViewModel() {

    private val edits = MutableSharedFlow<Pair<String, String>>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private var last: Pair<String, String>? = null
    private var trashed = false

    init {
        viewModelScope.launch {
            edits.debounce(400).collect { (title, body) -> repo.save(id, title, body) }
        }
    }

    suspend fun load(): NoteEntity? = repo.get(id)

    fun onEdited(title: String, body: String) {
        val pair = title to body
        last = pair
        edits.tryEmit(pair)
    }

    /** Called when the app goes to the background: persist immediately instead of waiting for the debounce. */
    fun saveNow() {
        val pending = last ?: return
        if (trashed || isBlank(pending.first, pending.second)) return
        appScope.launch { repo.save(id, pending.first, pending.second) }
    }

    fun setPinned(pinned: Boolean) {
        viewModelScope.launch { repo.setPinned(id, pinned) }
    }

    fun trash(onDone: () -> Unit) {
        trashed = true
        viewModelScope.launch {
            repo.trash(id)
            onDone()
        }
    }

    /** Leaving the screen: save the final text, or discard a note that was never written in. */
    override fun onCleared() {
        if (trashed) return
        val pending = last
        appScope.launch {
            if (pending != null) {
                if (isBlank(pending.first, pending.second)) {
                    repo.deleteForever(id)
                } else {
                    repo.save(id, pending.first, pending.second)
                }
            } else {
                val note = repo.get(id)
                if (note != null && isBlank(note.title, note.body)) {
                    repo.deleteForever(id)
                }
            }
        }
    }

    private fun isBlank(title: String, body: String): Boolean =
        title.isBlank() && TagParser.isBlankIgnoringTags(body)
}
