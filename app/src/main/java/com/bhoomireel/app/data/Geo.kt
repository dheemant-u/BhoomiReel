package com.bhoomireel.app.data

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_M = 6_371_008.8

fun distanceM(a: LatLng, b: LatLng): Double {
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLng = Math.toRadians(b.lng - a.lng)
    val h = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2).pow(2)
    return 2 * EARTH_M * asin(min(1.0, sqrt(h)))
}

/** Metres east and north of the first point. Accurate enough for anything the size of a property. */
fun toLocalMetres(points: List<LatLng>): List<Pair<Double, Double>> {
    val origin = points.firstOrNull() ?: return emptyList()
    val perLat = Math.toRadians(1.0) * EARTH_M
    val perLng = perLat * cos(Math.toRadians(origin.lat))
    return points.map { (it.lng - origin.lng) * perLng to (it.lat - origin.lat) * perLat }
}

fun polygonAreaSqM(points: List<LatLng>): Double {
    if (points.size < 3) return 0.0
    val p = toLocalMetres(points)
    var twice = 0.0
    for (i in p.indices) {
        val (x1, y1) = p[i]
        val (x2, y2) = p[(i + 1) % p.size]
        twice += x1 * y2 - x2 * y1
    }
    return abs(twice) / 2
}

fun sideLengthsM(points: List<LatLng>): List<Double> =
    if (points.size < 2) emptyList() else points.indices.map { distanceM(points[it], points[(it + 1) % points.size]) }

fun centreOf(points: List<LatLng>): LatLng =
    LatLng(points.sumOf { it.lat } / points.size, points.sumOf { it.lng } / points.size)

/** True when two sides cross, which means corners were marked in the wrong order. */
fun crossesItself(points: List<LatLng>): Boolean {
    val p = toLocalMetres(points)
    val n = p.size
    if (n < 4) return false
    fun turn(a: Pair<Double, Double>, b: Pair<Double, Double>, c: Pair<Double, Double>) =
        (b.first - a.first) * (c.second - a.second) - (b.second - a.second) * (c.first - a.first)
    for (i in 0 until n) for (j in i + 1 until n) {
        if (j == i + 1 || (i == 0 && j == n - 1)) continue
        val a = p[i]; val b = p[(i + 1) % n]; val c = p[j]; val d = p[(j + 1) % n]
        if (turn(a, b, c) * turn(a, b, d) < 0 && turn(c, d, a) * turn(c, d, b) < 0) return true
    }
    return false
}

/**
 * How far the measured area could be off because of GPS error, one standard deviation.
 * Android reports accuracy as a 68% radius, which is about 1.515 times the error on each axis.
 */
fun areaErrorSqM(points: List<LatLng>, accuracyM: Double): Double {
    if (points.size < 3 || accuracyM <= 0) return 0.0
    val p = toLocalMetres(points)
    val n = p.size
    val sum = p.indices.sumOf { i ->
        val before = p[(i + n - 1) % n]
        val after = p[(i + 1) % n]
        hypot(after.first - before.first, after.second - before.second).pow(2)
    }
    return accuracyM / 1.515 / 2 * sqrt(sum)
}

enum class AreaVerdict { MATCHES, SMALLER, LARGER }

data class AreaCheck(val measuredSqM: Double, val errorSqM: Double, val claimedSqM: Double, val verdict: AreaVerdict) {
    val differencePercent get() = if (claimedSqM <= 0) 0.0 else (measuredSqM - claimedSqM) / claimedSqM * 100
}

/** Compares the boundary with the advertised size, allowing for GPS error and at least 5% slack. */
fun checkArea(boundary: Boundary, claimedSqM: Double): AreaCheck {
    val measured = polygonAreaSqM(boundary.points)
    val error = areaErrorSqM(boundary.points, boundary.accuracyM)
    val slack = max(claimedSqM * 0.05, 2 * error)
    val verdict = when {
        measured < claimedSqM - slack -> AreaVerdict.SMALLER
        measured > claimedSqM + slack -> AreaVerdict.LARGER
        else -> AreaVerdict.MATCHES
    }
    return AreaCheck(measured, error, claimedSqM, verdict)
}
