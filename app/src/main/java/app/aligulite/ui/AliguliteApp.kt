package app.aligulite.ui

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.aligulite.AppContainer
import app.aligulite.R
import app.aligulite.data.settings.ThemeMode
import app.aligulite.ui.about.AboutScreen
import app.aligulite.ui.player.PlayerScreen
import app.aligulite.ui.player.PlayerViewModel
import app.aligulite.ui.rankings.RankingsScreen
import app.aligulite.ui.rankings.RankingsViewModel
import app.aligulite.ui.search.SearchScreen
import app.aligulite.ui.search.SearchViewModel
import app.aligulite.ui.teams.TeamRankingsScreen
import app.aligulite.ui.teams.TeamRankingsViewModel
import app.aligulite.ui.teams.TeamScreen
import app.aligulite.ui.teams.TeamViewModel
import kotlinx.serialization.Serializable

@Serializable
data object RankingsRoute

@Serializable
data object TeamsRoute

@Serializable
data object SearchRoute

@Serializable
data class PlayerRoute(val id: Int)

@Serializable
data class TeamRoute(val id: Int)

@Serializable
data object AboutRoute

private enum class Tab(val label: String, @DrawableRes val icon: Int, val route: Any) {
    PLAYERS("Players", R.drawable.ic_players, RankingsRoute),
    TEAMS("Teams", R.drawable.ic_teams, TeamsRoute),
    SEARCH("Search", R.drawable.ic_search, SearchRoute),
}

private fun NavDestination?.isTab(tab: Tab): Boolean = when (tab) {
    Tab.PLAYERS -> this?.hasRoute<RankingsRoute>() == true
    Tab.TEAMS -> this?.hasRoute<TeamsRoute>() == true
    Tab.SEARCH -> this?.hasRoute<SearchRoute>() == true
}

@Composable
fun AliguliteApp(container: AppContainer, themeMode: ThemeMode, onToggleTheme: () -> Unit) {
    val nav = rememberNavController()
    val bottomBar: @Composable () -> Unit = { TabBar(nav) }

    NavHost(navController = nav, startDestination = RankingsRoute) {
        composable<RankingsRoute> {
            val vm = viewModel { RankingsViewModel(container.repository) }
            RankingsScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenPlayer = { nav.navigate(PlayerRoute(it)) },
                onOpenAbout = { nav.navigate(AboutRoute) },
                bottomBar = bottomBar,
            )
        }
        composable<TeamsRoute> {
            val vm = viewModel { TeamRankingsViewModel(container.repository) }
            TeamRankingsScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenTeam = { nav.navigate(TeamRoute(it)) },
                onOpenAbout = { nav.navigate(AboutRoute) },
                bottomBar = bottomBar,
            )
        }
        composable<SearchRoute> {
            val vm = viewModel { SearchViewModel(container.repository, container.favourites) }
            SearchScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenPlayer = { nav.navigate(PlayerRoute(it)) },
                onOpenTeam = { nav.navigate(TeamRoute(it)) },
                onOpenAbout = { nav.navigate(AboutRoute) },
                bottomBar = bottomBar,
            )
        }
        composable<PlayerRoute> { entry ->
            val id = entry.toRoute<PlayerRoute>().id
            val vm = viewModel { PlayerViewModel(id, container.repository, container.favourites) }
            PlayerScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onBack = { nav.popBackStack() },
                onOpenPlayer = { nav.navigate(PlayerRoute(it)) },
            )
        }
        composable<TeamRoute> { entry ->
            val id = entry.toRoute<TeamRoute>().id
            val vm = viewModel { TeamViewModel(id, container.repository, container.favourites) }
            TeamScreen(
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

/** Players / Teams switcher; each tab keeps its own scroll position and filters. */
@Composable
private fun TabBar(nav: NavHostController) {
    val backStackEntry by nav.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    NavigationBar {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = destination.isTab(tab),
                onClick = {
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(tab.label) },
            )
        }
    }
}
