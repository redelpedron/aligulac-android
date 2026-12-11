package app.aligulacandroid.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import app.aligulacandroid.AppContainer
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.about.AboutScreen
import app.aligulacandroid.ui.calendar.CalendarScreen
import app.aligulacandroid.ui.calendar.CalendarViewModel
import app.aligulacandroid.ui.event.EventScreen
import app.aligulacandroid.ui.event.EventViewModel
import app.aligulacandroid.ui.h2h.HeadToHeadScreen
import app.aligulacandroid.ui.h2h.HeadToHeadViewModel
import app.aligulacandroid.ui.picker.PickedPlayer
import app.aligulacandroid.ui.picker.PlayerPickerScreen
import app.aligulacandroid.ui.player.PlayerScreen
import app.aligulacandroid.ui.player.PlayerViewModel
import app.aligulacandroid.ui.predict.PredictScreen
import app.aligulacandroid.ui.predict.PredictViewModel
import app.aligulacandroid.ui.rankings.RankingsScreen
import app.aligulacandroid.ui.rankings.RankingsViewModel
import app.aligulacandroid.ui.results.ResultsScreen
import app.aligulacandroid.ui.results.ResultsViewModel
import app.aligulacandroid.ui.search.SearchScreen
import app.aligulacandroid.ui.search.SearchViewModel
import app.aligulacandroid.ui.teams.TeamRankingsScreen
import app.aligulacandroid.ui.teams.TeamRankingsViewModel
import app.aligulacandroid.ui.teams.TeamScreen
import app.aligulacandroid.ui.teams.TeamViewModel
import kotlinx.serialization.Serializable

@Serializable
data object RankingsRoute

@Serializable
data object TeamsRoute

@Serializable
data object ResultsRoute

@Serializable
data object PredictRoute

@Serializable
data object SearchRoute

@Serializable
data class EventRoute(val id: Int)

@Serializable
data class PlayerRoute(val id: Int)

@Serializable
data class TeamRoute(val id: Int)

@Serializable
data object AboutRoute

@Serializable
data object CalendarRoute

/**
 * Pick a player; the choice goes back to the opening screen as [PickedPlayer.RESULT_KEY].
 * [compareWith] is the tag of the player being compared, or null for a plain pick. The title is
 * worded by the picker, so it follows the language even after a change.
 */
@Serializable
data class PickPlayerRoute(val compareWith: String? = null)

@Serializable
data class HeadToHeadRoute(val playerA: Int, val playerB: Int)

private enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int, val route: Any) {
    PLAYERS(R.string.tab_players, R.drawable.ic_players, RankingsRoute),
    TEAMS(R.string.tab_teams, R.drawable.ic_teams, TeamsRoute),
    RESULTS(R.string.tab_results, R.drawable.ic_results, ResultsRoute),
    PREDICT(R.string.tab_predict, R.drawable.ic_predict, PredictRoute),
    SEARCH(R.string.tab_search, R.drawable.ic_search, SearchRoute),
}

private fun NavDestination?.isTab(tab: Tab): Boolean = when (tab) {
    Tab.PLAYERS -> this?.hasRoute<RankingsRoute>() == true
    Tab.TEAMS -> this?.hasRoute<TeamsRoute>() == true
    Tab.RESULTS -> this?.hasRoute<ResultsRoute>() == true
    Tab.PREDICT -> this?.hasRoute<PredictRoute>() == true
    Tab.SEARCH -> this?.hasRoute<SearchRoute>() == true
}

