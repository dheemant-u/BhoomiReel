package com.bhoomireel.app.ui

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.bhoomireel.app.data.Kind
import com.bhoomireel.app.data.Listing
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/** The listing's real video, or a drawn scene for the samples, which have no footage. */
@Composable
fun Walkthrough(listing: Listing, active: Boolean, modifier: Modifier = Modifier) {
    val path = listing.videoPath
    if (path != null) VideoPlayer(path, active, modifier)
    else SampleScene(listing.kind, listing.id.hashCode(), active, modifier)
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun VideoPlayer(path: String, active: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LifecycleResumeEffect(player, active) {
        player.playWhenReady = active
        onPauseOrDispose { player.playWhenReady = false }
    }
    Box(modifier.background(Color.Black).clipToBounds()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { it.player = player },
            onRelease = { it.player = null },
        )
    }
}

private class Palette(val skyTop: Color, val skyLow: Color, val far: Color, val near: Color, val ground: Color)

private val palettes = listOf(
    Palette(Color(0xFF20357F), Color(0xFFF2A97C), Color(0xFF4B4F86), Color(0xFF2E5A4C), Color(0xFF3F7A56)),
    Palette(Color(0xFF3C8ED8), Color(0xFFD4ECF7), Color(0xFF7FA6B8), Color(0xFF4C8A5B), Color(0xFF6DA560)),
    Palette(Color(0xFF141B45), Color(0xFF7C5FA8), Color(0xFF2F2C62), Color(0xFF223F4A), Color(0xFF2C5550)),
    Palette(Color(0xFF5BA3C9), Color(0xFFFBE3B5), Color(0xFFA08F87), Color(0xFF7D7A45), Color(0xFFA8904F)),
)

@Composable
fun SampleScene(kind: Kind, seed: Int, active: Boolean, modifier: Modifier = Modifier) {
    val palette = palettes[Math.floorMod(seed, palettes.size)]
    val clock = if (active) {
        val transition = rememberInfiniteTransition(label = "scene")
        transition.animateFloat(
            0f, 1f, infiniteRepeatable(tween(24_000, easing = LinearEasing)), label = "time",
        )
    } else null
    Canvas(modifier.clipToBounds()) {
        // Read here, so each frame only redraws and nothing is recomposed.
        val time = clock?.value ?: 0f
        drawRect(Brush.verticalGradient(listOf(palette.skyTop, palette.skyLow), endY = size.height * 0.5f))
        drawCircle(Color.White.copy(alpha = 0.55f), size.width * 0.07f, Offset(size.width * 0.76f, size.height * 0.2f))
        hills(palette.far, 0.42f, 0.05f, time, 1)
        hills(palette.near, 0.48f, 0.035f, time, 2)
        drawRect(palette.ground, Offset(0f, size.height * 0.5f), Size(size.width, size.height * 0.5f))
        trees(palette.near, time)
        if (kind.isLand) land(kind, palette, time) else building(kind, palette)
        road(time)
    }
}

