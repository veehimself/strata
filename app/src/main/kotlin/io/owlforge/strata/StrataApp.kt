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

    /** Lives as long as the process; used for work that must outlive a screen (final saves). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val notes = NoteRepository(database)

    init {
        if (BuildConfig.DEBUG) {
            appScope.launch { SeedData.seedIfEmpty(notes) }
        }
    }
}
