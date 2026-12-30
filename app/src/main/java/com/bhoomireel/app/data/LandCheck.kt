package com.bhoomireel.app.data

data class LandCheckItem(val label: String, val why: String, val status: DocStatus)

data class LandCheck(val items: List<LandCheckItem>) {
    val ready get() = items.count { it.status == DocStatus.READY }
    val total get() = items.size
    val gaps get() = items.filter { it.status != DocStatus.READY }
}

fun docsFor(kind: Kind): List<Doc> = Doc.entries.filter { kind.isLand || !it.landOnly }

/** What the seller says they can show. The app does not verify any of it. */
fun landCheck(listing: Listing): LandCheck {
    val docs = docsFor(listing.kind).map {
        LandCheckItem(it.label, it.why, listing.docs[it] ?: DocStatus.NOT_STATED)
    }
    if (!listing.kind.isLand) return LandCheck(docs)
    val boundary = LandCheckItem(
        "Boundary walked on site",
        "Lets you compare the real plot with the advertised size.",
        if (listing.boundary?.source == BoundarySource.WALKED) DocStatus.READY else DocStatus.MISSING,
    )
    return LandCheck(docs + boundary)
}

/** The message a buyer sends with one tap to ask for everything that is missing. */
fun gapsMessage(listing: Listing): String =
    "Hello, I am interested in \"${listing.title}\". Before I visit, could you share or explain these?\n" +
        landCheck(listing).gaps.joinToString("\n") { "• ${it.label}" }

data class CostInput(
    val price: Long,
    val stampPercent: Double,
    val registrationPercent: Double,
    val brokeragePercent: Double,
    val otherCosts: Long,
    val downPaymentPercent: Double,
    val loanRatePercent: Double,
    val loanYears: Int,
)

data class CostResult(val total: Long, val extras: Long, val loan: Long, val monthly: Long)

fun trueCost(input: CostInput): CostResult {
    val percent = input.stampPercent + input.registrationPercent + input.brokeragePercent
    val extras = Math.round(input.price * percent / 100) + input.otherCosts
    val loan = Math.round(input.price * (1 - input.downPaymentPercent.coerceIn(0.0, 100.0) / 100))
    val months = input.loanYears * 12
    val rate = input.loanRatePercent / 1200
    val monthly = when {
        loan <= 0 || months <= 0 -> 0.0
        rate <= 0 -> loan.toDouble() / months
        else -> {
            val growth = Math.pow(1 + rate, months.toDouble())
            loan * rate * growth / (growth - 1)
        }
    }
    return CostResult(input.price + extras, extras, loan, Math.round(monthly))
}
