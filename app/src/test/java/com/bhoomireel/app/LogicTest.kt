package com.bhoomireel.app

import com.bhoomireel.app.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LogicTest {
    private val now = 1_800_000_000_000L
    private val state = sampleState(now)
    private val base = LatLng(17.4, 78.4)

    private fun square(sideM: Double): List<LatLng> {
        val lat = sideM / 111_195.0
        val lng = lat / Math.cos(Math.toRadians(base.lat))
        return listOf(
            base, LatLng(base.lat, base.lng + lng),
            LatLng(base.lat + lat, base.lng + lng), LatLng(base.lat + lat, base.lng),
        )
    }

    @Test fun moneyUsesLakhAndCrore() {
        assertEquals("₹42 L", rupees(42_00_000))
        assertEquals("₹1.85 Cr", rupees(1_85_00_000))
        assertEquals("₹24,000", rupees(24_000))
        assertEquals("12,34,567", groupIndian(1_234_567))
        assertEquals("999", groupIndian(999))
    }

    @Test fun measuresASquare() {
        assertEquals(10_000.0, polygonAreaSqM(square(100.0)), 20.0)
        assertEquals(10_000.0, polygonAreaSqM(square(100.0).reversed()), 20.0)
        assertEquals(100.0, sideLengthsM(square(100.0))[0], 0.2)
        assertEquals(0.0, polygonAreaSqM(square(100.0).take(2)), 0.0)
    }

    @Test fun spotsCornersInTheWrongOrder() {
        val s = square(50.0)
        assertFalse(crossesItself(s))
        assertTrue(crossesItself(listOf(s[0], s[2], s[1], s[3])))
    }

    @Test fun comparesMeasuredWithAdvertised() {
        val boundary = Boundary(square(100.0), BoundarySource.WALKED, 1.0)
        assertEquals(AreaVerdict.MATCHES, checkArea(boundary, 10_100.0).verdict)
        assertEquals(AreaVerdict.SMALLER, checkArea(boundary, 13_000.0).verdict)
        assertEquals(AreaVerdict.LARGER, checkArea(boundary, 7_000.0).verdict)
        // A poor GPS signal must not accuse the seller.
        assertEquals(AreaVerdict.MATCHES, checkArea(boundary.copy(accuracyM = 30.0), 13_000.0).verdict)
    }

    @Test fun understandsPlainLanguage() {
        val q = parseQuery("two bedroom apartment near a school with parking under 30k for rent")
        assertEquals(Deal.RENT, q.deal)
        assertEquals(setOf(Kind.APARTMENT), q.kinds)
        assertEquals(2, q.minBeds)
        assertEquals(30_000L, q.maxPrice)
        assertEquals(setOf(Feature.SCHOOL, Feature.PARKING), q.features)
        assertTrue(q.words.toString(), q.words.isEmpty())
    }

    @Test fun readsPricesButNotDistancesOrSizes() {
        assertEquals(1_50_00_000L, parseQuery("land below 1.5 crore").maxPrice)
        assertEquals(50_00_000L, parseQuery("plot under 50").maxPrice)
        assertEquals(2_00_00_000L, parseQuery("house under 2 crore main road").maxPrice)
        assertNull(parseQuery("land within 15 km").maxPrice)
        assertNull(parseQuery("land above 2 acres").minPrice)
    }

    @Test fun searchFindsAndFilters() {
        val all = state.browsable
        assertEquals(listOf("s2"), search("land with a water source close to the main road", all).listings.map { it.id })
        assertEquals(listOf("s3"), search("2 bhk near school", all).listings.map { it.id })
        assertTrue(search("plot in hyderabad", all).listings.all { it.city == "Hyderabad" && it.kind == Kind.PLOT })
        assertEquals(listOf("zzzz"), search("plot zzzz", all).ignored)
        assertEquals(all.size, search("", all).listings.size)
    }

    @Test fun landCheckCountsWhatIsReady() {
        assertEquals(7, landCheck(state.listing("s1")!!).ready)
        assertTrue(landCheck(state.listing("s2")!!).gaps.any { it.label.startsWith("Encumbrance") })
        // Homes have no land-only documents and no boundary item.
        assertEquals(4, landCheck(state.listing("s3")!!).total)
        // A boundary drawn on a map does not count as walked.
        assertTrue(landCheck(state.listing("s7")!!).gaps.any { it.label.startsWith("Boundary") })
    }

    @Test fun sampleBoundariesTellTheIntendedStory() {
        fun verdict(id: String) = state.listing(id)!!.let { checkArea(it.boundary!!, it.areaSqM).verdict }
        assertEquals(AreaVerdict.MATCHES, verdict("s1"))
        assertEquals(AreaVerdict.MATCHES, verdict("s2"))
        assertEquals(AreaVerdict.SMALLER, verdict("s4"))
        assertEquals(AreaVerdict.MATCHES, verdict("m1"))
    }

    @Test fun offersFollowTheRules() {
        val first = Offer("a", "s1", ME, "Me", 40_00_000, 30)
        var s = state.sendOffer(first).sendOffer(first.copy(id = "b", amount = 41_00_000))
        assertEquals(OfferStatus.WITHDRAWN, s.offers.first { it.id == "a" }.status)
        s = s.counterOffer("b", 41_50_000)
        assertEquals(41_50_000L, s.offers.first { it.id == "b" }.current)
        s = s.closeOffer("b", OfferStatus.ACCEPTED).closeOffer("b", OfferStatus.DECLINED)
        assertEquals(OfferStatus.ACCEPTED, s.offers.first { it.id == "b" }.status)
    }

    @Test fun draftNeedsAVideoAndALocation() {
        val draft = Draft(title = "Plot", price = "100000", area = "200", place = "A", city = "B")
        assertEquals(2, draft.problems().size)
        assertNull(draft.toListing("n", Profile(), now))
        val listing = draft.copy(videoPath = "/v.mp4", at = base).toListing("n", Profile(), now)
        assertNotNull(listing)
        assertEquals(200 * AreaUnit.SQYD.sqM, listing!!.areaSqM, 0.001)
    }

    @Test fun deletingAListingRemovesItsConversations() {
        val s = state.deleteListing("m1")
        assertTrue(s.threads.isEmpty() && s.messages.isEmpty() && s.offers.isEmpty() && s.visits.isEmpty())
        assertEquals(state.listings.size, state.deleteListing("s1").listings.size)
    }

    @Test fun costAndLoan() {
        val r = trueCost(CostInput(10_00_000, 6.0, 1.0, 1.0, 5_000, 20.0, 9.0, 20))
        assertEquals(85_000L, r.extras)
        assertEquals(8_00_000L, r.loan)
        assertEquals(7_198L, r.monthly)
        assertEquals(1_000L, trueCost(CostInput(12_000, 0.0, 0.0, 0.0, 0, 0.0, 0.0, 1)).monthly)
    }

    @Test fun savesAndLoads() {
        val file = File.createTempFile("state", ".json")
        val store = Store(file)
        store.save(state)
        assertEquals(state, store.load())
        file.writeText("{ broken")
        assertNull(store.load())
        file.delete()
    }

    @Test fun readsNearbyPlaces() {
        val body = """{"elements":[
            {"type":"node","lat":17.401,"lon":78.4,"tags":{"amenity":"school","name":"Test School"}},
            {"type":"way","center":{"lat":17.41,"lon":78.4},"tags":{"railway":"station","name":"Test Station"}},
            {"type":"node","lat":17.4,"lon":78.4,"tags":{"amenity":"school"}}]}"""
        val places = parseNearby(body, base)
        assertEquals(listOf("Test School", "Test Station"), places.map { it.name })
        assertEquals(111.0, places[0].metres, 1.0)
    }
}
