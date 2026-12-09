package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.max

data class ValidatedImagePayload(
  val bytes: ByteArray,
  val extension: String,
  val mimeType: String,
)

object ImageUploadHelper {
  private const val MAX_DIMENSION_PX = 1440
  private const val MAX_RAW_BYTES = 15 * 1024 * 1024 // 15 MB selection cap
  private const val MAX_UPLOAD_BYTES = 3 * 1024 * 1024 // 3 MB upload cap after compression
  private val allowedMimeTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

  /**
   * Validates selected image file type (JPG, PNG, WEBP) and size before upload.
   */
  fun validateSelection(context: Context, uri: Uri): Result<String> = runCatching {
    val resolver = context.contentResolver
    val declaredMime = resolver.getType(uri)?.lowercase()?.trim()
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
      ?: error("Unable to read selected image file.")

    require(bytes.isNotEmpty()) { "Selected image file is empty." }
    require(bytes.size <= MAX_RAW_BYTES) { "Image exceeds 15 MB limit. Please pick a smaller file." }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
    val detectedMime = (boundsOpts.outMimeType ?: declaredMime ?: "").lowercase().trim()
    require(boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0 && detectedMime in allowedMimeTypes) {
      "Unsupported file type ($detectedMime). Only JPG, PNG, and WEBP images are allowed."
    }
    detectedMime
  }

  fun validateAndCompress(context: Context, uri: Uri): Result<ValidatedImagePayload> = runCatching {
    val resolver = context.contentResolver
    val declaredMime = resolver.getType(uri)?.lowercase()?.trim()

    val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
      ?: error("Unable to read selected image.")
    require(rawBytes.isNotEmpty() && rawBytes.size <= MAX_RAW_BYTES) {
      "Image must be under 15 MB."
    }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
    val detectedMime = (boundsOpts.outMimeType ?: declaredMime ?: "").lowercase().trim()
    require(detectedMime in allowedMimeTypes) {
      "Unsupported image format ($detectedMime). Use JPG, PNG, or WEBP."
    }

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
    val (format, ext, outMime) = when (detectedMime) {
      "image/png" -> {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        if (out.size() <= MAX_UPLOAD_BYTES) {
          Triple(Bitmap.CompressFormat.PNG, "png", "image/png")
        } else {
          out.reset()
          Triple(Bitmap.CompressFormat.JPEG, "jpg", "image/jpeg")
        }
      }
      "image/webp" -> {
        val webpFmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          Bitmap.CompressFormat.WEBP_LOSSY
        } else {
          @Suppress("DEPRECATION")
          Bitmap.CompressFormat.WEBP
        }
        Triple(webpFmt, "webp", "image/webp")
      }
      else -> Triple(Bitmap.CompressFormat.JPEG, "jpg", "image/jpeg")
    }

    if (format != Bitmap.CompressFormat.PNG) {
      var quality = 86
      bitmap.compress(format, quality, out)
      while (out.size() > MAX_UPLOAD_BYTES && quality > 45) {
        out.reset()
        quality -= 14
        bitmap.compress(format, quality, out)
      }
    }
    bitmap.recycle()

    val finalBytes = out.toByteArray()
    require(finalBytes.isNotEmpty() && finalBytes.size <= MAX_UPLOAD_BYTES) {
      "Compressed image exceeds 3 MB upload limit."
    }
    ValidatedImagePayload(bytes = finalBytes, extension = ext, mimeType = outMime)
  }
}
