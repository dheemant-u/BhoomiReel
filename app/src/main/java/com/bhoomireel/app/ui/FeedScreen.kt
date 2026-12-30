package com.bhoomireel.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.AppViewModel
import com.bhoomireel.app.data.AppState
import com.bhoomireel.app.data.BoundarySource
import com.bhoomireel.app.data.Deal
import com.bhoomireel.app.data.Listing
import com.bhoomireel.app.data.areaText
import com.bhoomireel.app.data.landCheck
import com.bhoomireel.app.data.priceText

private enum class FeedFilter(val label: String) { ALL("All"), LAND("Land"), HOMES("Homes"), RENT("Rent") }

@Composable
fun FeedScreen(state: AppState, vm: AppViewModel, open: (String) -> Unit) {
    var filterName by rememberSaveable { mutableStateOf(FeedFilter.ALL.name) }
    val filter = FeedFilter.valueOf(filterName)
    val listings = state.browsable.filter {
        when (filter) {
            FeedFilter.ALL -> true
            FeedFilter.LAND -> it.kind.isLand
            FeedFilter.HOMES -> it.beds > 0
            FeedFilter.RENT -> it.deal == Deal.RENT
        }
    }
    val pager = rememberPagerState { listings.size }
    LaunchedEffect(filterName) { if (listings.isNotEmpty()) pager.scrollToPage(0) }

    Box(Modifier.fillMaxSize().background(Night)) {
        if (listings.isEmpty()) {
            Text(
                "No videos here yet. Try another filter.",
                Modifier.align(Alignment.Center).padding(32.dp), color = Color.White,
            )
        }
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize(), key = { listings.getOrNull(it)?.id ?: it }) { page ->
            val listing = listings.getOrNull(page)
            if (listing != null) {
                val active = pager.settledPage == page
                LaunchedEffect(active, listing.id) { if (active) vm.viewed(listing.id) }
                FeedPage(listing, listing.id in state.saved, active, vm, open)
            }
        }
        Row(
            Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FeedFilter.entries.forEach { option ->
                    val chosen = option == filter
                    Text(
                        option.label,
                        Modifier
                            .clip(CircleShape)
                            .background(if (chosen) Color.White else Color.Black.copy(alpha = 0.45f))
                            .clickable(role = Role.Tab) { filterName = option.name }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        color = if (chosen) Night else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Box(
                Modifier.padding(start = 8.dp).size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                    .clickable(role = Role.Button) { open("search") },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Search, contentDescription = "Search", tint = Color.White) }
        }
    }
}

@Composable
private fun FeedPage(listing: Listing, saved: Boolean, active: Boolean, vm: AppViewModel, open: (String) -> Unit) {
    val context = LocalContext.current
    var sheet by rememberSaveable(listing.id) { mutableStateOf("") }
    Box(Modifier.fillMaxSize()) {
        Walkthrough(listing, active, Modifier.fillMaxSize())
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))),
            ).padding(top = 72.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Bottom) {
                Column(
                    Modifier.weight(1f).clickable(onClickLabel = "Open property") { open("listing/${listing.id}") },
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (listing.sample) Text(
                        "Sample property, drawn scene",
                        color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium,
                    )
                    Text(listing.priceText(), color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        listing.title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text("${listing.place}, ${listing.city}", color = Color.White.copy(alpha = 0.9f))
                    Text(
                        listOfNotNull(listing.areaText(), if (listing.beds > 0) "${listing.beds} BHK" else null).joinToString(" · "),
                        color = Color.White, style = Measure,
                    )
                    CheckPill(listing)
                }
                Column(
                    Modifier.padding(start = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RailButton(if (saved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, if (saved) "Saved" else "Save") {
                        vm.toggleSaved(listing.id)
                    }
                    if (!listing.isMine) {
                        RailButton(Icons.Filled.MailOutline, "Chat") { open("chat/" + vm.openThread(listing)) }
                        RailButton(Icons.Filled.DateRange, "Visit") { sheet = "visit" }
                        RailButton(Icons.AutoMirrored.Filled.Send, if (listing.deal == Deal.RENT) "Apply" else "Offer") { sheet = "offer" }
                    }
                    RailButton(Icons.Filled.Share, "Share") { shareListing(context, listing) }
                }
            }
        }
    }
    if (sheet == "offer") OfferSheet(listing, vm) { sheet = "" }
    if (sheet == "visit") VisitSheet(listing, vm) { sheet = "" }
}

@Composable
private fun CheckPill(listing: Listing) {
    val check = landCheck(listing)
    val walked = listing.boundary?.source == BoundarySource.WALKED
    Text(
        "Land Check ${check.ready} of ${check.total}" + if (walked) " · boundary walked" else "",
        Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 5.dp),
        color = Blueprint, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun RailButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(4.dp).widthIn(min = 52.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.42f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = Color.White)
        }
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}
