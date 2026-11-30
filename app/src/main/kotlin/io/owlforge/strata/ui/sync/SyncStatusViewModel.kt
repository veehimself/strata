package io.owlforge.strata.ui.sync

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.owlforge.strata.data.DeviceIdentity
import io.owlforge.strata.data.NoteRepository
import io.owlforge.strata.data.NoteVersion
import io.owlforge.strata.data.PeerDevice
import io.owlforge.strata.data.PeerStore
import io.owlforge.strata.domain.TimeFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

enum class Tone { OK, BEHIND, MISSING, AHEAD }

@Immutable
data class VersionCell(val text: String, val tone: Tone)

@Immutable
data class VersionRow(val noteId: String, val title: String, val cells: List<VersionCell>)

@Immutable
data class DeviceInfo(
    /** Short column heading in the version matrix. */
    val label: String,
    val name: String,
    val subtitle: String,
    val status: String,
    /** Null for neutral statuses such as "LOCAL ONLY". */
    val statusTone: Tone?,
    val noteCount: Int,
    val isThis: Boolean,
)

@Immutable
data class SyncUiState(
    val headline: String = "LOCAL ONLY",
    val detail: String = "Sync is not enabled yet. Notes stay on this device.",
    val deviceCount: Int = 1,
    val devices: List<DeviceInfo> = emptyList(),
    val rows: List<VersionRow> = emptyList(),
)

class SyncStatusViewModel(
    repo: NoteRepository,
    private val device: DeviceIdentity,
    peerStore: PeerStore,
) : ViewModel() {

    val state: StateFlow<SyncUiState> =
        combine(repo.versions, peerStore.peers) { notes, peers -> build(notes, peers) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncUiState())

    private fun build(notes: List<NoteVersion>, peers: List<PeerDevice>): SyncUiState {
        val now = System.currentTimeMillis()

        // One cell per device, this device first. A peer is compared against this device's version.
        val rows = notes.map { note ->
            val cells = buildList {
                add(VersionCell("v${note.version}", Tone.OK))
                for (peer in peers) {
                    val theirs = peer.versions[note.id]
                    add(
                        when {
                            theirs == null -> VersionCell("-", Tone.MISSING)
                            theirs == note.version -> VersionCell("v$theirs", Tone.OK)
                            theirs < note.version -> VersionCell("v$theirs", Tone.BEHIND)
                            else -> VersionCell("v$theirs", Tone.AHEAD)
                        },
                    )
                }
            }
            VersionRow(note.id, note.title.ifBlank { "Untitled" }, cells)
        }

        val thisBehind = rows.count { r -> r.cells.drop(1).any { it.tone == Tone.AHEAD } }
        val thisDevice = DeviceInfo(
            label = "THIS",
            name = device.name,
            subtitle = "THIS DEVICE \u00B7 ID ${device.shortId}",
            status = when {
                peers.isEmpty() -> "LOCAL ONLY"
                thisBehind == 0 -> "UP TO DATE"
                else -> "$thisBehind BEHIND"
            },
            statusTone = when {
                peers.isEmpty() -> null
                thisBehind == 0 -> Tone.OK
                else -> Tone.BEHIND
            },
            noteCount = notes.size,
            isThis = true,
        )

        val peerInfos = peers.mapIndexed { index, peer ->
            val column = index + 1
            val behind = rows.count { it.cells[column].tone != Tone.OK }
            DeviceInfo(
                label = peer.name.take(5).uppercase(),
                name = peer.name,
                subtitle = "LAST SEEN " + (peer.lastSeen?.let { TimeFormat.ago(it, now) } ?: "NEVER"),
                status = if (behind == 0) "UP TO DATE" else "$behind BEHIND",
                statusTone = if (behind == 0) Tone.OK else Tone.BEHIND,
                noteCount = peer.versions.size,
                isThis = false,
            )
        }

        val outOfSync = peerInfos.count { it.statusTone == Tone.BEHIND } + if (thisBehind > 0) 1 else 0
        return SyncUiState(
            headline = when {
                peers.isEmpty() -> "LOCAL ONLY"
                outOfSync == 0 -> "ALL SYNCED"
                else -> "$outOfSync OUT OF SYNC"
            },
            detail = if (peers.isEmpty()) {
                "Sync is not enabled yet. Notes stay on this device."
            } else {
                "Versions are compared per note across your devices."
            },
            deviceCount = 1 + peers.size,
            devices = listOf(thisDevice) + peerInfos,
            rows = rows,
        )
    }
}
