package com.bhoomireel.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** 2 decimals at most, without trailing zeros. */
fun trimNumber(value: Double): String {
    val text = String.format(Locale.US, "%.2f", value)
    return text.trimEnd('0').trimEnd('.')
}

/** Indian digit grouping: 1234567 becomes 12,34,567. */
fun groupIndian(value: Long): String {
    val digits = kotlin.math.abs(value).toString()
    val sign = if (value < 0) "-" else ""
    if (digits.length <= 3) return sign + digits
    val head = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
    return sign + head + "," + digits.takeLast(3)
}

fun rupees(value: Long): String = when {
    value >= 1_00_00_000L -> "₹" + trimNumber(value / 1e7) + " Cr"
    value >= 1_00_000L -> "₹" + trimNumber(value / 1e5) + " L"
    else -> "₹" + groupIndian(value)
}

fun Listing.priceText(): String = rupees(price) + if (deal == Deal.RENT) " / month" else ""

fun areaText(sqM: Double, unit: AreaUnit): String {
    val amount = sqM / unit.sqM
    val number = if (amount >= 100) groupIndian(Math.round(amount)) else trimNumber(amount)
    return "$number ${unit.label}"
}

fun Listing.areaText(): String = areaText(areaSqM, unit)

fun distanceText(metres: Double): String =
    if (metres < 950) "${(metres / 10).toInt() * 10} m" else String.format(Locale.US, "%.1f km", metres / 1000)

fun dayText(dayUtc: Long): String =
    SimpleDateFormat("EEE, d MMM", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(dayUtc))

fun timeText(at: Long): String = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(at))
