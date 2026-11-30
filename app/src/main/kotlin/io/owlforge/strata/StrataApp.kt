package io.owlforge.strata

import android.app.Application
import android.content.Context
import io.owlforge.strata.data.AppDatabase
import io.owlforge.strata.data.NoteRepository
import io.owlforge.strata.data.SeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import io.owlforge.strata.data.DeviceIdentity
import io.owlforge.strata.data.NoPeers
import io.owlforge.strata.data.PeerStore

class StrataApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Manual dependency container. Small enough that a DI framework would only add build time. */
class AppContainer(context: Context) {
    private val database = AppDatabase.build(context)

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val notes = NoteRepository(database)
    val device = DeviceIdentity(context)
    val peers: PeerStore = NoPeers

    init {
        if (BuildConfig.DEBUG) {
            appScope.launch { SeedData.seedIfEmpty(notes) }
        }
    }
}
