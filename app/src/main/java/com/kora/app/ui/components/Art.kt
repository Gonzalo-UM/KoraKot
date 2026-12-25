package com.kora.app.ui.components

import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource

// Las ilustraciones (webp, png, jpg) se recuerdan aquí para no leerlas de nuevo cada vez: el mismo
// marco se dibuja en muchas tarjetas a la vez. Solo quedan en memoria las últimas usadas.
private const val MAX_ART_BYTES = 48 * 1024 * 1024
private val artCache = object : LruCache<Int, ImageBitmap>(MAX_ART_BYTES) {
    override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4
}

/** Ilustración como imagen, para dibujarla en un Canvas. */
@Composable
fun artImage(@DrawableRes id: Int): ImageBitmap {
    val resources = LocalContext.current.resources
    return remember(id) {
        artCache.get(id) ?: ImageBitmap.imageResource(resources, id).also { artCache.put(id, it) }
    }
}

/** Ilustración para usar en Image(). */
@Composable
fun artPainter(@DrawableRes id: Int): Painter {
    val image = artImage(id)
    return remember(image) { BitmapPainter(image) }
}
