package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class ValidatedImagePayload(
  val bytes: ByteArray,
  val extension: String,
  val mimeType: String,
)

object ImageUploadHelper {
  private const val MAX_DIMENSION_PX = 1440
  private const val MAX_BYTES = 3 * 1024 * 1024 // 3 MB after compression
  private val allowedMimeTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

  fun validateAndCompress(context: Context, uri: Uri): Result<ValidatedImagePayload> = runCatching {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri)?.lowercase() ?: "image/jpeg"
    require(mimeType in allowedMimeTypes) {
      "Unsupported image format ($mimeType). Use JPG, PNG, or WebP."
    }

    val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
      ?: error("Unable to read selected image.")
    require(rawBytes.isNotEmpty() && rawBytes.size <= 15 * 1024 * 1024) {
      "Image must be under 15 MB."
    }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
    val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
    val sampleSize = if (maxSide > MAX_DIMENSION_PX) {
      var s = 1
      while (maxSide / (s * 2) >= MAX_DIMENSION_PX) s *= 2
      s
    } else 1

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
      ?: error("Selected file is not a valid image.")

    val out = ByteArrayOutputStream()
    var quality = 85
    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    while (out.size() > MAX_BYTES && quality > 45) {
      out.reset()
      quality -= 15
      bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    }
    bitmap.recycle()

    val finalBytes = out.toByteArray()
    require(finalBytes.size <= MAX_BYTES) { "Compressed image exceeds 3 MB limit." }
    ValidatedImagePayload(bytes = finalBytes, extension = "jpg", mimeType = "image/jpeg")
  }
}
