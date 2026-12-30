package com.bhoomireel.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.data.AppState
import com.bhoomireel.app.data.LatLng
import com.bhoomireel.app.data.distanceM
import com.bhoomireel.app.data.distanceText

private val southIndia = LatLng(14.3, 77.6)

@Composable
fun MapScreen(state: AppState, focusId: String?, open: (String) -> Unit) {
    val focus = focusId?.let { state.listing(it) }
    var selectedId by rememberSaveable { mutableStateOf(focus?.id) }
    var radiusKm by rememberSaveable { mutableStateOf(0) }
    val location = rememberLiveLocation(needsPrecise = false)
    val here = location.fix?.at

    var centre by remember { mutableStateOf(focus?.at ?: southIndia) }
    var zoom by remember { mutableStateOf(if (focus != null) 17.0 else 6.4) }
    // Move to the user once, then leave the map alone while they look around.
    LaunchedEffect(here != null, radiusKm) {
        if (here != null) {
            centre = here
            zoom = when (radiusKm) { 5 -> 12.5; 25 -> 10.3; 100 -> 8.3; else -> 12.5 }
        }
    }

    val shown = state.browsable.filter { l -> here == null || radiusKm == 0 || distanceM(here, l.at) <= radiusKm * 1000.0 }
    val visible = if (focus != null && shown.none { it.id == focus.id }) shown + focus else shown
    val selected = visible.firstOrNull { it.id == selectedId }

    Box(Modifier.fillMaxSize()) {
        OsmMap(
            Modifier.fillMaxSize(), centre, zoom,
            contentKey = listOf(visible.map { it.id to it.price }, selectedId, here),
        ) { map ->
            val me = here?.let { listOf(dotMarker(map, it, Blueprint.toArgb(), "You are here")) }.orEmpty()
            listOf(tapOverlay { selectedId = null }) + me + listingOverlays(map, visible, selectedId) { selectedId = it.id }
        }
        Column(Modifier.statusBarsPadding().fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    if (here == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (location.running) "Finding you…" else "${visible.size} properties on the map",
                                Modifier.weight(1f),
                            )
                            Button(onClick = location.start, enabled = !location.running) { Text("Near me") }
                        }
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "Any distance", 5 to "5 km", 25 to "25 km", 100 to "100 km").forEach { (km, label) ->
                                FilterChip(radiusKm == km, { radiusKm = km }, { Text(label) })
                            }
                        }
                        if (visible.isEmpty()) Text("Nothing within $radiusKm km. Try a larger distance.")
                    }
                    location.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        if (selected != null) ListingRow(
            selected, { open("listing/${selected.id}") },
            Modifier.align(Alignment.BottomCenter).padding(12.dp),
            extra = here?.let { distanceText(distanceM(it, selected.at)) + " away" },
        )
    }
}
