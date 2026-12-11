package app.aligulacandroid.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aligulacandroid.R
import app.aligulacandroid.domain.Display
import app.aligulacandroid.ui.theme.AligulacAndroidTheme

/**
 * Aligulac's own race icon (17×15 px), scaled with nearest-neighbour so the pixel art stays sharp.
 * Race switchers ("S") and unknown races, which have no icon, get a letter instead.
 */
@Composable
fun RaceBadge(race: String, modifier: Modifier = Modifier, width: Dp = 20.dp) {
    val icon = when (race) {
        "P" -> R.drawable.race_p
        "T" -> R.drawable.race_t
        "Z" -> R.drawable.race_z
        "R" -> R.drawable.race_r
        else -> null
    }
    val height = width * 15f / 17f
    val raceLabel = raceName(race)
    Box(
        modifier = modifier
            .background(AligulacAndroidTheme.extras.raceBadgeTile, RoundedCornerShape(4.dp))
            .padding(2.dp)
            .semantics { contentDescription = raceLabel },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            // The ImageBitmap overload is the one that takes a FilterQuality.
            Image(
                bitmap = ImageBitmap.imageResource(icon),
                contentDescription = null,
                filterQuality = FilterQuality.None,
                modifier = Modifier.size(width, height),
            )
        } else {
            Box(Modifier.size(width, height), contentAlignment = Alignment.Center) {
                Text(
                    text = race.take(1),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Explicit "next page" control for lists the server pages by cursor or offset. */
@Composable
fun LoadMoreButton(loading: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator()
        } else {
            OutlinedButton(onClick = onClick) { Text(stringResource(R.string.load_more)) }
        }
    }
}

/** Rating change coloured win/loss/neutral; always signed, so colour isn't the only cue. */
@Composable
fun RatingDiffText(diff: Int, modifier: Modifier = Modifier) {
    val extras = AligulacAndroidTheme.extras
    Text(
        text = Display.signed(diff),
        color = when {
            diff > 0 -> extras.win
            diff < 0 -> extras.loss
            else -> extras.neutral
        },
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier,
    )
}

/** The race's name in the current language; races are game terms, translated like the rest of the UI. */
@Composable
fun raceName(race: String): String = when (race) {
    "P" -> stringResource(R.string.race_protoss)
    "T" -> stringResource(R.string.race_terran)
    "Z" -> stringResource(R.string.race_zerg)
    "R" -> stringResource(R.string.race_random)
    "S" -> stringResource(R.string.race_switcher)
    else -> race
}
