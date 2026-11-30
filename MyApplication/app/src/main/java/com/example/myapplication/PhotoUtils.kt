package com.example.myapplication

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream

// Photos are stored inside Firestore (the free Spark plan has no Cloud Storage),
// so they must stay well under Firestore's 1 MB document limit.
private const val MAX_PHOTO_SIDE = 800          // pixels on the longest side
private const val MAX_PHOTO_BYTES = 500_000     // about 500 KB before encoding

/** Opens a photo chosen from the gallery, already shrunk so it does not use too much memory. */
fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    // First pass: read only the size of the image
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    // Second pass: load a smaller copy (every 2nd, 4th... pixel) close to the size we need
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_PHOTO_SIDE) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

/** Resizes to at most 800 px and saves as JPEG, lowering quality until it is small enough. */
fun compressForUpload(photo: Bitmap): ByteArray {
    val longest = maxOf(photo.width, photo.height)
    val scaled = if (longest > MAX_PHOTO_SIDE) {
        val ratio = MAX_PHOTO_SIDE.toFloat() / longest
        Bitmap.createScaledBitmap(photo, (photo.width * ratio).toInt(), (photo.height * ratio).toInt(), true)
    } else photo

    var quality = 80
    var bytes: ByteArray
    do {
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        bytes = out.toByteArray()
        quality -= 10
    } while (bytes.size > MAX_PHOTO_BYTES && quality >= 30)
    return bytes
}
