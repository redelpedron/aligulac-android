package app.aligulacandroid.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.aligulacandroid.R

/** Opens the system share sheet for an aligulac.com address, with [title] as the subject. */
fun shareLink(context: Context, title: String, url: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, url)
    }
    try {
        context.startActivity(Intent.createChooser(send, null))
    } catch (_: ActivityNotFoundException) {
        // Nothing on the device can share text; there is nothing useful to do.
    }
}

/** Top bar share action; disabled until the page knows what it's sharing. */
@Composable
fun ShareButton(title: String?, url: String?) {
    val context = LocalContext.current
    IconButton(
        onClick = { if (title != null && url != null) shareLink(context, title, url) },
        enabled = title != null && url != null,
    ) {
        Icon(painterResource(R.drawable.ic_share), contentDescription = stringResource(R.string.share))
    }
}
