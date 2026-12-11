package app.aligulacandroid.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aligulacandroid.R
import app.aligulacandroid.ui.model.PlayerMatchUi
import app.aligulacandroid.ui.model.ResultMatchUi
import app.aligulacandroid.ui.theme.AligulacAndroidTheme

/** A match from one player's side: score coloured win/loss, then opponent, event and date. */
@Composable
fun PlayerMatchRow(match: PlayerMatchUi, onClick: () -> Unit) {
    val extras = AligulacAndroidTheme.extras
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${match.ownScore}–${match.opponentScore}",
            style = MaterialTheme.typography.titleMedium,
            color = if (match.won) extras.win else extras.loss,
            modifier = Modifier.width(48.dp),
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.versus) + " ", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RaceBadge(match.opponentRace, width = 16.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = listOfNotNull(match.opponentFlag, match.opponentTag).joinToString(" "),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            match.event?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(match.date, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = stringResource(if (match.offline) R.string.match_offline else R.string.match_online),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A match seen neutrally: player A on the left, B on the right, the winner in bold.
 * [showEvent] adds the event name underneath, for lists that aren't grouped by event.
 */
@Composable
fun ResultMatchRow(match: ResultMatchUi, onClick: () -> Unit, showEvent: Boolean = false) {
    val aWon = match.scoreA > match.scoreB
    val bWon = match.scoreB > match.scoreA
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = listOfNotNull(match.aFlag, match.aTag).joinToString(" "),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (aWon) FontWeight.Bold else FontWeight.Normal,
                color = if (bWon) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            RaceBadge(match.aRace, width = 16.dp)
            Text(
                text = "${match.scoreA} – ${match.scoreB}",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(64.dp),
            )
            RaceBadge(match.bRace, width = 16.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = listOfNotNull(match.bFlag, match.bTag).joinToString(" "),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (bWon) FontWeight.Bold else FontWeight.Normal,
                color = if (aWon) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (showEvent) {
            Text(
                text = listOfNotNull(match.date, match.event).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
