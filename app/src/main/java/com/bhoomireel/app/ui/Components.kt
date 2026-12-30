package com.bhoomireel.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.data.LatLng
import com.bhoomireel.app.data.Listing
import com.bhoomireel.app.data.areaText
import com.bhoomireel.app.data.landCheck
import com.bhoomireel.app.data.priceText
import com.bhoomireel.app.data.toLocalMetres

@Composable
fun BackBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
        },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
fun EmptyState(title: String, detail: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) Button(onClick = onAction, Modifier.padding(top = 8.dp)) { Text(action) }
    }
}

@Composable
fun Tag(text: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Text(
        text,
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (strong) colors.primaryContainer else colors.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        color = if (strong) colors.onPrimaryContainer else colors.onSurfaceVariant,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** The plot's true outline, north up. */
@Composable
fun PlotOutline(points: List<LatLng>, modifier: Modifier = Modifier, line: Color = Marker) {
    Canvas(modifier) {
        val p = toLocalMetres(points)
        if (p.size < 2) return@Canvas
        val minX = p.minOf { it.first }
        val maxX = p.maxOf { it.first }
        val minY = p.minOf { it.second }
        val maxY = p.maxOf { it.second }
        val pad = 8.dp.toPx()
        val scale = minOf(
            (size.width - 2 * pad) / (maxX - minX).coerceAtLeast(0.1),
            (size.height - 2 * pad) / (maxY - minY).coerceAtLeast(0.1),
        )
        val spots = p.map { (x, y) ->
            Offset(
                (size.width / 2 + (x - (minX + maxX) / 2) * scale).toFloat(),
                (size.height / 2 - (y - (minY + maxY) / 2) * scale).toFloat(),
            )
        }
        val path = Path().apply {
            moveTo(spots[0].x, spots[0].y)
            spots.drop(1).forEach { lineTo(it.x, it.y) }
            if (spots.size > 2) close()
        }
        drawPath(path, line.copy(alpha = 0.14f))
        drawPath(path, line, style = Stroke(2.5.dp.toPx()))
        spots.forEach { drawCircle(line, 4.dp.toPx(), it) }
    }
}

@Composable
fun ListingRow(listing: Listing, onClick: () -> Unit, modifier: Modifier = Modifier, extra: String? = null) {
    Surface(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 84.dp, height = 104.dp).clip(MaterialTheme.shapes.medium)) {
                if (listing.videoPath == null) SampleScene(listing.kind, listing.id.hashCode(), false, Modifier.fillMaxSize())
                else VideoStill(listing.videoPath, Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(listing.priceText(), style = MaterialTheme.typography.titleLarge)
                Text(listing.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                Text(
                    listOfNotNull("${listing.place}, ${listing.city}", extra).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val check = landCheck(listing)
                Text(
                    "${listing.areaText()} · Check ${check.ready}/${check.total}",
                    style = Measure, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A text field that only accepts numbers. */
@Composable
fun NumberField(
    label: String, value: String, onChange: (String) -> Unit,
    modifier: Modifier = Modifier, decimals: Boolean = false, hint: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { typed ->
            val clean = typed.filter { it.isDigit() || (decimals && it == '.') }.take(12)
            if (clean.count { it == '.' } <= 1) onChange(clean)
        },
        label = { Text(label) },
        supportingText = hint?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun WordsField(
    label: String, value: String, onChange: (String) -> Unit,
    modifier: Modifier = Modifier, lines: Int = 1, limit: Int = 80,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(limit)) },
        label = { Text(label) },
        singleLine = lines == 1,
        minLines = lines,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun FactRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium, textAlign = TextAlign.End)
    }
}

val ScreenPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)
