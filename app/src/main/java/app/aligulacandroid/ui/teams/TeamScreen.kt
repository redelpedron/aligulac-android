package app.aligulacandroid.ui.teams

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.FavouriteButton
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.model.TeamHeaderUi
import app.aligulacandroid.ui.components.ShareButton
import app.aligulacandroid.ui.navigation.AligulacLinks
import app.aligulacandroid.ui.model.TeamMemberUi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScreen(
    viewModel: TeamViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    onOpenPlayer: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel) { viewModel.messages.collect { snackbar.showSnackbar(it.resolve(resources)) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.team?.name ?: stringResource(R.string.team), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    ShareButton(title = state.team?.name, url = state.team?.let { AligulacLinks.teamUrl(it.id, it.name) })
                    FavouriteButton(
                        isFavourite = state.isFavourite,
                        enabled = state.team != null,
                        onToggle = viewModel::toggleFavourite,
                    )
                    OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout)
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "header") { state.team?.let { TeamHeader(it) } }
                memberSection(R.string.team_players, state.players, onOpenPlayer)
                memberSection(R.string.team_staff, state.staff, onOpenPlayer)
            }
        }
    }
}

private fun LazyListScope.memberSection(@StringRes title: Int, members: List<TeamMemberUi>, onOpenPlayer: (Int) -> Unit) {
    if (members.isEmpty()) return
    item(key = "title-$title") {
        Text(
            text = stringResource(R.string.section_with_count, stringResource(title), members.size),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        )
    }
    items(members, key = { "$title-${it.playerId}" }) { member ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenPlayer(member.playerId) }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RaceBadge(member.race)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(member.flag, member.tag).joinToString(" "),
                    style = MaterialTheme.typography.titleMedium,
                )
                member.name?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (member.playing) {
                when {
                    member.rating != null -> Text(
                        text = member.rating.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    member.ratingKnown -> Text(
                        text = "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> Text(
                        text = "…",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun TeamHeader(team: TeamHeaderUi) {
    Column(Modifier.padding(16.dp)) {
        Text(team.name, style = MaterialTheme.typography.headlineSmall)
        val subtitle = listOfNotNull(
            team.shortName,
            team.founded?.let { stringResource(R.string.team_founded, it) },
            team.disbanded?.let { stringResource(R.string.team_disbanded, it) },
        )
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Stat(stringResource(R.string.team_all_kill), team.allKill ?: "—")
                Stat(stringResource(R.string.team_proleague), team.proleague ?: "—")
                Stat(stringResource(R.string.rating), team.rating?.toString() ?: "—")
            }
            if (team.smallRoster) {
                Text(
                    text = stringResource(R.string.team_rating_needs_5),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    }
}
