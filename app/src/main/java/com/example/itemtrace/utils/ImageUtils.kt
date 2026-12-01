package com.example.itemtrace.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

object ImageUtils {

    private const val MAX_IMAGE_SIZE = 102400

    // Read an image from the photo picker
    fun loadBitmap(
        context: Context,
        uri: Uri
    ): Bitmap {

        if (Build.VERSION.SDK_INT >= 28) {

            val source = ImageDecoder.createSource(
                context.contentResolver,
                uri
            )

            return ImageDecoder.decodeBitmap(source) {
                    decoder, info, _ ->

                decoder.allocator =
                    ImageDecoder.ALLOCATOR_SOFTWARE

                val width = info.size.width
                val height = info.size.height

                val scale = minOf(
                    1f,
                    800f / maxOf(width, height)
                )

                decoder.setTargetSize(
                    (width * scale).roundToInt()
                        .coerceAtLeast(1),

                    (height * scale).roundToInt()
                        .coerceAtLeast(1)
                )
            }
        }

        // Support Android 7 and Android 8
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        context.contentResolver
            .openInputStream(uri)?.use {

                BitmapFactory.decodeStream(
                    it,
                    null,
                    options
                )
            }

        require(options.outWidth > 0 && options.outHeight > 0) {
            "Unable to read image."
        }

        var sampleSize = 1

        while (
            maxOf(
                options.outWidth,
                options.outHeight
            ) / sampleSize > 1200
        ) {
            sampleSize *= 2
        }

        options.inJustDecodeBounds = false
        options.inSampleSize = sampleSize

        val bitmap = context.contentResolver
            .openInputStream(uri)?.use {

                BitmapFactory.decodeStream(
                    it,
                    null,
                    options
                )
            } ?: error("Unable to open image.")

        val orientation = try {

            context.contentResolver
                .openInputStream(uri)?.use {

                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

        } catch (_: Exception) {

            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()

        when (orientation) {

            ExifInterface.ORIENTATION_ROTATE_90 ->
                matrix.postRotate(90f)

            ExifInterface.ORIENTATION_ROTATE_180 ->
                matrix.postRotate(180f)

            ExifInterface.ORIENTATION_ROTATE_270 ->
                matrix.postRotate(270f)

            ExifInterface.ORIENTATION_FLIP_HORIZONTAL ->
                matrix.postScale(-1f, 1f)

            ExifInterface.ORIENTATION_FLIP_VERTICAL ->
                matrix.postScale(1f, -1f)

            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        return if (matrix.isIdentity) {

            bitmap

        } else {

            Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )
        }
    }

    // Compress an image to a maximum of 100 KiB
    fun compressImage(original: Bitmap): ByteArray {

        val scale = minOf(
            1f,
            800f / maxOf(
                original.width,
                original.height
            )
        )

        var bitmap = Bitmap.createScaledBitmap(
            original,
            (original.width * scale)
                .roundToInt()
                .coerceAtLeast(1),

            (original.height * scale)
                .roundToInt()
                .coerceAtLeast(1),

            true
        )

        while (true) {

            for (quality in 90 downTo 30 step 10) {

                val bytes = ByteArrayOutputStream().use {

                    bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        quality,
                        it
                    )

                    it.toByteArray()
                }

                if (bytes.isNotEmpty() &&
                    bytes.size <= MAX_IMAGE_SIZE
                ) {
                    return bytes
                }
            }

            if (maxOf(bitmap.width, bitmap.height) <= 64) {
                error("Unable to compress image.")
            }

            bitmap = Bitmap.createScaledBitmap(
                bitmap,

                (bitmap.width * 0.75f)
                    .roundToInt()
                    .coerceAtLeast(1),

                (bitmap.height * 0.75f)
                    .roundToInt()
                    .coerceAtLeast(1),

                true
            )
        }
    }

    // Convert compressed bytes back into an image
    fun decodeImage(bytes: ByteArray): Bitmap {

        return BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size
        ) ?: error("Invalid image.")
    }
}