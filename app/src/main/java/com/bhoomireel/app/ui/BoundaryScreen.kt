package com.bhoomireel.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.data.Boundary
import com.bhoomireel.app.data.BoundarySource
import com.bhoomireel.app.data.Draft
import com.bhoomireel.app.data.LatLng
import com.bhoomireel.app.data.areaErrorSqM
import com.bhoomireel.app.data.areaText
import com.bhoomireel.app.data.centreOf
import com.bhoomireel.app.data.crossesItself
import com.bhoomireel.app.data.polygonAreaSqM
import org.osmdroid.views.overlay.Overlay

/** One marked corner. [accuracyM] is null when it was tapped on the map. */
private data class Corner(val at: LatLng, val accuracyM: Double?)

private const val GOOD_ENOUGH_M = 12.0

/**
 * Marks where a property is. For land the owner walks to each corner and drops a marker there,
 * and the app works out the plot's real size.
 */
@Composable
fun BoundaryScreen(draft: Draft, onDone: (LatLng, Boundary?) -> Unit, onBack: () -> Unit) {
    val land = draft.kind.isLand
    var walking by rememberSaveable { mutableStateOf(land) }
    val location = rememberLiveLocation(needsPrecise = true)
    val fix = location.fix
    val corners = remember {
        val old = draft.boundary
        mutableStateListOf<Corner>().apply {
            if (old != null && land) {
                addAll(old.points.map { Corner(it, if (old.source == BoundarySource.WALKED) old.accuracyM else null) })
            } else draft.at?.let { add(Corner(it, null)) }
        }
    }
    val points = corners.map { it.at }

    var centre by remember { mutableStateOf(if (points.isNotEmpty()) centreOf(points) else LatLng(17.385, 78.4867)) }
    var zoom by remember { mutableStateOf(if (points.isNotEmpty()) 18.0 else 10.0) }
    LaunchedEffect(fix != null) { if (fix != null && corners.isEmpty()) { centre = fix.at; zoom = 19.0 } }

    fun mark(corner: Corner) {
        if (!land) corners.clear()
        corners.add(corner)
    }

    val area = polygonAreaSqM(points)
    val crossed = crossesItself(points)
    val walked = corners.isNotEmpty() && corners.all { it.accuracyM != null }
    val accuracy = if (walked) corners.mapNotNull { it.accuracyM }.average() else 0.0

    Column(Modifier.fillMaxSize()) {
        BackBar(if (land) "Mark the boundary" else "Mark the location", onBack)
        OsmMap(
            Modifier.weight(1f).fillMaxWidth(), centre, zoom,
            contentKey = Triple(points, fix?.at, walking),
        ) { map ->
            buildList<Overlay> {
                add(tapOverlay { if (!walking) mark(Corner(it, null)) })
                if (points.size >= 3) add(boundaryOverlay(points))
                points.forEachIndexed { i, p -> add(dotMarker(map, p, Marker.toArgb(), "Corner ${i + 1}")) }
                fix?.let { add(dotMarker(map, it.at, Blueprint.toArgb(), "You are here")) }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(walking, { walking = true }, { Text(if (land) "Walk it with GPS" else "Use GPS") })
                    FilterChip(!walking, { walking = false }, { Text("Tap on the map") })
                }
                when {
                    crossed -> Text("Two sides cross. Undo, then mark the corners in order around the edge.", color = MaterialTheme.colorScheme.error)
                    points.size >= 3 -> {
                        Text(areaText(area, draft.unit), style = MaterialTheme.typography.headlineSmall)
                        val error = areaErrorSqM(points, accuracy)
                        Text(
                            "${points.size} corners" + if (error > 0) ", GPS error about ± ${areaText(error, draft.unit)}" else ", drawn on the map",
                            style = Measure,
                        )
                    }
                    !land -> Text(if (points.isEmpty()) "Stand at the property and mark it, or tap it on the map." else "Location marked.")
                    points.isEmpty() -> Text("Go to the first corner of the plot and mark it. Then walk the edge in order, marking each corner.")
                    else -> Text("${points.size} marked. Go on to the next corner. You need at least three.")
                }
                if (walking) {
                    if (fix == null) {
                        Button(onClick = location.start, Modifier.fillMaxWidth(), enabled = !location.running) {
                            Text(if (location.running) "Finding GPS… stay in the open" else "Turn on GPS")
                        }
                    } else {
                        val good = fix.accuracyM <= GOOD_ENOUGH_M
                        Text(
                            "GPS accuracy ${Math.round(fix.accuracyM)} m" + if (good) "" else ". Wait in the open until it is ${GOOD_ENOUGH_M.toInt()} m or better.",
                            style = Measure,
                        )
                        Button(onClick = { mark(Corner(fix.at, fix.accuracyM)) }, Modifier.fillMaxWidth(), enabled = good) {
                            Text(if (land) "Mark corner ${corners.size + 1} here" else "Mark this spot")
                        }
                    }
                    location.problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { corners.removeAt(corners.lastIndex) },
                        Modifier.weight(1f), enabled = corners.isNotEmpty(),
                    ) { Text("Undo") }
                    val complete = if (land) points.size == 1 || (points.size >= 3 && !crossed) else points.size == 1
                    Button(
                        onClick = {
                            val boundary = if (land && points.size >= 3) {
                                Boundary(points, if (walked) BoundarySource.WALKED else BoundarySource.DRAWN, accuracy)
                            } else null
                            onDone(centreOf(points), boundary)
                        },
                        Modifier.weight(1f), enabled = complete,
                    ) { Text(if (land && points.size == 1) "Save as a pin" else "Save") }
                }
            }
        }
    }
}
