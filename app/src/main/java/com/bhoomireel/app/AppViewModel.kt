package com.bhoomireel.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bhoomireel.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val store = Store(File(app.filesDir, "state.json"))
    private val _state = MutableStateFlow(store.load() ?: sampleState(System.currentTimeMillis()))
    val state = _state.asStateFlow()

    /** Short messages shown at the bottom of the screen. */
    val notices = MutableSharedFlow<String>(extraBufferCapacity = 8)

    private val viewed = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            _state.drop(1).debounce(300).collect { latest ->
                withContext(Dispatchers.IO) { store.save(latest) }
            }
        }
    }

    /** Called when the app goes to the background, so the last change is never lost. */
    fun saveNow() = store.save(_state.value)

    private fun change(block: AppState.() -> AppState) = _state.update { it.block() }
    private fun newId() = UUID.randomUUID().toString()
    private fun now() = System.currentTimeMillis()
    fun notice(text: String) { notices.tryEmit(text) }

    // Browsing
    fun toggleSaved(id: String) = change { this.toggleSaved(id) }
    fun viewed(id: String) { if (viewed.add(id)) change { countView(id) } }
    fun hide(id: String) {
        change { copy(hidden = hidden + id, saved = saved - id) }
        notice("Hidden. You will not see this property again.")
    }

    // Chat
    fun openThread(listing: Listing): String {
        change { ensureThread(listing, listing.ownerId, listing.ownerName) }
        return threadId(listing.id, listing.ownerId)
    }

    fun openThreadWith(listing: Listing, personId: String, personName: String): String {
        change { ensureThread(listing, personId, personName) }
        return threadId(listing.id, personId)
    }

    fun send(threadId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        change { addMessage(Message(newId(), threadId, true, clean, now())) }
        val thread = _state.value.threads.firstOrNull { it.id == threadId } ?: return
        if (_state.value.listing(thread.listingId)?.sample != true) return
        viewModelScope.launch {
            delay(900)
            change {
                addMessage(
                    Message(
                        newId(), threadId, false,
                        "Thanks for your message. In the live app, the real person would answer here.",
                        now(), automatic = true,
                    ),
                )
            }
        }
    }

    // Visits
    fun requestVisit(listing: Listing, day: Long, slot: String) {
        change { copy(visits = visits + Visit(newId(), listing.id, ME, me.name.ifBlank { "You" }, day, slot)) }
        notice("Visit requested for ${dayText(day)}")
    }

    fun setVisit(id: String, status: VisitStatus) = change { setVisitStatus(id, status) }

    // Offers
    fun sendOffer(listing: Listing, amount: Long, days: Int, note: String) {
        change {
            this.sendOffer(Offer(newId(), listing.id, ME, me.name.ifBlank { "You" }, amount, days, note.trim(), at = now()))
        }
        notice(if (listing.deal == Deal.RENT) "Rent application sent" else "Offer of ${rupees(amount)} sent")
    }

    fun counterOffer(id: String, amount: Long) = change { this.counterOffer(id, amount) }
    fun closeOffer(id: String, status: OfferStatus) = change { this.closeOffer(id, status) }

    // Your listings
    fun editDraft(block: Draft.() -> Draft) = change { copy(draft = draft.block()) }

    fun publish(): String? {
        val current = _state.value
        val listing = current.draft.toListing(newId(), current.me, now()) ?: return null
        change { copy(listings = listOf(listing) + listings, draft = Draft()) }
        notice("Your property is live on this phone")
        return listing.id
    }

    fun setListingStatus(id: String, status: ListingStatus) = change { this.setListingStatus(id, status) }

    fun deleteListing(id: String) {
        val video = _state.value.listing(id)?.takeIf { it.isMine }?.videoPath
        change { this.deleteListing(id) }
        video?.let { File(it).delete() }
        notice("Listing deleted")
    }

    fun newVideoFile(): File = File(app.filesDir, "videos").apply { mkdirs() }.let { File(it, newId() + ".mp4") }

    fun useRecordedVideo(path: String) {
        val file = File(path)
        if (file.length() == 0L) return notice("The recording was empty. Please try again.")
        replaceDraftVideo(path)
    }

    fun importVideo(source: Uri) {
        viewModelScope.launch {
            val target = newVideoFile()
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(source)!!.use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    }
                }.isSuccess
            }
            if (copied && target.length() > 0) replaceDraftVideo(target.path)
            else {
                target.delete()
                notice("That video could not be opened. Please choose another.")
            }
        }
    }

    private fun replaceDraftVideo(path: String) {
        _state.value.draft.videoPath?.let { if (it != path) File(it).delete() }
        editDraft { copy(videoPath = path) }
    }

    // You
    fun setProfile(profile: Profile) {
        change {
            copy(
                me = profile,
                listings = listings.map {
                    if (it.isMine) it.copy(ownerName = profile.name.ifBlank { "You" }, phone = profile.phone) else it
                },
            )
        }
        notice("Saved")
    }

    fun eraseEverything() {
        File(app.filesDir, "videos").deleteRecursively()
        _state.value = sampleState(now())
        notice("Everything you added has been erased")
    }
}