/** Whole numbers of waves and laps keep the loop seamless. */
private fun DrawScope.hills(color: Color, level: Float, height: Float, time: Float, laps: Int) {
    val path = Path().apply {
        moveTo(0f, size.height * 0.52f)
        for (i in 0..40) {
            val x = i / 40f
            val a = 2 * PI * (x * 1.5 + time * laps)
            lineTo(x * size.width, size.height * (level - height * (sin(a) * 0.6 + sin(a * 2 + laps) * 0.4).toFloat()))
        }
        lineTo(size.width, size.height * 0.52f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.trees(color: Color, time: Float) {
    for (i in 0 until 9) {
        val lane = i / 9f + time
        val x = (1f - lane % 1f) * size.width * 1.2f - size.width * 0.1f
        val y = size.height * 0.515f
        val r = size.width * (0.028f + 0.012f * (i % 3))
        drawRect(Color(0xFF4A3A2C), Offset(x - r * 0.12f, y - r), Size(r * 0.24f, r * 1.3f))
        drawCircle(color, r, Offset(x, y - r * 1.5f))
    }
}

private fun DrawScope.land(kind: Kind, palette: Palette, time: Float) {
    val w = size.width
    val h = size.height
    val corners = listOf(
        Offset(w * 0.24f, h * 0.555f), Offset(w * 0.72f, h * 0.545f),
        Offset(w * 0.86f, h * 0.70f), Offset(w * 0.08f, h * 0.715f),
    )
    val shape = Path().apply {
        moveTo(corners[0].x, corners[0].y)
        corners.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(shape, Color.White.copy(alpha = 0.13f))
    if (kind == Kind.FARMLAND) {
        for (i in 1..7) {
            val f = i / 8f
            drawLine(
                palette.near.copy(alpha = 0.7f),
                corners[0] + (corners[1] - corners[0]) * f, corners[3] + (corners[2] - corners[3]) * f,
                strokeWidth = w * 0.012f,
            )
        }
    }
    val dash = w * 0.04f
    drawPath(
        shape, Marker,
        style = Stroke(w * 0.009f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 0.6f), -time * dash * 1.6f * 24f)),
    )
    corners.forEach {
        drawLine(Color.White, it, it - Offset(0f, h * 0.022f), strokeWidth = w * 0.011f)
        drawCircle(Marker, w * 0.014f, it - Offset(0f, h * 0.024f))
    }
}

private fun DrawScope.building(kind: Kind, palette: Palette) {
    val w = size.width
    val h = size.height
    val base = h * 0.69f
    val wall = Color(0xFFF3EEE6)
    val glass = palette.skyTop.copy(alpha = 0.8f)
    fun windows(left: Float, top: Float, width: Float, height: Float, cols: Int, rows: Int) {
        val cw = width / cols
        val ch = height / rows
        for (c in 0 until cols) for (r in 0 until rows) {
            drawRect(glass, Offset(left + cw * (c + 0.22f), top + ch * (r + 0.25f)), Size(cw * 0.56f, ch * 0.5f))
        }
    }
    drawOval(Color.Black.copy(alpha = 0.18f), Offset(w * 0.12f, base - h * 0.012f), Size(w * 0.76f, h * 0.03f))
    when (kind) {
        Kind.APARTMENT -> {
            drawRect(wall, Offset(w * 0.26f, h * 0.34f), Size(w * 0.48f, base - h * 0.34f))
            drawRect(Color(0xFFD9CFC0), Offset(w * 0.26f, h * 0.33f), Size(w * 0.48f, h * 0.012f))
            windows(w * 0.28f, h * 0.35f, w * 0.44f, h * 0.27f, 4, 5)
            drawRect(Color(0xFF6B4B3A), Offset(w * 0.45f, h * 0.635f), Size(w * 0.10f, base - h * 0.635f))
        }
        Kind.HOUSE -> {
            drawRect(wall, Offset(w * 0.20f, h * 0.53f), Size(w * 0.60f, base - h * 0.53f))
            val roof = Path().apply {
                moveTo(w * 0.14f, h * 0.535f); lineTo(w * 0.5f, h * 0.43f); lineTo(w * 0.86f, h * 0.535f); close()
            }
            drawPath(roof, Color(0xFFA8492F))
            windows(w * 0.22f, h * 0.55f, w * 0.20f, h * 0.10f, 1, 1)
            windows(w * 0.58f, h * 0.55f, w * 0.20f, h * 0.10f, 1, 1)
            drawRect(Color(0xFF6B4B3A), Offset(w * 0.45f, h * 0.59f), Size(w * 0.10f, base - h * 0.59f))
        }
        Kind.SHOP -> {
            drawRect(wall, Offset(w * 0.18f, h * 0.50f), Size(w * 0.64f, base - h * 0.50f))
            for (i in 0 until 8) {
                drawRect(
                    if (i % 2 == 0) Color(0xFF2B4BC8) else Color.White,
                    Offset(w * (0.16f + i * 0.085f), h * 0.545f), Size(w * 0.085f, h * 0.028f),
                )
            }
            drawRect(glass, Offset(w * 0.22f, h * 0.585f), Size(w * 0.36f, base - h * 0.60f))
            drawRect(Color(0xFF6B4B3A), Offset(w * 0.64f, h * 0.585f), Size(w * 0.12f, base - h * 0.585f))
        }
        else -> {
            drawRect(Color(0xFFC9D0DA), Offset(w * 0.10f, h * 0.50f), Size(w * 0.80f, base - h * 0.50f))
            val roof = Path().apply {
                moveTo(w * 0.08f, h * 0.505f); lineTo(w * 0.5f, h * 0.455f); lineTo(w * 0.92f, h * 0.505f); close()
            }
            drawPath(roof, Color(0xFF7C8798))
            for (i in 0..1) drawRect(
                Color(0xFF55607A), Offset(w * (0.18f + i * 0.36f), h * 0.565f), Size(w * 0.28f, base - h * 0.565f),
            )
        }
    }
}

private fun DrawScope.road(time: Float) {
    val top = size.height * 0.745f
    val height = size.height * 0.06f
    drawRect(Color(0xFF3B4056), Offset(0f, top), Size(size.width, height))
    val gap = size.width / 5
    for (i in 0..6) {
        val x = (i - (time * 20f) % 1f) * gap
        drawRect(Color.White.copy(alpha = 0.75f), Offset(x, top + height * 0.46f), Size(gap * 0.5f, height * 0.08f))
    }
}
