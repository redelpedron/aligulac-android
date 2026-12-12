package app.aligulacandroid.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import app.aligulacandroid.R
import app.aligulacandroid.domain.Display
import java.util.Locale

/** A country's name in the app's current language, or the code itself when the platform has none. */
fun countryName(code: String): String =
    runCatching { Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.getDefault()) }
        .getOrNull()
        ?.ifBlank { null }
        ?: code

/**
 * Every ISO country, named in the current language and filterable by typing. The list is the
 * platform's own, so choosing a country costs no request.
 */
@Composable
fun CountryPickerDialog(onPick: (String?) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val countries = remember {
        Locale.getISOCountries().map { it to countryName(it) }.sortedBy { it.second }
    }
    val shown = countries.filter { (code, name) ->
        query.isBlank() || name.contains(query.trim(), ignoreCase = true) || code.equals(query.trim(), ignoreCase = true)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.country)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.country_search_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 360.dp).padding(top = 8.dp)) {
                    item(key = "all") {
                        Text(
                            text = stringResource(R.string.country_all),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(null) }
                                .padding(vertical = 12.dp),
                        )
                    }
                    items(shown, key = { it.first }) { (code, name) ->
                        Text(
                            text = listOfNotNull(Display.flag(code), name).joinToString(" "),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(code) }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
