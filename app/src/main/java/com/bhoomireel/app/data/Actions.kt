package com.bhoomireel.app.data

/*
 * Every change to the app's data is a plain function here, so it can be tested without a phone
 * and moved behind a server later without touching the screens.
 */

fun threadId(listingId: String, otherId: String) = "$listingId~$otherId"

fun AppState.toggleSaved(id: String): AppState =
    copy(saved = if (id in saved) saved - id else saved + id)

fun AppState.ensureThread(listing: Listing, otherId: String, otherName: String): AppState {
    val id = threadId(listing.id, otherId)
    return if (threads.any { it.id == id }) this
    else copy(threads = threads + ChatThread(id, listing.id, otherId, otherName))
}

fun AppState.addMessage(message: Message): AppState = copy(messages = messages + message)

private fun AppState.updateVisit(id: String, change: (Visit) -> Visit) =
    copy(visits = visits.map { if (it.id == id) change(it) else it })

private fun AppState.updateOffer(id: String, change: (Offer) -> Offer) =
    copy(offers = offers.map { if (it.id == id) change(it) else it })

fun AppState.setVisitStatus(id: String, status: VisitStatus): AppState = updateVisit(id) { it.copy(status = status) }

/** One open offer per buyer and property: a new one replaces the old one. */
fun AppState.sendOffer(offer: Offer): AppState {
    val others = offers.map {
        if (it.listingId == offer.listingId && it.buyerId == offer.buyerId && it.status.open)
            it.copy(status = OfferStatus.WITHDRAWN) else it
    }
    return copy(offers = others + offer)
}

fun AppState.counterOffer(id: String, amount: Long): AppState = updateOffer(id) {
    if (it.status == OfferStatus.SENT && amount > 0) it.copy(counter = amount, status = OfferStatus.COUNTERED) else it
}

/** Ends an open offer. A closed offer never changes again. */
fun AppState.closeOffer(id: String, status: OfferStatus): AppState = updateOffer(id) {
    if (it.status.open && !status.open) it.copy(status = status) else it
}

fun AppState.setListingStatus(id: String, status: ListingStatus): AppState =
    copy(listings = listings.map { if (it.id == id && it.isMine) it.copy(status = status) else it })

fun AppState.deleteListing(id: String): AppState = copy(
    listings = listings.filterNot { it.id == id && it.isMine },
    saved = saved - id,
    threads = threads.filterNot { it.listingId == id },
    messages = messages.filterNot { it.threadId.startsWith("$id~") },
    visits = visits.filterNot { it.listingId == id },
    offers = offers.filterNot { it.listingId == id },
)

fun AppState.countView(id: String): AppState =
    copy(listings = listings.map { if (it.id == id) it.copy(views = it.views + 1) else it })

/** What still has to be filled in before a draft can go live. Empty means ready. */
fun Draft.problems(): List<String> = buildList {
    if (videoPath == null) add("Add a video")
    if (title.isBlank()) add("Write a title")
    if ((price.toLongOrNull() ?: 0) <= 0) add("Enter a price")
    if ((area.toDoubleOrNull() ?: 0.0) <= 0) add("Enter the size")
    if (place.isBlank() || city.isBlank()) add("Enter the area and city")
    if (at == null) add("Mark it on the map")
}

fun Draft.toListing(id: String, me: Profile, now: Long): Listing? {
    val where = at ?: return null
    if (problems().isNotEmpty()) return null
    return Listing(
        id = id, title = title.trim(), kind = kind, deal = deal,
        price = price.toLong(), areaSqM = area.toDouble() * unit.sqM, unit = unit,
        beds = if (kind == Kind.HOUSE || kind == Kind.APARTMENT) beds else 0,
        place = place.trim(), city = city.trim(), at = where, description = description.trim(),
        features = features, docs = docs.filterKeys { it in docsFor(kind) }, boundary = boundary,
        ownerId = ME, ownerName = me.name.ifBlank { "You" },
        ownerRole = if (me.role == Role.AGENT) Role.AGENT else Role.OWNER,
        phone = me.phone, videoPath = videoPath, createdAt = now,
    )
}
