package io.owlforge.strata.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** What another device is known to hold: note id -> version. */
data class PeerDevice(
    val id: String,
    val name: String,
    val lastSeen: Long?,
    val versions: Map<String, Long>,
)

/** The sync engine will implement this. The status page only reads it. */
interface PeerStore {
    val peers: Flow<List<PeerDevice>>
}

/** Placeholder until sync exists: no other devices. */
object NoPeers : PeerStore {
    override val peers: Flow<List<PeerDevice>> = flowOf(emptyList())
}
