package app.aligulacandroid.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.aligulacandroid.R
import app.aligulacandroid.data.repository.AligulacRepository
import app.aligulacandroid.domain.Display
import app.aligulacandroid.domain.TeamRef
import app.aligulacandroid.domain.Transfer
import app.aligulacandroid.ui.components.BackTopBar
import app.aligulacandroid.ui.components.CenteredNote
import app.aligulacandroid.ui.components.CenteredProgress
import app.aligulacandroid.ui.components.RaceBadge
import app.aligulacandroid.ui.components.ShareButton
import app.aligulacandroid.ui.text.asString
import app.aligulacandroid.ui.theme.AligulacAndroidTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The latest roster changes, one request, cached like rosters. */
class TransfersViewModel(private val repository: AligulacRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(Loadable<List<Transfer>>(loading = true))
    val state: StateFlow<Loadable<List<Transfer>>> = mutableState.asStateFlow()

    init {
        load(force = false)
    }

    fun refresh() = load(force = true)

    private fun load(force: Boolean) {
        viewModelScope.launch {
            mutableState.update { it.copy(loading = true) }
            mutableState.value = mutableState.value.reload { repository.transfers(force) }
        }
    }
}

@Composable
fun TransfersScreen(
    viewModel: TransfersViewModel,
    onBack: () -> Unit,
    onOpenPlayer: (Int) -> Unit,
    onOpenTeam: (Int) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val transfers = state.data.orEmpty()
    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.transfers), onBack) {
                ShareButton(stringResource(R.string.transfers), "https://aligulac.com/transfers/")
            }
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.loading && transfers.isNotEmpty(),
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                state.error?.let { item(key = "error") { CenteredNote(it.asString(), isError = true) } }
                if (state.loading && transfers.isEmpty()) item(key = "loading") { CenteredProgress() }
                if (!state.loading && state.error == null && transfers.isEmpty()) {
                    item(key = "empty") { CenteredNote(stringResource(R.string.transfers_empty)) }
                }
                itemsIndexed(transfers, key = { i, t -> "$i-${t.player.id}" }) { _, transfer ->
                    TransferRow(transfer, onOpenPlayer, onOpenTeam)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun TransferRow(transfer: Transfer, onOpenPlayer: (Int) -> Unit, onOpenTeam: (Int) -> Unit) {
    val extras = AligulacAndroidTheme.extras
    Column(
        Modifier
            .fillMaxWidth()
            .clickable { onOpenPlayer(transfer.player.id) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RaceBadge(transfer.player.race, width = 16.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = listOfNotNull(Display.flag(transfer.player.country), transfer.player.tag).joinToString(" "),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            transfer.date?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        transfer.left.forEach { TeamLine(stringResource(R.string.transfer_left), it, extras.loss, onOpenTeam) }
        transfer.joined.forEach { TeamLine(stringResource(R.string.transfer_joined), it, extras.win, onOpenTeam) }
    }
}

@Composable
private fun TeamLine(label: String, team: TeamRef, color: androidx.compose.ui.graphics.Color, onOpenTeam: (Int) -> Unit) {
    Row(
        Modifier
            .clickable { onOpenTeam(team.id) }
            .padding(top = 4.dp, start = 24.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
        Spacer(Modifier.width(6.dp))
        Text(team.name.ifBlank { team.shortname.orEmpty() }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}
