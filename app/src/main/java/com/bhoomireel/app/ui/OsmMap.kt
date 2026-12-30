package com.bhoomireel.app.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bhoomireel.app.data.LatLng
import com.bhoomireel.app.data.Listing
import com.bhoomireel.app.data.rupees
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker as MapMarker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.infowindow.InfoWindow
import org.osmdroid.views.overlay.infowindow.MarkerInfoWindow

fun LatLng.toGeo() = GeoPoint(lat, lng)

/**
 * OpenStreetMap, so no paid key is needed for testing.
 * Its free tiles are not meant for a busy public app: choose a paid tile provider before launch.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun OsmMap(
    modifier: Modifier,
    centre: LatLng,
    zoom: Double,
    interactive: Boolean = true,
    /** Overlays are rebuilt when this changes. */
    contentKey: Any?,
    overlays: (MapView) -> List<Overlay>,
) {
    val context = LocalContext.current
    val build by rememberUpdatedState(overlays)
    val map = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setMultiTouchControls(interactive)
            isTilesScaledToDpi = true
            setMinZoomLevel(4.0)
            if (!interactive) setOnTouchListener { _, _ -> true }
        }
    }
    DisposableEffect(map) { onDispose { map.onDetach() } }
    LifecycleResumeEffect(map) {
        map.onResume()
        onPauseOrDispose { map.onPause() }
    }
    LaunchedEffect(centre, zoom) {
        map.controller.setZoom(zoom)
        map.controller.setCenter(centre.toGeo())
    }
    LaunchedEffect(contentKey) {
        map.overlays.clear()
        map.overlays.addAll(build(map))
        map.overlays.add(CopyrightOverlay(context))
        map.invalidate()
    }
    AndroidView(factory = { map }, modifier = modifier.clipToBounds())
}

private fun priceBadge(map: MapView, text: String, highlight: Boolean): BitmapDrawable {
    val density = map.context.resources.displayMetrics.density
    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 14 * density
        typeface = Typeface.DEFAULT_BOLD
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (highlight) 0xFF9A3A0B.toInt() else Blueprint.toArgb() }
    val width = (ink.measureText(text) + 20 * density).toInt()
    val height = (32 * density).toInt()
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).apply {
        drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 9 * density, 9 * density, fill)
        drawText(text, 10 * density, height / 2f - (ink.ascent() + ink.descent()) / 2, ink)
    }
    return BitmapDrawable(map.context.resources, bitmap)
}

private fun dot(map: MapView, color: Int): BitmapDrawable {
    val size = (18 * map.context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    Canvas(bitmap).apply {
        paint.color = android.graphics.Color.WHITE
        drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.color = color
        drawCircle(size / 2f, size / 2f, size * 0.36f, paint)
    }
    return BitmapDrawable(map.context.resources, bitmap)
}

fun dotMarker(map: MapView, at: LatLng, color: Int, title: String): MapMarker = MapMarker(map).apply {
    position = at.toGeo()
    icon = dot(map, color)
    this.title = title
    setAnchor(MapMarker.ANCHOR_CENTER, MapMarker.ANCHOR_CENTER)
    setInfoWindow(null as MarkerInfoWindow?)
}

fun boundaryOverlay(points: List<LatLng>): Polygon = Polygon().apply {
    setPoints(points.map { it.toGeo() })
    fillPaint.color = Marker.copy(alpha = 0.22f).toArgb()
    outlinePaint.color = Marker.toArgb()
    outlinePaint.strokeWidth = 7f
    setInfoWindow(null as InfoWindow?)
    // Let taps through to the map underneath.
    setOnClickListener { _, _, _ -> false }
}

fun listingOverlays(
    map: MapView, listings: List<Listing>, selectedId: String? = null, onTap: (Listing) -> Unit,
): List<Overlay> {
    val shapes = listings.mapNotNull { it.boundary }.map { boundaryOverlay(it.points) }
    val badges = listings.sortedBy { it.id == selectedId }.map { listing ->
        MapMarker(map).apply {
            position = listing.at.toGeo()
            icon = priceBadge(map, rupees(listing.price), listing.id == selectedId)
            title = listing.title
            setAnchor(MapMarker.ANCHOR_CENTER, MapMarker.ANCHOR_CENTER)
            setInfoWindow(null as MarkerInfoWindow?)
            setOnMarkerClickListener { _, _ -> onTap(listing); true }
        }
    }
    return shapes + badges
}

fun tapOverlay(onTap: (LatLng) -> Unit): Overlay = MapEventsOverlay(object : MapEventsReceiver {
    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
        onTap(LatLng(p.latitude, p.longitude))
        return true
    }

    override fun longPressHelper(p: GeoPoint): Boolean = false
})
