package com.bhoomireel.app.data

import kotlinx.serialization.Serializable

const val ME = "me"

@Serializable
enum class Deal(val label: String) { SALE("For sale"), RENT("For rent") }

@Serializable
enum class Kind(val label: String, val isLand: Boolean) {
    PLOT("Plot", true),
    FARMLAND("Farmland", true),
    HOUSE("House", false),
    APARTMENT("Apartment", false),
    SHOP("Shop or office", false),
    WAREHOUSE("Warehouse", false),
}

@Serializable
enum class Feature(val label: String) {
    WATER("Water source"),
    MAIN_ROAD("Near main road"),
    SCHOOL("Near school"),
    HOSPITAL("Near hospital"),
    TRANSIT("Near bus or train"),
    PARKING("Parking"),
    POWER("Electricity"),
    FENCED("Fenced"),
    CORNER("Corner plot"),
    GARDEN("Garden"),
}

@Serializable
enum class AreaUnit(val label: String, val sqM: Double) {
    SQFT("sq ft", 0.09290304),
    SQYD("sq yd", 0.83612736),
    SQM("sq m", 1.0),
    CENT("cents", 40.468564224),
    GUNTHA("guntha", 101.17141056),
    ACRE("acres", 4046.8564224),
    HECTARE("hectares", 10000.0),
}

@Serializable
data class LatLng(val lat: Double, val lng: Double)

/** How a boundary was made. Buyers see this, because the two are not equally reliable. */
@Serializable
enum class BoundarySource(val label: String) {
    WALKED("Walked on site with GPS"),
    DRAWN("Drawn on the map"),
}

@Serializable
data class Boundary(
    val points: List<LatLng>,
    val source: BoundarySource,
    /** Average GPS accuracy while walking, in metres. 0 when drawn. */
    val accuracyM: Double = 0.0,
)

@Serializable
enum class Doc(val label: String, val why: String, val landOnly: Boolean = false) {
    TITLE("Title deed", "Shows who owns the property."),
    ENCUMBRANCE("Encumbrance certificate", "Shows registered loans and claims on it."),
    LAND_RECORD("Land record (patta or RTC)", "The revenue department's record of the land.", true),
    APPROVAL("Layout or building approval", "Shows the authority allowed the layout or building."),
    TAX("Latest tax receipt", "Shows property tax is paid up."),
    ACCESS("Legal road access", "Shows the road to the property is not private land.", true),
}

@Serializable
enum class DocStatus(val label: String) {
    READY("Ready to show"),
    MISSING("Not available"),
    NOT_STATED("Seller has not said"),
}

@Serializable
enum class ListingStatus(val label: String) { LIVE("Live"), PAUSED("Paused"), CLOSED("Sold or rented") }

@Serializable
enum class Role(val label: String) { BUYER("Buyer"), OWNER("Owner"), AGENT("Agent") }

@Serializable
data class Listing(
    val id: String,
    val title: String,
    val kind: Kind,
    val deal: Deal,
    val price: Long,
    val areaSqM: Double,
    val unit: AreaUnit,
    val beds: Int = 0,
    val place: String,
    val city: String,
    val at: LatLng,
    val description: String,
    val features: Set<Feature> = emptySet(),
    val docs: Map<Doc, DocStatus> = emptyMap(),
    val boundary: Boundary? = null,
    val ownerId: String,
    val ownerName: String,
    val ownerRole: Role,
    val phone: String = "",
    val videoPath: String? = null,
    /** Sample listings ship with the app so that it is not empty. They are not real properties. */
    val sample: Boolean = false,
    val status: ListingStatus = ListingStatus.LIVE,
    val views: Int = 0,
    val saves: Int = 0,
    val createdAt: Long = 0,
) {
    val isMine get() = ownerId == ME
}

@Serializable
data class ChatThread(val id: String, val listingId: String, val otherId: String, val otherName: String)

@Serializable
data class Message(
    val id: String,
    val threadId: String,
    val fromMe: Boolean,
    val text: String,
    val at: Long,
    /** Written by the app to demonstrate a reply, not by a person. */
    val automatic: Boolean = false,
)

@Serializable
enum class VisitStatus(val label: String) {
    REQUESTED("Waiting for reply"), CONFIRMED("Confirmed"), DECLINED("Declined"), CANCELLED("Cancelled"),
}

@Serializable
data class Visit(
    val id: String,
    val listingId: String,
    val visitorId: String,
    val visitorName: String,
    /** Midnight UTC of the chosen day. */
    val day: Long,
    val slot: String,
    val status: VisitStatus = VisitStatus.REQUESTED,
)

@Serializable
enum class OfferStatus(val label: String, val open: Boolean) {
    SENT("Waiting for reply", true),
    COUNTERED("Counter offer", true),
    ACCEPTED("Accepted", false),
    DECLINED("Declined", false),
    WITHDRAWN("Withdrawn", false),
}

@Serializable
data class Offer(
    val id: String,
    val listingId: String,
    val buyerId: String,
    val buyerName: String,
    val amount: Long,
    val days: Int,
    val note: String = "",
    val counter: Long? = null,
    val status: OfferStatus = OfferStatus.SENT,
    val at: Long = 0,
) {
    /** The price currently on the table. */
    val current get() = counter ?: amount
}

@Serializable
data class Profile(val name: String = "", val phone: String = "", val role: Role = Role.BUYER)

/** A listing being written. Saved as you type, so closing the app does not lose it. */
@Serializable
data class Draft(
    val title: String = "",
    val kind: Kind = Kind.PLOT,
    val deal: Deal = Deal.SALE,
    val price: String = "",
    val area: String = "",
    val unit: AreaUnit = AreaUnit.SQYD,
    val beds: Int = 0,
    val place: String = "",
    val city: String = "",
    val description: String = "",
    val features: Set<Feature> = emptySet(),
    val docs: Map<Doc, DocStatus> = emptyMap(),
    val at: LatLng? = null,
    val boundary: Boundary? = null,
    val videoPath: String? = null,
)

@Serializable
data class AppState(
    val me: Profile = Profile(),
    val listings: List<Listing> = emptyList(),
    val saved: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(),
    val threads: List<ChatThread> = emptyList(),
    val messages: List<Message> = emptyList(),
    val visits: List<Visit> = emptyList(),
    val offers: List<Offer> = emptyList(),
    val draft: Draft = Draft(),
) {
    fun listing(id: String): Listing? = listings.firstOrNull { it.id == id }
    val myListings get() = listings.filter { it.isMine }
    val browsable get() = listings.filter { it.status == ListingStatus.LIVE && it.id !in hidden }
}
