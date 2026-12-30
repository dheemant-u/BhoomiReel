package com.bhoomireel.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.AppViewModel
import com.bhoomireel.app.data.*

@Composable
fun InboxScreen(state: AppState, vm: AppViewModel, open: (String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text("Inbox", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineMedium)
        TabRow(selectedTabIndex = tab) {
            listOf("Chats", "Visits", "Offers").forEachIndexed { i, label ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (tab) {
                0 -> {
                    val threads = state.threads
                        .map { t -> t to state.messages.lastOrNull { it.threadId == t.id } }
                        .filter { it.second != null }
                        .sortedByDescending { it.second?.at ?: 0L }
                    if (threads.isEmpty()) item {
                        EmptyState("No chats yet", "Tap Chat on any video to ask the seller a question.", "Watch videos") { open("feed") }
                    }
                    items(threads, key = { it.first.id }) { (thread, last) ->
                        Column(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable { open("chat/${thread.id}") }.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(thread.otherName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                state.listing(thread.listingId)?.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                (if (last?.fromMe == true) "You: " else "") + last?.text.orEmpty(),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                1 -> {
                    if (state.visits.isEmpty()) item {
                        EmptyState("No visits booked", "Tap Visit on a video to choose a day and time.", "Watch videos") { open("feed") }
                    }
                    items(state.visits.sortedBy { it.day }, key = { it.id }) { VisitCard(it, state, vm, open) }
                }
                else -> {
                    if (state.offers.isEmpty()) item {
                        EmptyState("No offers yet", "Offers you send and receive appear here with the price and timeline.", "Watch videos") { open("feed") }
                    }
                    items(state.offers.sortedByDescending { it.at }, key = { it.id }) { OfferCard(it, state, vm, open) }
                }
            }
        }
    }
}

@Composable
private fun CardTop(listing: Listing, status: String, open: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            listing.title, Modifier.weight(1f).clickable { open("listing/${listing.id}") },
            maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium,
        )
        Tag(status, strong = true)
    }
}

@Composable
fun VisitCard(visit: Visit, state: AppState, vm: AppViewModel, open: (String) -> Unit) {
    val listing = state.listing(visit.listingId) ?: return
    val incoming = visit.visitorId != ME
    Panel {
        CardTop(listing, visit.status.label, open)
        Text("${dayText(visit.day)} · ${visit.slot}")
        Text(
            if (incoming) "${visit.visitorName} wants to visit" else "You asked ${listing.ownerName}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val waiting = visit.status == VisitStatus.REQUESTED
        if (incoming && waiting) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.setVisit(visit.id, VisitStatus.CONFIRMED) }) { Text("Confirm") }
            OutlinedButton(onClick = { vm.setVisit(visit.id, VisitStatus.DECLINED) }) { Text("Decline") }
        }
        if (!incoming && (waiting || visit.status == VisitStatus.CONFIRMED)) Row {
            TextButton(onClick = { vm.setVisit(visit.id, VisitStatus.CANCELLED) }) { Text("Cancel visit") }
            if (waiting && listing.sample) TextButton(onClick = { vm.setVisit(visit.id, VisitStatus.CONFIRMED) }) { Text("Demo: seller confirms") }
        }
    }
}

@Composable
fun OfferCard(offer: Offer, state: AppState, vm: AppViewModel, open: (String) -> Unit) {
    val listing = state.listing(offer.listingId) ?: return
    val incoming = offer.buyerId != ME
    var countering by rememberSaveable(offer.id) { mutableStateOf(false) }
    val asking = listing.price
    Panel {
        CardTop(listing, offer.status.label, open)
        Text(rupees(offer.current), style = MaterialTheme.typography.headlineSmall)
        if (offer.counter != null) Text("First offer ${rupees(offer.amount)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        FactRow("Asking", listing.priceText())
        FactRow("Timeline", "${offer.days} days")
        FactRow(if (incoming) "From" else "To", if (incoming) offer.buyerName else listing.ownerName)
        if (offer.note.isNotBlank()) Text("“${offer.note}”")

        when (offer.status) {
            OfferStatus.SENT -> if (incoming) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.closeOffer(offer.id, OfferStatus.ACCEPTED) }) { Text("Accept") }
                    OutlinedButton(onClick = { countering = true }) { Text("Counter") }
                    TextButton(onClick = { vm.closeOffer(offer.id, OfferStatus.DECLINED) }) { Text("Decline") }
                }
            } else Row {
                TextButton(onClick = { vm.closeOffer(offer.id, OfferStatus.WITHDRAWN) }) { Text("Withdraw") }
                if (listing.sample) TextButton(onClick = { vm.counterOffer(offer.id, (offer.amount + asking) / 2) }) {
                    Text("Demo: seller counters")
                }
            }
            OfferStatus.COUNTERED -> if (incoming) {
                Text("Waiting for the buyer to answer your counter offer.")
                if (listing.sample) TextButton(onClick = { vm.closeOffer(offer.id, OfferStatus.ACCEPTED) }) { Text("Demo: buyer accepts") }
            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.closeOffer(offer.id, OfferStatus.ACCEPTED) }) { Text("Accept") }
                TextButton(onClick = { vm.closeOffer(offer.id, OfferStatus.DECLINED) }) { Text("Decline") }
            }
            OfferStatus.ACCEPTED -> Text("Agreed in principle. Check the documents and sign a written agreement before paying.")
            else -> Unit
        }
        if (incoming) TextButton(onClick = {
            open("chat/" + vm.openThreadWith(listing, offer.buyerId, offer.buyerName))
        }) { Text("Chat with ${offer.buyerName}") }
    }
    if (countering) {
        var amount by rememberSaveable(offer.id) { mutableStateOf(asking.toString()) }
        val value = amount.toLongOrNull() ?: 0L
        AlertDialog(
            onDismissRequest = { countering = false },
            title = { Text("Counter offer") },
            text = { NumberField("Your price, in rupees", amount, { amount = it }, hint = if (value > 0) rupees(value) else null) },
            confirmButton = {
                TextButton(onClick = { vm.counterOffer(offer.id, value); countering = false }, enabled = value > 0) { Text("Send counter") }
            },
            dismissButton = { TextButton(onClick = { countering = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ChatScreen(threadId: String, state: AppState, vm: AppViewModel, open: (String) -> Unit, onBack: () -> Unit) {
    val thread = state.threads.firstOrNull { it.id == threadId }
    val messages = state.messages.filter { it.threadId == threadId }
    var text by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) list.animateScrollToItem(messages.lastIndex) }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar(thread?.otherName ?: "Chat", onBack)
        val listing = thread?.let { state.listing(it.listingId) }
        if (listing != null) {
            TextButton(onClick = { open("listing/${listing.id}") }, Modifier.padding(horizontal = 4.dp)) {
                Text("${listing.title} · ${listing.priceText()}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = ScreenPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty()) item {
                EmptyState("Ask your first question", "For example: is the road in front public, and how wide is it?")
            }
            items(messages, key = { it.id }) { Bubble(it) }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                text, { text = it.take(1000) }, Modifier.weight(1f),
                placeholder = { Text("Message") }, maxLines = 4,
            )
            IconButton(onClick = { vm.send(threadId, text); text = "" }, enabled = text.isNotBlank()) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}

@Composable
private fun Bubble(message: Message) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = if (message.fromMe) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(16.dp))
                .background(if (message.fromMe) colors.primary else colors.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            val ink = if (message.fromMe) colors.onPrimary else colors.onSurface
            Text(message.text, color = ink)
            Text(
                (if (message.automatic) "Automatic demo message · " else "") + timeText(message.at),
                color = ink.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
