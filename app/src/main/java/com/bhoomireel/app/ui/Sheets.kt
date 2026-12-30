package com.bhoomireel.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bhoomireel.app.AppViewModel
import com.bhoomireel.app.data.Deal
import com.bhoomireel.app.data.Listing
import com.bhoomireel.app.data.areaText
import com.bhoomireel.app.data.dayText
import com.bhoomireel.app.data.priceText
import com.bhoomireel.app.data.rupees
import com.bhoomireel.app.data.trimNumber
import java.util.TimeZone

fun shareListing(context: Context, listing: Listing) {
    val text = "${listing.title}\n${listing.priceText()} · ${listing.areaText()}\n${listing.place}, ${listing.city}\n" +
        "Map: https://www.openstreetmap.org/?mlat=${listing.at.lat}&mlon=${listing.at.lng}#map=17/${listing.at.lat}/${listing.at.lng}"
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Share property"))
}

fun callOwner(context: Context, listing: Listing, vm: AppViewModel) {
    if (listing.phone.isBlank()) {
        vm.notice(if (listing.sample) "Sample properties have no phone number" else "The seller has not added a phone number")
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", listing.phone, null)))
    } catch (e: ActivityNotFoundException) {
        vm.notice("This device cannot make calls")
    }
}

@Composable
private fun Sheet(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            content()
        }
    }
}

@Composable
fun <T> Choices(options: List<T>, chosen: T?, label: (T) -> String, onChoose: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == chosen, onClick = { onChoose(option) }, label = { Text(label(option)) })
        }
    }
}

@Composable
fun OfferSheet(listing: Listing, vm: AppViewModel, onClose: () -> Unit) {
    val rent = listing.deal == Deal.RENT
    var amount by rememberSaveable { mutableStateOf(listing.price.toString()) }
    var days by rememberSaveable { mutableIntStateOf(30) }
    var note by rememberSaveable { mutableStateOf("") }
    val value = amount.toLongOrNull() ?: 0L
    Sheet(if (rent) "Apply to rent" else "Make an offer", onClose) {
        Text("Asking ${listing.priceText()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        NumberField(if (rent) "Rent per month, in rupees" else "Your price, in rupees", amount, { amount = it })
        if (value > 0) {
            val gap = (value - listing.price) * 100.0 / listing.price
            Text(
                rupees(value) + when {
                    gap < -0.05 -> ", ${trimNumber(-gap)}% below asking"
                    gap > 0.05 -> ", ${trimNumber(gap)}% above asking"
                    else -> ", the asking price"
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
        Text(if (rent) "Move in within" else "Complete the purchase within")
        Choices(listOf(15, 30, 60, 90), days, { "$it days" }) { days = it }
        WordsField("Note to the seller (optional)", note, { note = it }, lines = 2, limit = 300)
        Text(
            "This starts a conversation. It is not a contract, and no money changes hands in the app.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = { vm.sendOffer(listing, value, days, note); onClose() },
            Modifier.fillMaxWidth(), enabled = value > 0,
        ) { Text(if (rent) "Send application" else "Send offer") }
    }
}

private val slots = listOf("Morning, 9 to 12", "Afternoon, 12 to 4", "Evening, 4 to 6")

private object FromToday : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
        val local = System.currentTimeMillis().let { it + TimeZone.getDefault().getOffset(it) }
        return utcTimeMillis >= local - local % 86_400_000L
    }
}

@Composable
fun VisitSheet(listing: Listing, vm: AppViewModel, onClose: () -> Unit) {
    val dates = rememberDatePickerState(selectableDates = FromToday)
    var slot by rememberSaveable { mutableStateOf(slots[0]) }
    val day = dates.selectedDateMillis
    Sheet("Book a visit", onClose) {
        DatePicker(state = dates, title = null, headline = null, showModeToggle = false)
        Choices(slots, slot, { it }) { slot = it }
        Button(
            onClick = { if (day != null) { vm.requestVisit(listing, day, slot); onClose() } },
            Modifier.fillMaxWidth(), enabled = day != null,
        ) { Text(if (day == null) "Choose a day" else "Request ${dayText(day)}") }
    }
}