@Composable
fun AligulacAndroidApp(container: AppContainer, themeMode: ThemeMode, onToggleTheme: () -> Unit) {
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
                onOpenCalendar = { nav.navigate(CalendarRoute) { launchSingleTop = true } },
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
                onOpenCalendar = { nav.navigate(CalendarRoute) { launchSingleTop = true } },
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
                onOpenEvent = { nav.navigate(EventRoute(it)) },
                onOpenAbout = { nav.navigate(AboutRoute) },
                onOpenCalendar = { nav.navigate(CalendarRoute) { launchSingleTop = true } },
                bottomBar = bottomBar,
            )
        }
        composable<ResultsRoute> {
            val vm = viewModel { ResultsViewModel(container.repository) }
            ResultsScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenEvent = { nav.navigate(EventRoute(it)) },
                onOpenHeadToHead = { a, b -> nav.navigate(HeadToHeadRoute(a, b)) },
                onOpenAbout = { nav.navigate(AboutRoute) },
                onOpenCalendar = { nav.navigate(CalendarRoute) { launchSingleTop = true } },
                bottomBar = bottomBar,
            )
        }
        composable<PredictRoute> { entry ->
            val vm = viewModel { PredictViewModel(container.repository) }
            // Players chosen in the picker come back through this entry's saved state.
            val picked by entry.savedStateHandle
                .getStateFlow<String?>(PickedPlayer.RESULT_KEY, null)
                .collectAsStateWithLifecycle()
            LaunchedEffect(picked) {
                val player = PickedPlayer.decode(picked) ?: return@LaunchedEffect
                entry.savedStateHandle[PickedPlayer.RESULT_KEY] = null
                vm.onPicked(player)
            }
            PredictScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onPickPlayer = { nav.navigate(PickPlayerRoute()) },
                onOpenHeadToHead = { a, b -> nav.navigate(HeadToHeadRoute(a, b)) },
                onOpenAbout = { nav.navigate(AboutRoute) },
                onOpenCalendar = { nav.navigate(CalendarRoute) { launchSingleTop = true } },
                bottomBar = bottomBar,
            )
        }
        composable<EventRoute> { entry ->
            val id = entry.toRoute<EventRoute>().id
            val vm = viewModel { EventViewModel(id, container.repository) }
            EventScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenAbout = { nav.navigate(AboutRoute) },
                onBack = { nav.popBackStack() },
                onOpenHeadToHead = { a, b -> nav.navigate(HeadToHeadRoute(a, b)) },
            )
        }
        composable<PlayerRoute> { entry ->
            val id = entry.toRoute<PlayerRoute>().id
            val vm = viewModel { PlayerViewModel(id, container.repository, container.favourites) }
            // An opponent picked for "Compare" comes back through this entry's saved state.
            val picked by entry.savedStateHandle
                .getStateFlow<String?>(PickedPlayer.RESULT_KEY, null)
                .collectAsStateWithLifecycle()
            LaunchedEffect(picked) {
                val opponent = PickedPlayer.decode(picked) ?: return@LaunchedEffect
                entry.savedStateHandle[PickedPlayer.RESULT_KEY] = null
                if (opponent.id != id) nav.navigate(HeadToHeadRoute(id, opponent.id))
            }
            PlayerScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenAbout = { nav.navigate(AboutRoute) },
                onBack = { nav.popBackStack() },
                onOpenPlayer = { nav.navigate(PlayerRoute(it)) },
                onOpenTeam = { nav.navigate(TeamRoute(it)) },
                onCompare = { tag -> nav.navigate(PickPlayerRoute(compareWith = tag)) },
            )
        }
        composable<PickPlayerRoute> { entry ->
            val compareWith = entry.toRoute<PickPlayerRoute>().compareWith
            val vm = viewModel { SearchViewModel(container.repository, container.favourites) }
            PlayerPickerScreen(
                title = compareWith?.let { stringResource(R.string.picker_compare_title, it) }
                    ?: stringResource(R.string.picker_choose_title),
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onPick = { player ->
                    nav.previousBackStackEntry?.savedStateHandle?.set(PickedPlayer.RESULT_KEY, player.encode())
                    nav.popBackStack()
                },
            )
        }
        composable<HeadToHeadRoute> { entry ->
            val route = entry.toRoute<HeadToHeadRoute>()
            val vm = viewModel { HeadToHeadViewModel(route.playerA, route.playerB, container.repository) }
            HeadToHeadScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenAbout = { nav.navigate(AboutRoute) },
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
                onOpenAbout = { nav.navigate(AboutRoute) },
                onBack = { nav.popBackStack() },
                onOpenPlayer = { nav.navigate(PlayerRoute(it)) },
            )
        }
        composable<CalendarRoute> {
            val vm = viewModel { CalendarViewModel(container.calendar) }
            CalendarScreen(
                viewModel = vm,
                themeMode = themeMode,
                onToggleTheme = onToggleTheme,
                onOpenAbout = { nav.navigate(AboutRoute) },
                onBack = { nav.popBackStack() },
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
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}
