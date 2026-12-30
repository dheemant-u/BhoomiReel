package com.bhoomireel.app.data

data class SearchQuery(
    val deal: Deal? = null,
    val kinds: Set<Kind> = emptySet(),
    val minBeds: Int = 0,
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val features: Set<Feature> = emptySet(),
    /** Words left over, usually a place name. */
    val words: List<String> = emptyList(),
)

data class SearchResult(val listings: List<Listing>, val understood: List<String>, val ignored: List<String>)

private val numberWords = mapOf("one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5)

private val bedsPattern = Regex("""\b(\d+|one|two|three|four|five)[\s-]*(?:bhk|bed\s?rooms?|beds?)\b""")

private val pricePattern = Regex(
    """\b(under|below|less than|up ?to|within|max|above|over|more than|min)\s*(?:rs\.?|inr|₹)?\s*""" +
        """(\d[\d,]*(?:\.\d+)?)\s*(crores?|cr|lakhs?|lacs?|l|thousand|k)?\b""" +
        """(?!\s*(?:(?:kms?|metres?|meters?|m|acres?|cents?|gunthas?|guntas?|hectares?|bhk)\b|sq|bed))""",
)

private val kindPatterns = listOf(
    Regex("""\b(plots?|sites?)\b""") to setOf(Kind.PLOT),
    Regex("""\b(farm ?lands?|farms?|agricultural)\b""") to setOf(Kind.FARMLAND),
    Regex("""\blands?\b""") to setOf(Kind.PLOT, Kind.FARMLAND),
    Regex("""\b(houses?|villas?|bungalows?)\b""") to setOf(Kind.HOUSE),
    Regex("""\b(apartments?|flats?)\b""") to setOf(Kind.APARTMENT),
    Regex("""\bhomes?\b""") to setOf(Kind.HOUSE, Kind.APARTMENT),
    Regex("""\b(shops?|offices?|showrooms?)\b""") to setOf(Kind.SHOP),
    Regex("""\b(warehouses?|godowns?)\b""") to setOf(Kind.WAREHOUSE),
)

private val featurePatterns = listOf(
    Regex("""\b(water source|water|borewell|bore well|well)\b""") to Feature.WATER,
    Regex("""\b(main road|highway|roadside|road)\b""") to Feature.MAIN_ROAD,
    Regex("""\b(schools?|colleges?)\b""") to Feature.SCHOOL,
    Regex("""\b(hospitals?|clinics?)\b""") to Feature.HOSPITAL,
    Regex("""\b(bus stop|bus stand|bus|metro|railway station|railway|train|station)\b""") to Feature.TRANSIT,
    Regex("""\b(car parking|parking|garage)\b""") to Feature.PARKING,
    Regex("""\b(electricity|power|current)\b""") to Feature.POWER,
    Regex("""\b(fenced|fencing|compound wall)\b""") to Feature.FENCED,
    Regex("""\bcorner\b""") to Feature.CORNER,
    Regex("""\bgarden\b""") to Feature.GARDEN,
)

private val rentPattern = Regex("""\b(rent|rental|rented|renting|lease|to let)\b""")
private val salePattern = Regex("""\b(buy|buying|sale|sell|purchase)\b""")

private val filler = setOf(
    "a", "an", "the", "and", "or", "with", "near", "in", "at", "to", "for", "of", "from", "by", "on", "close", "around",
    "i", "me", "my", "want", "need", "looking", "show", "find", "property", "properties", "good", "nice", "some",
    "is", "it", "that", "has", "have", "very", "next", "side", "area", "source", "bedroom", "bedrooms", "room", "rooms",
    "under", "below", "above", "over", "within", "max", "min", "please", "place", "budget", "price",
)

fun parseQuery(text: String): SearchQuery {
    var rest = text.lowercase().replace('\n', ' ')
    fun take(pattern: Regex): MatchResult? {
        val found = pattern.find(rest) ?: return null
        rest = rest.replaceRange(found.range, " ")
        return found
    }

    val deal = if (take(rentPattern) != null) Deal.RENT else if (take(salePattern) != null) Deal.SALE else null

    val beds = take(bedsPattern)?.groupValues?.get(1)?.let { it.toIntOrNull() ?: numberWords[it] } ?: 0

    var minPrice: Long? = null
    var maxPrice: Long? = null
    while (true) {
        val match = take(pricePattern) ?: break
        val number = match.groupValues[2].replace(",", "").toDoubleOrNull() ?: continue
        val unit = match.groupValues[3]
        val factor = when {
            unit.startsWith("cr") -> 1e7
            unit.startsWith("la") || unit == "l" -> 1e5
            unit == "k" || unit == "thousand" -> 1e3
            // "under 50" means 50 lakh when buying and 50 thousand when renting.
            number < 1000 -> if (deal == Deal.RENT) 1e3 else 1e5
            else -> 1.0
        }
        val rupees = Math.round(number * factor)
        if (match.groupValues[1] in setOf("above", "over", "more than", "min")) minPrice = rupees else maxPrice = rupees
    }

    val features = featurePatterns.filter { (pattern, _) -> take(pattern) != null }.map { it.second }.toSet()
    val kinds = kindPatterns.filter { (pattern, _) -> take(pattern) != null }.flatMap { it.second }.toSet()
    val words = rest.split(Regex("""[^\p{L}\p{N}]+""")).filter { it.length > 1 && it !in filler }.distinct()

    return SearchQuery(deal, kinds, beds, minPrice, maxPrice, features, words)
}

fun search(text: String, all: List<Listing>): SearchResult {
    val query = parseQuery(text)
    fun Listing.mentions(word: String) = listOf(title, place, city).any { it.lowercase().contains(word) }
    val (known, ignored) = query.words.partition { word -> all.any { it.mentions(word) } }

    val matches = all.filter { l ->
        (query.deal == null || l.deal == query.deal) &&
            (query.kinds.isEmpty() || l.kind in query.kinds) &&
            l.beds >= query.minBeds &&
            (query.minPrice == null || l.price >= query.minPrice) &&
            (query.maxPrice == null || l.price <= query.maxPrice) &&
            l.features.containsAll(query.features) &&
            known.all { l.mentions(it) }
    }
    val understood = buildList {
        query.deal?.let { add(it.label) }
        query.kinds.forEach { add(it.label) }
        if (query.minBeds > 0) add("${query.minBeds}+ bedrooms")
        query.minPrice?.let { add("From ${rupees(it)}") }
        query.maxPrice?.let { add("Up to ${rupees(it)}") }
        query.features.forEach { add(it.label) }
        known.forEach { word -> add(word.replaceFirstChar { it.uppercase() }) }
    }
    return SearchResult(matches, understood, ignored)
}
