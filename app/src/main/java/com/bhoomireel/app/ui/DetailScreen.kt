package com.bhoomireel.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.AppViewModel
import com.bhoomireel.app.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(id: String, state: AppState, vm: AppViewModel, open: (String) -> Unit, onBack: () -> Unit) {
    val listing = state.listing(id)
    if (listing == null) {
        Column { BackBar("Property", onBack); EmptyState("This property is gone", "The seller has removed it.") }
        return
    }
    val context = LocalContext.current
    var sheet by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(id) { vm.viewed(id) }

    Column(Modifier.fillMaxSize()) {
        BackBar("${listing.place}, ${listing.city}", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Walkthrough(listing, true, Modifier.fillMaxWidth().aspectRatio(0.95f).clip(MaterialTheme.shapes.large))
            Text(listing.priceText(), style = MaterialTheme.typography.headlineMedium)
            Text(listing.title, style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(listing.deal.label, strong = true)
                Tag(listing.kind.label, strong = true)
                if (listing.status != ListingStatus.LIVE) Tag(listing.status.label)
                Tag(listing.areaText())
                if (listing.beds > 0) Tag("${listing.beds} BHK")
                listing.features.forEach { Tag(it.label) }
            }
            if (listing.description.isNotBlank()) Text(listing.description)

            SectionTitle("Land Check")
            LandCheckPanel(listing) {
                val thread = vm.openThread(listing)
                vm.send(thread, gapsMessage(listing))
                open("chat/$thread")
            }
            listing.boundary?.let {
                SectionTitle("Boundary")
                BoundaryPanel(it, listing)
            }

            SectionTitle("Location")
            OsmMap(
                Modifier.fillMaxWidth().height(220.dp).clip(MaterialTheme.shapes.large),
                centre = listing.at, zoom = if (listing.boundary != null) 17.0 else 15.0,
                interactive = false, contentKey = listing.id,
            ) { map -> listingOverlays(map, listOf(listing)) {} }
            OutlinedButton(onClick = { open("map?focus=${listing.id}") }, Modifier.fillMaxWidth()) { Text("Open the full map") }
            NearbyPanel(listing)

            if (listing.deal == Deal.SALE) {
                SectionTitle("True cost")
                CostPanel(listing.price)
            }

            SectionTitle(if (listing.isMine) "Your listing" else "Listed by")
            Panel {
                Text(listing.ownerName, style = MaterialTheme.typography.titleMedium)
                Text(
                    listing.ownerRole.label + if (listing.sample) " · sample, not a real person" else "",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!listing.isMine) Row {
                    TextButton(onClick = { callOwner(context, listing, vm) }) { Text("Call") }
                    TextButton(onClick = { shareListing(context, listing) }) { Text("Share") }
                    TextButton(onClick = { vm.hide(listing.id); onBack() }) { Text("Hide this property") }
                }
            }
        }
        if (!listing.isMine) Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { open("chat/" + vm.openThread(listing)) }, Modifier.weight(1f)) { Text("Chat") }
                FilledTonalButton(onClick = { sheet = "visit" }, Modifier.weight(1f)) { Text("Visit") }
                Button(onClick = { sheet = "offer" }, Modifier.weight(1f)) {
                    Text(if (listing.deal == Deal.RENT) "Apply" else "Offer")
                }
            }
        }
    }
    if (sheet == "offer") OfferSheet(listing, vm) { sheet = "" }
    if (sheet == "visit") VisitSheet(listing, vm) { sheet = "" }
}

@Composable
private fun LandCheckPanel(listing: Listing, onAsk: () -> Unit) {
    val check = landCheck(listing)
    val colors = MaterialTheme.colorScheme
    Panel {
        Text("${check.ready} of ${check.total} ready to show", style = MaterialTheme.typography.titleMedium)
        check.items.forEach { item ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    when (item.status) {
                        DocStatus.READY -> Icons.Filled.CheckCircle
                        DocStatus.MISSING -> Icons.Filled.Close
                        DocStatus.NOT_STATED -> Icons.Filled.Info
                    },
                    contentDescription = null,
                    tint = when (item.status) {
                        DocStatus.READY -> colors.primary
                        DocStatus.MISSING -> colors.error
                        DocStatus.NOT_STATED -> colors.outline
                    },
                )
                Column {
                    Text(item.label, fontWeight = FontWeight.Medium)
                    Text(
                        if (item.status == DocStatus.READY) item.why else "${item.status.label}. ${item.why}",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    )
                }
            }
        }
        Text(
            "This is what the seller says. The app has not checked any document. Ask a property lawyer before you pay.",
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
        )
        if (!listing.isMine && check.gaps.isNotEmpty()) {
            Button(onClick = onAsk, Modifier.fillMaxWidth()) { Text("Ask for the ${check.gaps.size} missing") }
        }
    }
}

