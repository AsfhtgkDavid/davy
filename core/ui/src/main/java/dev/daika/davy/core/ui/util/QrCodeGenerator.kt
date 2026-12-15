package dev.daika.davy.core.ui.util

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

internal data class QrMatrix(
    val width: Int,
    val height: Int,
    val pixels: IntArray,
)

object QrCodeGenerator {
    private const val FOREGROUND_COLOR = 0xFF111318.toInt()
    private const val BACKGROUND_COLOR = Color.WHITE

    internal fun encodeMatrix(content: String, sizePx: Int = 512): QrMatrix? {
        if (content.isBlank() || sizePx <= 0) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
            )
            val bitMatrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints,
            )
            val width = bitMatrix.width
            val height = bitMatrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (bitMatrix[x, y]) FOREGROUND_COLOR else BACKGROUND_COLOR
                }
            }
            QrMatrix(width = width, height = height, pixels = pixels)
        }.getOrNull()
    }

    fun generateBitmap(content: String, sizePx: Int = 512): ImageBitmap? {
        val matrix = encodeMatrix(content, sizePx) ?: return null
        return runCatching {
            val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(matrix.pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}
