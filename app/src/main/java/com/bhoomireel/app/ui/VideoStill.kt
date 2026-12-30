package com.bhoomireel.app.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** First frame of a video, for lists. */
@Composable
fun VideoStill(path: String, modifier: Modifier = Modifier) {
    val still by produceState<Bitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            val reader = MediaMetadataRetriever()
            try {
                reader.setDataSource(path)
                reader.getFrameAtTime(0)?.let { full ->
                    val height = (full.height * 320f / full.width).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(full, 320, height, true)
                }
            } catch (e: RuntimeException) {
                null
            } finally {
                reader.release()
            }
        }
    }
    Box(modifier.background(Night)) {
        still?.let {
            Image(it.asImageBitmap(), contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
