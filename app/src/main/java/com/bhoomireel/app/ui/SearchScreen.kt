package com.bhoomireel.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.AppViewModel
import com.bhoomireel.app.data.AppState
import com.bhoomireel.app.data.Listing
import com.bhoomireel.app.data.areaText
import com.bhoomireel.app.data.landCheck
import com.bhoomireel.app.data.priceText
import com.bhoomireel.app.data.search

private val examples = listOf(
    "Land with water near a main road",
    "2 BHK for rent near a school",
    "Plot in Hyderabad under 50 lakh",
)

@Composable
fun SearchScreen(state: AppState, open: (String) -> Unit, onBack: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val result = remember(text, state.listings, state.hidden) { search(text, state.browsable) }
    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar("Search", onBack)
        OutlinedTextField(
            text, { text = it.take(200) },
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Say what you want in your own words") },
            singleLine = true,
            trailingIcon = {
                if (text.isNotEmpty()) IconButton(onClick = { text = "" }) { Icon(Icons.Filled.Clear, contentDescription = "Clear") }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        )
        LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                if (text.isBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        examples.forEach { example -> OutlinedButton(onClick = { text = example }) { Text(example) } }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (result.understood.isNotEmpty()) FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) { result.understood.forEach { Tag(it, strong = true) } }
                        if (result.ignored.isNotEmpty()) Text(
                            "Not used: ${result.ignored.joinToString(", ")}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (result.listings.isEmpty()) item {
                EmptyState("Nothing matches yet", "Remove a detail, such as the price or the place, to see more.")
            }
            items(result.listings, key = { it.id }) { l -> ListingRow(l, { open("listing/${l.id}") }) }
        }
    }
}

@Composable
fun SavedScreen(state: AppState, vm: AppViewModel, open: (String) -> Unit, onBack: () -> Unit) {
    val saved = state.listings.filter { it.id in state.saved }
    var chosen by rememberSaveable { mutableStateOf(listOf<String>()) }
    val compared = saved.filter { it.id in chosen }
    Column(Modifier.fillMaxSize()) {
        BackBar("Saved", onBack)
        if (saved.isEmpty()) {
            EmptyState("No saved properties", "Tap Save on a video to keep it here and compare it with others.", "Watch videos") { open("feed") }
            return@Column
        }
        LazyColumn(contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                if (compared.size < 2) Text("Tick two or three to compare them.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Panel { Comparison(compared) }
            }
            items(saved, key = { it.id }) { l ->
                androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(l.id in chosen, { ticked ->
                        if (!ticked) chosen = chosen - l.id
                        else if (compared.size < 3) chosen = chosen + l.id
                        else vm.notice("You can compare three at a time")
                    })
                    ListingRow(l, { open("listing/${l.id}") })
                }
            }
        }
    }
}

@Composable
private fun Comparison(listings: List<Listing>) {
    val rows: List<Pair<String, (Listing) -> String>> = listOf(
        "Property" to { l: Listing -> l.title },
        "Price" to { l: Listing -> l.priceText() },
        "Size" to { l: Listing -> l.areaText() },
        "Price per sq ft" to { l: Listing -> "₹" + com.bhoomireel.app.data.groupIndian(Math.round(l.price / (l.areaSqM / 0.09290304))) },
        "Land Check" to { l: Listing -> landCheck(l).let { "${it.ready} of ${it.total}" } },
        "Place" to { l: Listing -> "${l.place}, ${l.city}" },
    )
    rows.forEach { (label, read) ->
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listings.forEach { Text(read(it), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
