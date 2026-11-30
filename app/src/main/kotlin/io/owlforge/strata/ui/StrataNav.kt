package io.owlforge.strata.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.owlforge.strata.StrataApp
import io.owlforge.strata.ui.editor.EditorScreen
import io.owlforge.strata.ui.editor.EditorViewModel
import io.owlforge.strata.ui.home.HomeScreen
import io.owlforge.strata.ui.home.HomeViewModel
import io.owlforge.strata.ui.search.SearchScreen
import io.owlforge.strata.ui.search.SearchViewModel
import io.owlforge.strata.ui.settings.SettingsScreen
import io.owlforge.strata.ui.sync.SyncStatusScreen
import io.owlforge.strata.ui.sync.SyncStatusViewModel

object Route {
    const val HOME = "home"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val SYNC = "sync"
    const val EDITOR = "editor/{id}"
    fun editor(id: String) = "editor/$id"
}

@Composable
fun StrataNav() {
    val nav = rememberNavController()
    val container = (LocalContext.current.applicationContext as StrataApp).container

    NavHost(
        navController = nav,
        startDestination = Route.HOME,
        enterTransition = { fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 24 } },
        exitTransition = { fadeOut(tween(120)) },
        popEnterTransition = { fadeIn(tween(160)) },
        popExitTransition = { fadeOut(tween(120)) + slideOutVertically(tween(180)) { it / 24 } },
    ) {
        composable(Route.HOME) {
            val vm: HomeViewModel = viewModel(
                factory = viewModelFactory { initializer { HomeViewModel(container.notes) } },
            )
            HomeScreen(
                vm = vm,
                onOpenNote = { id -> nav.navigate(Route.editor(id)) },
                onNewNote = { vm.createNote { id -> nav.navigate(Route.editor(id)) } },
                onSearch = { nav.navigate(Route.SEARCH) { launchSingleTop = true } },
                onSyncStatus = { nav.navigate(Route.SYNC) { launchSingleTop = true } },
                onSettings = { nav.navigate(Route.SETTINGS) { launchSingleTop = true } },
            )
        }

        composable(Route.SEARCH) {
            val vm: SearchViewModel = viewModel(
                factory = viewModelFactory { initializer { SearchViewModel(container.notes) } },
            )
            SearchScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenNote = { id -> nav.navigate(Route.editor(id)) },
                onCreate = {
                    vm.createFromQuery { id ->
                        nav.navigate(Route.editor(id)) {
                            popUpTo(Route.SEARCH) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable(
            route = Route.EDITOR,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            val vm: EditorViewModel = viewModel(
                key = "editor-$id",
                factory = viewModelFactory {
                    initializer { EditorViewModel(id, container.notes, container.appScope) }
                },
            )
            EditorScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenNote = { target -> nav.navigate(Route.editor(target)) },
            )
        }

        composable(Route.SYNC) {
            val vm: SyncStatusViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { SyncStatusViewModel(container.notes, container.device, container.peers) }
                },
            )
            SyncStatusScreen(vm = vm, onBack = { nav.popBackStack() })
        }

        composable(Route.SETTINGS) {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}