@Composable
fun BoundaryPanel(boundary: Boundary, listing: Listing) {
    val check = checkArea(boundary, listing.areaSqM)
    val percent = trimNumber(kotlin.math.abs(check.differencePercent))
    Panel {
        PlotOutline(boundary.points, Modifier.fillMaxWidth().height(180.dp))
        Text(
            when (check.verdict) {
                AreaVerdict.MATCHES -> "Matches the advertised size"
                AreaVerdict.SMALLER -> "Measures $percent% smaller than advertised"
                AreaVerdict.LARGER -> "Measures $percent% larger than advertised"
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (check.verdict == AreaVerdict.MATCHES) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
        )
        FactRow("Advertised", listing.areaText())
        FactRow("Measured", areaText(check.measuredSqM, listing.unit))
        if (check.errorSqM > 0) FactRow("GPS error, about", "± " + areaText(check.errorSqM, listing.unit))
        FactRow("Sides", sideLengthsM(boundary.points).joinToString(", ") { trimNumber(Math.round(it * 10) / 10.0) } + " m")
        FactRow("How it was made", boundary.source.label)
        Text(
            "A phone is not survey equipment. Use this to ask better questions, and get a licensed survey before you buy.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun NearbyPanel(listing: Listing) {
    val scope = rememberCoroutineScope()
    var places by remember(listing.id) { mutableStateOf<List<NearbyPlace>?>(null) }
    var loading by remember(listing.id) { mutableStateOf(false) }
    var failed by remember(listing.id) { mutableStateOf(false) }
    Panel {
        Text("What is nearby", style = MaterialTheme.typography.titleMedium)
        val found = places
        when {
            loading -> CircularProgressIndicator(Modifier.size(28.dp))
            found == null -> {
                if (failed) Text("Could not load nearby places. Check your internet and try again.")
                OutlinedButton(onClick = {
                    loading = true
                    failed = false
                    scope.launch {
                        try {
                            places = loadNearby(listing.at)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            failed = true
                        } finally {
                            loading = false
                        }
                    }
                }) { Text(if (failed) "Try again" else "Show schools, hospitals and transport") }
            }
            found.isEmpty() -> Text("The map has no named places within 4 km.")
            else -> {
                found.groupBy { it.group }.forEach { (group, items) ->
                    Text(group, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    items.forEach { FactRow(it.name, distanceText(it.metres)) }
                }
                Text(
                    "Straight-line distances. Places from OpenStreetMap contributors.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CostPanel(price: Long) {
    var stamp by rememberSaveable { mutableStateOf("6") }
    var registration by rememberSaveable { mutableStateOf("1") }
    var brokerage by rememberSaveable { mutableStateOf("0") }
    var other by rememberSaveable { mutableStateOf("0") }
    var down by rememberSaveable { mutableStateOf("25") }
    var rate by rememberSaveable { mutableStateOf("9") }
    var years by rememberSaveable { mutableStateOf("20") }
    fun number(text: String) = text.toDoubleOrNull() ?: 0.0
    val result = trueCost(
        CostInput(
            price, number(stamp), number(registration), number(brokerage), other.toLongOrNull() ?: 0,
            number(down), number(rate), (years.toIntOrNull() ?: 0).coerceIn(0, 40),
        ),
    )
    Panel {
        FactRow("Asking price", rupees(price))
        FactRow("Taxes and fees", rupees(result.extras))
        FactRow("Total to buy", rupees(result.total), strong = true)
        FactRow("Loan", rupees(result.loan))
        FactRow("Monthly payment", rupees(result.monthly), strong = true)
        Text(
            "These rates are examples. Stamp duty and registration differ by state, so enter yours.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Pairs({ NumberField("Stamp duty %", stamp, { stamp = it }, it, decimals = true) }, {
            NumberField("Registration %", registration, { registration = it }, it, decimals = true)
        })
        Pairs({ NumberField("Brokerage %", brokerage, { brokerage = it }, it, decimals = true) }, {
            NumberField("Other costs, ₹", other, { other = it }, it)
        })
        Pairs({ NumberField("Down payment %", down, { down = it }, it, decimals = true) }, {
            NumberField("Loan rate %", rate, { rate = it }, it, decimals = true)
        })
        NumberField("Loan years", years, { years = it })
    }
}

/** Two fields side by side. */
@Composable
fun Pairs(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f)) { left(Modifier) }
        Box(Modifier.weight(1f)) { right(Modifier) }
    }
}
