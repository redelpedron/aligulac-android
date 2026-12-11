package app.aligulacandroid.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.aligulacandroid.R

@Composable
fun FavouriteButton(isFavourite: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle, enabled = enabled) {
        Icon(
            painter = painterResource(if (isFavourite) R.drawable.ic_star else R.drawable.ic_star_outline),
            contentDescription = stringResource(if (isFavourite) R.string.remove_from_favourites else R.string.add_to_favourites),
            tint = if (isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
