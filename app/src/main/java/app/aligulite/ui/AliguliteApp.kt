package app.aligulite.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.aligulite.AppContainer
import app.aligulite.data.settings.ThemeMode
import app.aligulite.ui.about.AboutScreen
import app.aligulite.ui.player.PlayerScreen
import app.aligulite.ui.player.PlayerViewModel
import app.aligulite.ui.rankings.RankingsScreen
import app.aligulite.ui.rankings.RankingsViewModel
import kotlinx.serialization.Serializable

@Serializable
data object RankingsRoute

@Serializable
data class PlayerRoute(val id: Int)

@Serializable
data object AboutRoute

@Composable
fun AliguliteApp(container: AppContainer, themeMode: ThemeMode, onToggleTheme: () -> Unit) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = RankingsRoute) {
        composable<RankingsRoute> {
            val vm = viewModel { RankingsViewModel(container.repository) }
            RankingsScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenPlayer = { nav.navigate(PlayerRoute(it)) },
                onOpenAbout = { nav.navigate(AboutRoute) },
            )
        }
        composable<PlayerRoute> { entry ->
            val id = entry.toRoute<PlayerRoute>().id
            val vm = viewModel { PlayerViewModel(id, container.repository) }
            PlayerScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onBack = { nav.popBackStack() },
                onOpenPlayer = { nav.navigate(PlayerRoute(it)) },
            )
        }
        composable<AboutRoute> {
            AboutScreen(onBack = { nav.popBackStack() })
        }
    }
}
