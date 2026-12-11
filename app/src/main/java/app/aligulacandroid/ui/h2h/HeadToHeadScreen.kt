package app.aligulacandroid.ui.h2h

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.LoadMoreButton
import app.aligulacandroid.ui.components.PlayerMatchRow
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.model.HeadToHeadUi
import app.aligulacandroid.ui.model.MatchPredictionUi
import app.aligulacandroid.ui.model.SideUi
import app.aligulacandroid.ui.text.UiText
import app.aligulacandroid.ui.text.asString
import app.aligulacandroid.ui.theme.AligulacAndroidTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeadToHeadScreen(
    viewModel: HeadToHeadViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    onOpenPlayer: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val record = state.record

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.head_to_head)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
                actions = { OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout) },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading && record != null,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                when {
                    record != null -> item(key = "record") { RecordCard(record, onOpenPlayer) }
                    state.loading -> item(key = "loading") { Centered { CircularProgressIndicator() } }
                    else -> item(key = "error") { Notice(state.error?.asString() ?: stringResource(R.string.h2h_load_failed)) }
                }

                item(key = "prediction") {
                    PredictionCard(
                        record = record,
                        bestOf = state.bestOf,
                        predicting = state.predicting,
                        prediction = state.prediction,
                        error = state.predictionError,
                        onSelectBestOf = viewModel::selectBestOf,
                    )
                }

                if (record != null) {
                    // Pages can overlap when matches are added between requests; keys must stay unique.
                    val matches = (record.matches + state.moreMatches).distinctBy { it.matchId }
                    item(key = "matches-title") {
                        Text(
                            text = if (record.totalMatches > matches.size) {
                                stringResource(R.string.matches_latest_of, matches.size, record.totalMatches)
                            } else {
                                stringResource(R.string.section_with_count, stringResource(R.string.matches), matches.size)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(matches, key = { it.matchId }) { match ->
                        PlayerMatchRow(match = match, onClick = { onOpenPlayer(match.opponentId) })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (state.nextPage != null) {
                        item(key = "more") {
                            LoadMoreButton(loading = state.loadingMore, onClick = viewModel::loadMore)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordCard(record: HeadToHeadUi, onOpenPlayer: (Int) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Side(record.a, Alignment.Start, Modifier.weight(1f), onOpenPlayer)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${record.matchesA}–${record.matchesB}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.h2h_maps, record.gamesA, record.gamesB),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Side(record.b, Alignment.End, Modifier.weight(1f), onOpenPlayer)
        }
    }
}

@Composable
private fun Side(side: SideUi, alignment: Alignment.Horizontal, modifier: Modifier, onOpenPlayer: (Int) -> Unit) {
    Column(
        modifier = modifier.clickable { onOpenPlayer(side.id) },
        horizontalAlignment = alignment,
    ) {
        RaceBadge(side.race, width = 24.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = listOfNotNull(side.flag, side.tag).joinToString(" "),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        side.name?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PredictionCard(
    record: HeadToHeadUi?,
    bestOf: Int,
    predicting: Boolean,
    prediction: MatchPredictionUi?,
    error: UiText?,
    onSelectBestOf: (Int) -> Unit,
) {
    val extras = AligulacAndroidTheme.extras
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.h2h_prediction), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeadToHeadViewModel.BEST_OF.forEach { bo ->
                    FilterChip(selected = bo == bestOf, onClick = { onSelectBestOf(bo) }, label = { Text(stringResource(R.string.best_of, bo)) })
                }
            }
            when {
                prediction != null -> {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            text = "${record?.a?.tag ?: "A"} ${prediction.percentA}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${prediction.percentB} ${record?.b?.tag ?: "B"}",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { prediction.probA },
                        strokeCap = StrokeCap.Butt,
                        trackColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                    )
                    prediction.outcomes.forEach { outcome ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                text = "${outcome.scoreA}–${outcome.scoreB}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (outcome.aWins) extras.win else extras.loss,
                                modifier = Modifier.weight(1f),
                            )
                            Text(outcome.probability, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (predicting) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                predicting -> Centered { CircularProgressIndicator() }
                else -> Text(
                    text = error?.asString() ?: stringResource(R.string.h2h_no_prediction),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Notice(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
    )
}
