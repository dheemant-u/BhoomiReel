package com.bhoomireel.app.ui

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.bhoomireel.app.AppViewModel
import com.bhoomireel.app.data.*

@Composable
fun PostScreen(state: AppState, vm: AppViewModel, open: (String) -> Unit) {
    val draft = state.draft
    val context = LocalContext.current
    var recordingPath by rememberSaveable { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.importVideo(uri)
    }
    val recorder = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { saved ->
        if (saved) vm.useRecordedVideo(recordingPath)
    }

    // Typed text is held here so the keyboard never waits for the saved copy.
    var title by remember { mutableStateOf(draft.title) }
    var price by remember { mutableStateOf(draft.price) }
    var area by remember { mutableStateOf(draft.area) }
    var place by remember { mutableStateOf(draft.place) }
    var city by remember { mutableStateOf(draft.city) }
    var description by remember { mutableStateOf(draft.description) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Post a property", style = MaterialTheme.typography.headlineMedium)
        Text("Saved as you go. You can leave and come back.", color = MaterialTheme.colorScheme.onSurfaceVariant)

        SectionTitle("Video")
        val video = draft.videoPath
        if (video != null) VideoPlayer(video, true, Modifier.fillMaxWidth().aspectRatio(1.2f).clip(MaterialTheme.shapes.large))
        else Text("Hold the phone upright. Start at the road, then show the entrance, every side, and anything a buyer should know.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val file = vm.newVideoFile()
                recordingPath = file.path
                try {
                    recorder.launch(FileProvider.getUriForFile(context, context.packageName + ".files", file))
                } catch (e: ActivityNotFoundException) {
                    vm.notice("No camera app found. Choose a video instead.")
                }
            }) { Text(if (video == null) "Record" else "Record again") }
            OutlinedButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }) { Text("Choose a video") }
        }

        SectionTitle("The basics")
        Choices(Deal.entries, draft.deal, { it.label }) { vm.editDraft { copy(deal = it) } }
        Choices(Kind.entries, draft.kind, { it.label }) { chosen ->
            // A drawn or walked boundary only makes sense for land.
            vm.editDraft { copy(kind = chosen, boundary = if (chosen.isLand) boundary else null) }
        }
        WordsField("Title", title, { new -> title = new; vm.editDraft { copy(title = new) } })
        if (draft.kind == Kind.HOUSE || draft.kind == Kind.APARTMENT) {
            Text("Bedrooms")
            Choices(listOf(1, 2, 3, 4, 5), draft.beds, { "$it" }) { vm.editDraft { copy(beds = it) } }
        }
        WordsField("Description", description, { new -> description = new; vm.editDraft { copy(description = new) } }, lines = 3, limit = 1000)

        SectionTitle("Price and size")
        NumberField(
            if (draft.deal == Deal.RENT) "Rent per month, in rupees" else "Price, in rupees", price,
            { new -> price = new; vm.editDraft { copy(price = new) } },
            hint = price.toLongOrNull()?.let { rupees(it) },
        )
        NumberField("Size", area, { new -> area = new; vm.editDraft { copy(area = new) } }, decimals = true)
        Choices(AreaUnit.entries, draft.unit, { it.label }) { vm.editDraft { copy(unit = it) } }

        SectionTitle("Location")
        WordsField("Area or village", place, { new -> place = new; vm.editDraft { copy(place = new) } })
        WordsField("City or district", city, { new -> city = new; vm.editDraft { copy(city = new) } })
        if (draft.kind.isLand) Text("Walk the boundary and buyers can see the plot's real shape and size. Listings with one stand out.")
        OutlinedButton(onClick = { open("boundary") }, Modifier.fillMaxWidth()) {
            Text(
                when {
                    draft.boundary != null -> "Change the boundary"
                    draft.at != null -> "Change the location"
                    draft.kind.isLand -> "Walk or draw the boundary"
                    else -> "Mark it on the map"
                },
            )
        }
        val boundary = draft.boundary
        if (boundary != null) Panel {
            PlotOutline(boundary.points, Modifier.fillMaxWidth().height(140.dp))
            FactRow("Measured", areaText(polygonAreaSqM(boundary.points), draft.unit), strong = true)
            FactRow("How it was made", boundary.source.label)
        } else if (draft.at != null) Text("Location marked.", color = MaterialTheme.colorScheme.primary)

        SectionTitle("What it has")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Feature.entries.forEach { feature ->
                val on = feature in draft.features
                FilterChip(on, { vm.editDraft { copy(features = if (on) features - feature else features + feature) } }, { Text(feature.label) })
            }
        }

        SectionTitle("Land Check")
        Text("Tell buyers which documents you can show. Only say ready if you have it.")
        docsFor(draft.kind).forEach { doc ->
            Column {
                Text(doc.label, fontWeight = FontWeight.Medium)
                Choices(DocStatus.entries, draft.docs[doc] ?: DocStatus.NOT_STATED, {
                    when (it) {
                        DocStatus.READY -> "Ready"
                        DocStatus.MISSING -> "Do not have it"
                        DocStatus.NOT_STATED -> "Skip"
                    }
                }) { status -> vm.editDraft { copy(docs = docs + (doc to status)) } }
            }
        }

        val problems = draft.problems()
        if (problems.isNotEmpty()) Panel {
            Text("Before you post", style = MaterialTheme.typography.titleMedium)
            problems.forEach { Text("• $it") }
        }
        Button(
            onClick = { vm.publish()?.let { open("listing/$it") } },
            Modifier.fillMaxWidth(), enabled = problems.isEmpty(),
        ) { Text("Post property") }
    }
}
