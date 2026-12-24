package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val MAX_QR_DIMENSION = 420
private const val JPEG_QUALITY = 76
private const val MAX_BASE64_LENGTH = 440_000

suspend fun encodeQrImageUriToBase64(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val original = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext Result.failure(IllegalArgumentException("Could not read selected image."))

            val width = original.width
            val height = original.height
            if (width <= 0 || height <= 0) {
                original.recycle()
                return@withContext Result.failure(IllegalArgumentException("Invalid image dimensions."))
            }

            val scale = (MAX_QR_DIMENSION.toFloat() / maxOf(width, height)).coerceAtMost(1f)
            val targetW = (width * scale).toInt().coerceAtLeast(1)
            val targetH = (height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true).also {
                    if (it !== original) original.recycle()
                }
            } else {
                original
            }

            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            scaled.recycle()

            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length > MAX_BASE64_LENGTH) {
                return@withContext Result.failure(
                    IllegalArgumentException("QR image is too large. Please pick a smaller screenshot.")
                )
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

fun buildUpiUriString(
    upiId: String,
    payeeName: String,
    amount: Long = 0L,
    note: String = "",
): String? {
    val cleanUpi = upiId.trim()
    if (!isValidUpiIdFormat(cleanUpi)) return null
    val builder = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", cleanUpi)
        .appendQueryParameter("pn", payeeName.trim().ifEmpty { "FF Battle" }.take(50))
        .appendQueryParameter("cu", "INR")
    if (amount > 0L) {
        builder.appendQueryParameter("am", "$amount.00")
    }
    if (note.isNotBlank()) {
        builder.appendQueryParameter("tn", note.trim().take(50))
    }
    return builder.build().toString()
}

fun buildUpiPaymentIntent(
    upiId: String,
    payeeName: String,
    amount: Long,
    note: String,
): Intent? {
    if (amount <= 0L) return null
    val uriString = buildUpiUriString(upiId, payeeName, amount, note) ?: return null
    return Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
}

fun generateUpiQrBitmap(
    upiUri: String,
    sizePx: Int = 512,
): ImageBitmap? {
    if (upiUri.isBlank()) return null
    return try {
        val hints = mapOf(
            com.google.zxing.EncodeHintType.MARGIN to 2,
            com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(
            upiUri,
            com.google.zxing.BarcodeFormat.QR_CODE,
            sizePx,
            sizePx,
            hints,
        )
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        val black = 0xFF0E1015.toInt()
        val white = 0xFFFFFFFF.toInt()
        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                pixels[offset + x] = if (matrix.get(x, y)) black else white
            }
        }
        Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

fun isValidUpiIdFormat(upiId: String): Boolean {
    val clean = upiId.trim()
    return clean.length in 5..100 && Regex("^[a-zA-Z0-9._\\-]{2,}@[a-zA-Z0-9._\\-]{2,}$").matches(clean)
}
