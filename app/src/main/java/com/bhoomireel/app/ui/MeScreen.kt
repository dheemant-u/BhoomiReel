package com.bhoomireel.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.AppViewModel
import com.bhoomireel.app.R
import com.bhoomireel.app.data.*

@Composable
fun MeScreen(state: AppState, vm: AppViewModel, open: (String) -> Unit) {
    var name by remember { mutableStateOf(state.me.name) }
    var phone by remember { mutableStateOf(state.me.phone) }
    var role by remember { mutableStateOf(state.me.role) }
    var erasing by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painterResource(R.drawable.logo), contentDescription = null,
                Modifier.size(56.dp).clip(MaterialTheme.shapes.medium).background(Blueprint),
            )
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        }
        Button(onClick = { open("dashboard") }, Modifier.fillMaxWidth()) { Text("My listings and leads (${state.myListings.size})") }
        OutlinedButton(onClick = { open("saved") }, Modifier.fillMaxWidth()) { Text("Saved properties (${state.saved.size})") }

        SectionTitle("Your details")
        Text("Buyers see your name and phone number on what you post.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        WordsField("Name", name, { name = it }, limit = 40)
        OutlinedTextField(
            phone, { typed -> phone = typed.filter { it.isDigit() || it == '+' || it == ' ' }.take(16) },
            Modifier.fillMaxWidth(), label = { Text("Phone") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
        Choices(Role.entries, role, { it.label }) { role = it }
        Button(
            onClick = { vm.setProfile(Profile(name.trim(), phone.trim(), role)) },
            enabled = Profile(name.trim(), phone.trim(), role) != state.me,
        ) { Text("Save details") }

        SectionTitle("About this version")
        Text("This is a test version. Everything stays on this phone, and the sample properties and people are not real.")
        TextButton(onClick = { erasing = true }) { Text("Erase everything I added", color = MaterialTheme.colorScheme.error) }
    }
    if (erasing) Confirm(
        "Erase everything?", "Your details, listings, videos, chats and offers will be deleted from this phone. This cannot be undone.",
        "Erase", { erasing = false },
    ) {
        vm.eraseEverything()
        name = ""
        phone = ""
        role = Role.BUYER
    }
}

@Composable
private fun Confirm(title: String, detail: String, action: String, onClose: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(detail) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onClose() }) { Text(action, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

@Composable
fun DashboardScreen(state: AppState, vm: AppViewModel, open: (String) -> Unit, onBack: () -> Unit) {
    val mine = state.myListings
    var deleting by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        BackBar("My listings and leads", onBack)
        if (mine.isEmpty()) {
            EmptyState("Nothing posted yet", "Record a video, mark the plot and post it.", "Post a property") { open("post") }
            return@Column
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val ids = mine.map { it.id }.toSet()
            val offers = state.offers.filter { it.listingId in ids }
            val visits = state.visits.filter { it.listingId in ids }
            Panel {
                FactRow("Views", groupIndian(mine.sumOf { it.views }.toLong()), strong = true)
                FactRow("Saves", groupIndian(mine.sumOf { it.saves }.toLong()), strong = true)
                FactRow("Offers waiting for you", offers.count { it.status == OfferStatus.SENT }.toString(), strong = true)
                FactRow("Visits waiting for you", visits.count { it.status == VisitStatus.REQUESTED }.toString(), strong = true)
            }
            mine.forEach { listing ->
                val own = offers.filter { it.listingId == listing.id }.sortedByDescending { it.current }
                SectionTitle(listing.title)
                ListingRow(listing, { open("listing/${listing.id}") }, extra = listing.status.label)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (listing.status == ListingStatus.LIVE) {
                        TextButton(onClick = { vm.setListingStatus(listing.id, ListingStatus.PAUSED) }) { Text("Pause") }
                        TextButton(onClick = { vm.setListingStatus(listing.id, ListingStatus.CLOSED) }) {
                            Text(if (listing.deal == Deal.RENT) "Mark rented" else "Mark sold")
                        }
                    } else TextButton(onClick = { vm.setListingStatus(listing.id, ListingStatus.LIVE) }) { Text("Make live again") }
                    TextButton(onClick = { deleting = listing.id }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                if (own.size > 1) OfferComparison(own, listing)
                own.forEach { OfferCard(it, state, vm, open) }
                visits.filter { it.listingId == listing.id }.forEach { VisitCard(it, state, vm, open) }
            }
        }
    }
    if (deleting.isNotEmpty()) Confirm(
        "Delete this listing?", "The video, chats, visits and offers for it will be deleted too. This cannot be undone.",
        "Delete", { deleting = "" },
    ) { vm.deleteListing(deleting) }
}

/** Offers side by side, highest price first. */
@Composable
private fun OfferComparison(offers: List<Offer>, listing: Listing) {
    Panel {
        Text("Compare offers", style = MaterialTheme.typography.titleMedium)
        offers.forEach { offer ->
            val share = offer.current * 100.0 / listing.price
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(offer.buyerName, Modifier.weight(1.2f))
                Text(rupees(offer.current), Modifier.weight(1f), style = Measure)
                Text("${Math.round(share)}% of ask", Modifier.weight(1f), style = Measure)
                Text("${offer.days} days", Modifier.weight(0.8f), style = Measure)
            }
        }
    }
}
