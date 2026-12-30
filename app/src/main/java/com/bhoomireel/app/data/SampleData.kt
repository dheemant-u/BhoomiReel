package com.bhoomireel.app.data

import kotlin.math.cos

private const val DAY = 86_400_000L

/** A four-sided plot of roughly the given size, slightly skewed so it looks like a real one. */
private fun plotAround(at: LatLng, widthM: Double, depthM: Double, source: BoundarySource, accuracy: Double): Boundary {
    val lat = 1 / 111_195.0
    val lng = lat / cos(Math.toRadians(at.lat))
    fun p(x: Double, y: Double) = LatLng(at.lat + y * depthM / 2 * lat, at.lng + x * widthM / 2 * lng)
    return Boundary(listOf(p(-1.0, 0.96), p(1.02, 1.0), p(0.98, -1.0), p(-1.0, -0.96)), source, accuracy)
}

private fun docs(vararg ready: Doc, missing: Set<Doc> = emptySet()): Map<Doc, DocStatus> =
    ready.associateWith { DocStatus.READY } + missing.associateWith { DocStatus.MISSING }

/** Invented properties and people, only so the app has something to show before real sellers join. */
fun sampleState(now: Long): AppState {
    val today = now - now % DAY
    fun at(lat: Double, lng: Double) = LatLng(lat, lng)

    val shankarpally = at(17.4570, 78.1330)
    val sulur = at(11.0290, 77.1260)
    val devanahalli = at(13.2480, 77.7130)
    val maheshwaram = at(17.1330, 78.4370)
    val mine1 = at(17.3230, 78.1380)

    val listings = listOf(
        Listing(
            "s1", "East-facing corner plot in a gated layout", Kind.PLOT, Deal.SALE, 42_00_000,
            200 * AreaUnit.SQYD.sqM, AreaUnit.SQYD, 0, "Shankarpally", "Hyderabad", shankarpally,
            "Corner plot with road on two sides. Drainage and street lights are in place. The boundary stones are visible at all four corners.",
            setOf(Feature.MAIN_ROAD, Feature.CORNER, Feature.POWER, Feature.SCHOOL),
            docs(Doc.TITLE, Doc.ENCUMBRANCE, Doc.LAND_RECORD, Doc.APPROVAL, Doc.TAX, Doc.ACCESS),
            plotAround(shankarpally, 11.0, 15.4, BoundarySource.WALKED, 0.6),
            "o1", "Sample owner A", Role.OWNER, sample = true, views = 318, saves = 24, createdAt = now - 2 * DAY,
        ),
        Listing(
            "s2", "Coconut farm with an open well", Kind.FARMLAND, Deal.SALE, 1_85_00_000,
            2.5 * AreaUnit.ACRE.sqM, AreaUnit.ACRE, 0, "Sulur", "Coimbatore", sulur,
            "About 140 coconut trees, drip lines and a pump room. A tar road reaches the gate.",
            setOf(Feature.WATER, Feature.MAIN_ROAD, Feature.POWER, Feature.FENCED),
            docs(Doc.TITLE, Doc.LAND_RECORD, Doc.TAX, missing = setOf(Doc.ENCUMBRANCE)),
            plotAround(sulur, 96.0, 107.5, BoundarySource.WALKED, 3.5),
            "a1", "Sample agent B", Role.AGENT, sample = true, views = 502, saves = 41, createdAt = now - DAY,
        ),
        Listing(
            "s3", "Bright 2 BHK near the school", Kind.APARTMENT, Deal.RENT, 24_000,
            1150 * AreaUnit.SQFT.sqM, AreaUnit.SQFT, 2, "Saravanampatti", "Coimbatore", at(11.0790, 77.0010),
            "Third floor with a lift. Morning sun in the living room and a covered car park.",
            setOf(Feature.SCHOOL, Feature.PARKING, Feature.TRANSIT, Feature.POWER),
            docs(Doc.TITLE, Doc.APPROVAL, Doc.TAX), null,
            "o2", "Sample owner C", Role.OWNER, sample = true, views = 211, saves = 19, createdAt = now - 3 * DAY,
        ),
        Listing(
            "s4", "Plot near the airport road", Kind.PLOT, Deal.SALE, 78_00_000,
            2400 * AreaUnit.SQFT.sqM, AreaUnit.SQFT, 0, "Devanahalli", "Bengaluru", devanahalli,
            "Level plot in a developing layout. Compare the boundary with the size before you decide.",
            setOf(Feature.MAIN_ROAD, Feature.POWER),
            docs(Doc.TITLE, Doc.TAX, missing = setOf(Doc.APPROVAL)),
            plotAround(devanahalli, 12.0, 15.5, BoundarySource.WALKED, 0.8),
            "o3", "Sample owner D", Role.OWNER, sample = true, views = 164, saves = 8, createdAt = now - 5 * DAY,
        ),
        Listing(
            "s5", "3 BHK house with a garden", Kind.HOUSE, Deal.SALE, 1_32_00_000,
            1900 * AreaUnit.SQFT.sqM, AreaUnit.SQFT, 3, "Kakkanad", "Kochi", at(10.0159, 76.3419),
            "Two-storey house on a quiet lane, with a mango tree, a well and space for two cars.",
            setOf(Feature.WATER, Feature.PARKING, Feature.GARDEN, Feature.HOSPITAL, Feature.POWER),
            docs(Doc.TITLE, Doc.ENCUMBRANCE, Doc.APPROVAL, Doc.TAX), null,
            "a1", "Sample agent B", Role.AGENT, sample = true, views = 389, saves = 36, createdAt = now - 4 * DAY,
        ),
        Listing(
            "s6", "Road-facing shop for a clinic or store", Kind.SHOP, Deal.RENT, 38_000,
            520 * AreaUnit.SQFT.sqM, AreaUnit.SQFT, 0, "Miyapur", "Hyderabad", at(17.4960, 78.3570),
            "Ground floor with a wide shutter, a washroom and three-phase power.",
            setOf(Feature.MAIN_ROAD, Feature.TRANSIT, Feature.POWER),
            docs(Doc.TITLE, Doc.TAX), null,
            "o4", "Sample owner E", Role.OWNER, sample = true, views = 97, saves = 5, createdAt = now - 6 * DAY,
        ),
        Listing(
            "s7", "One acre with a borewell", Kind.FARMLAND, Deal.SALE, 65_00_000,
            AreaUnit.ACRE.sqM, AreaUnit.ACRE, 0, "Maheshwaram", "Hyderabad", maheshwaram,
            "Red soil, levelled last season. The boundary here was drawn on the map, so ask the owner to walk it.",
            setOf(Feature.WATER, Feature.POWER),
            docs(Doc.LAND_RECORD),
            plotAround(maheshwaram, 60.0, 67.0, BoundarySource.DRAWN, 0.0),
            "o5", "Sample owner F", Role.OWNER, sample = true, views = 143, saves = 12, createdAt = now - 7 * DAY,
        ),
        Listing(
            "s8", "Warehouse with truck access", Kind.WAREHOUSE, Deal.RENT, 1_60_000,
            9000 * AreaUnit.SQFT.sqM, AreaUnit.SQFT, 0, "Nelamangala", "Bengaluru", at(13.0980, 77.3930),
            "High roof, two loading bays and room to turn a 32-foot truck.",
            setOf(Feature.MAIN_ROAD, Feature.PARKING, Feature.POWER, Feature.FENCED),
            docs(Doc.TITLE, Doc.APPROVAL), null,
            "a2", "Sample agent G", Role.AGENT, sample = true, views = 76, saves = 3, createdAt = now - 8 * DAY,
        ),
        Listing(
            "m1", "Sample of your own: 300 sq yd plot", Kind.PLOT, Deal.SALE, 54_00_000,
            300 * AreaUnit.SQYD.sqM, AreaUnit.SQYD, 0, "Chevella", "Hyderabad", mine1,
            "This sample belongs to you, so you can try the dashboard. Delete it whenever you like.",
            setOf(Feature.MAIN_ROAD, Feature.POWER),
            docs(Doc.TITLE, Doc.LAND_RECORD, Doc.TAX),
            plotAround(mine1, 14.0, 18.2, BoundarySource.WALKED, 0.7),
            ME, "You", Role.OWNER, sample = true, views = 126, saves = 11, createdAt = now - 3 * DAY,
        ),
    )

    val thread = ChatThread(threadId("m1", "b1"), "m1", "b1", "Sample buyer 1")
    return AppState(
        listings = listings,
        threads = listOf(thread),
        messages = listOf(
            Message("x1", thread.id, false, "Is the road in front 30 feet or 40 feet wide?", now - DAY / 2, automatic = true),
        ),
        visits = listOf(
            Visit("v1", "m1", "b1", "Sample buyer 1", today + 2 * DAY, "Morning, 9 to 12"),
        ),
        offers = listOf(
            Offer("f1", "m1", "b1", "Sample buyer 1", 49_00_000, 30, "Ready with a bank loan sanction.", at = now - DAY),
            Offer("f2", "m1", "b2", "Sample buyer 2", 51_50_000, 75, "Full payment after I sell my flat.", at = now - DAY / 3),
        ),
    )
}
