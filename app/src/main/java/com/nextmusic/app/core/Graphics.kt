package com.nextmusic.app.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt

/** Creates a vertical gradient bitmap used for cover art placeholders and
 *  media-notification artwork. No external images required. */
fun createGradientBitmap(
    width: Int,
    height: Int,
    colorStart: Long,
    colorEnd: Long,
): Bitmap {
    val bmp = createBitmap(width, height)
    val canvas = Canvas(bmp)
    val paint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            colorStart.toInt(), colorEnd.toInt(), Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    return bmp
}

/** Compresses a bitmap to PNG bytes for Media3 artwork metadata. */
fun Bitmap.toPngBytes(): ByteArray {
    val stream = java.io.ByteArrayOutputStream()
    compress(Bitmap.CompressFormat.PNG, 100, stream)
    return stream.toByteArray()
}

/** Convenience to turn a 0xAARRGGBB Long into an Android color int. */
fun Long.toColor(): Int = this.toInt()
