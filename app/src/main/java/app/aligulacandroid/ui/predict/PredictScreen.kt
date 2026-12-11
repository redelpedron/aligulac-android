package app.aligulacandroid.ui.predict

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aligulacandroid.R
import app.aligulacandroid.data.settings.ThemeMode
import app.aligulacandroid.domain.Display
import app.aligulacandroid.ui.CalendarButton
import app.aligulacandroid.ui.OverflowMenu
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.picker.PickedPlayer
import app.aligulacandroid.ui.text.asString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PredictScreen(
    viewModel: PredictViewModel,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onPickPlayer: (slot: Int) -> Unit,
    onOpenHeadToHead: (Int, Int) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenCalendar: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val size = state.slots.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tab_predict)) },
                actions = {
                    CalendarButton(onClick = onOpenCalendar)
                    OverflowMenu(mode = themeMode, onToggleTheme = onToggleTheme, onOpenAbout = onOpenAbout)
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        LazyColumn(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            item(key = "modes") {
                ChipRow {
                    PredictMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.mode == mode,
                            onClick = { viewModel.selectMode(mode) },
                            label = { Text(stringResource(mode.label)) },
                        )
                    }
                }
            }
            if (state.mode != PredictMode.MATCH) {
                item(key = "bo") {
                    ChipRow {
                        PredictViewModel.BEST_OF.forEach { bo ->
                            FilterChip(
                                selected = state.bestOf == bo,
                                onClick = { viewModel.selectBestOf(bo) },
                                label = { Text(stringResource(R.string.best_of, bo)) },
                            )
                        }
                    }
                }
            }
            if (state.mode.canGrow(size) || state.mode.canShrink(size)) {
                item(key = "size") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (state.mode == PredictMode.PROLEAGUE) {
                                stringResource(R.string.predict_team_size, size / 2)
                            } else {
                                pluralStringResource(R.plurals.player_count, size, size)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::shrink, enabled = state.mode.canShrink(size)) { Text(stringResource(R.string.predict_fewer)) }
                        TextButton(onClick = viewModel::grow, enabled = state.mode.canGrow(size)) { Text(stringResource(R.string.predict_more)) }
                    }
                }
            }
            itemsIndexed(state.slots, key = { i, _ -> "slot-$i" }) { index, player ->
                SlotRow(
                    label = state.mode.slotLabel(index, size).asString(),
                    player = player,
                    onPick = {
                        viewModel.requestPick(index)
                        onPickPlayer(index)
                    },
                    onClear = { viewModel.clearSlot(index) },
                )
            }
            item(key = "action") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.mode == PredictMode.MATCH) {
                        Button(
                            onClick = { onOpenHeadToHead(state.slots[0]!!.id, state.slots[1]!!.id) },
                            enabled = state.complete,
                        ) { Text(stringResource(R.string.predict_open_head_to_head)) }
                    } else {
                        Button(onClick = viewModel::predict, enabled = state.complete && !state.predicting) {
                            Text(stringResource(R.string.predict_action))
                        }
                    }
                }
            }
            item(key = "result") {
                when {
                    state.predicting -> Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                    state.error != null -> Text(
                        text = state.error!!.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                    state.result != null -> ResultCards(
                        result = state.result!!,
                        bestOf = state.bestOf,
                        onSetResult = viewModel::setResult,
                    )
                    !state.complete -> Text(
                        text = stringResource(R.string.predict_fill_every_slot),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun SlotRow(label: String, player: PickedPlayer?, onPick: () -> Unit, onClear: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPick)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(88.dp),
        )
        if (player != null) {
            RaceBadge(player.race)
            Spacer(Modifier.width(10.dp))
            Text(
                text = listOfNotNull(Display.flag(player.country), player.tag).joinToString(" "),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClear) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.predict_remove_slot, label))
            }
        } else {
            Text(
                text = stringResource(R.string.predict_choose_player),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ResultCards(result: GroupPredictionUi, bestOf: Int, onSetResult: (String, Pair<Int, Int>?) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        result.teamOdds?.let { odds ->
            ResultCard(stringResource(R.string.predict_series)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat(stringResource(R.string.predict_team_a), odds.teamA)
                    odds.draw?.let { Stat(stringResource(R.string.predict_draw), it) }
                    Stat(stringResource(R.string.predict_team_b), odds.teamB)
                }
            }
        }
        if (result.rows.isNotEmpty()) {
            ResultCard(stringResource(R.string.predict_finishing_chances)) { PlacementTable(result) }
        }
        if (result.likely.isNotEmpty()) {
            ResultCard(stringResource(R.string.predict_most_likely)) {
                result.likely.forEachIndexed { index, match ->
                    // Label each stage once, not on every match in it.
                    if (index == 0 || result.likely[index - 1].stage != match.stage) {
                        Text(
                            text = match.stage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                        RaceBadge(match.aRace, width = 14.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = match.aTag,
                            fontWeight = if (match.scoreA > match.scoreB) FontWeight.Bold else FontWeight.Normal,
                        )
                        Text("  ${match.scoreA}–${match.scoreB}  ", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = match.bTag,
                            fontWeight = if (match.scoreB > match.scoreA) FontWeight.Bold else FontWeight.Normal,
                        )
                        Spacer(Modifier.width(6.dp))
                        RaceBadge(match.bRace, width = 14.dp)
                    }
                }
            }
        }
        if (result.openMatches.isNotEmpty()) {
            ResultCard(stringResource(R.string.predict_enter_results)) {
                Text(
                    text = stringResource(R.string.predict_enter_results_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                result.openMatches.forEachIndexed { index, match ->
                    if (index == 0 || result.openMatches[index - 1].stage != match.stage) {
                        Text(
                            text = match.stage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    ResultEntry(match, bestOf, onSetResult)
                }
                result.rejected.forEach {
                    Text(it.asString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** "Serral vs Maru" plus one chip per possible final score; tapping the selected chip clears it. */
@Composable
private fun ResultEntry(match: OpenMatchUi, bestOf: Int, onSetResult: (String, Pair<Int, Int>?) -> Unit) {
    val entered = match.entered?.let { it.scoreA to it.scoreB }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        RaceBadge(match.aRace, width = 14.dp)
        Spacer(Modifier.width(6.dp))
        Text(match.aTag, style = MaterialTheme.typography.bodyMedium)
        Text("  " + stringResource(R.string.versus) + "  ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(match.bTag, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(6.dp))
        RaceBadge(match.bRace, width = 14.dp)
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        possibleScores(bestOf).forEach { score ->
            val selected = entered == score
            FilterChip(
                selected = selected,
                onClick = { onSetResult(match.id, if (selected) null else score) },
                label = { Text("${score.first}–${score.second}") },
            )
        }
    }
}

/** Players down the side, finishing positions across; scrolls sideways for big fields. */
@Composable
private fun PlacementTable(result: GroupPredictionUi) {
    val nameWidth = 112.dp
    val cellWidth = 60.dp
    Column(Modifier.horizontalScroll(rememberScrollState())) {
        Row {
            Spacer(Modifier.width(nameWidth))
            result.columns.forEach {
                Text(
                    text = it.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(cellWidth),
                )
            }
        }
        result.rows.forEach { row ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Row(Modifier.width(nameWidth), verticalAlignment = Alignment.CenterVertically) {
                    RaceBadge(row.race, width = 14.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(row.tag, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                }
                row.probabilities.forEachIndexed { i, p ->
                    Text(
                        text = p,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(cellWidth),
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}
