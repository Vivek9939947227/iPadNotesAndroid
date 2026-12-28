package com.ipadnotes.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.ExifInterface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.ipadnotes.app.data.DrawingStroke
import com.ipadnotes.app.data.ToolType
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.suspendCancellableCoroutine

object OcrHelper {

    suspend fun recognizeFromBitmap(bitmap: Bitmap): Result<String> =
        suspendCancellableCoroutine { cont ->
            try {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val inputImage = InputImage.fromBitmap(bitmap, 0)
                recognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        recognizer.close()
                        if (cont.isActive) cont.resume(Result.success(visionText.text.trim()))
                    }
                    .addOnFailureListener { err ->
                        recognizer.close()
                        if (cont.isActive) cont.resume(Result.failure(err))
                    }
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(Result.failure(e))
            }
        }

    fun decodeExifAwareBitmap(context: Context, uri: Uri, maxDim: Int = 1600): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val rotation = context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            if (rotation == 0f) raw else {
                val m = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun strokesToBitmap(strokes: List<DrawingStroke>): Bitmap {
        val valid = strokes.filter { it.tool != ToolType.ERASER && it.tool != ToolType.LASSO && it.points.size >= 2 }
        if (valid.isEmpty()) {
            return Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        }

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        valid.forEach { st ->
            st.points.forEach { p ->
                minX = min(minX, p.x)
                minY = min(minY, p.y)
                maxX = max(maxX, p.x)
                maxY = max(maxY, p.y)
            }
        }

        val srcW = (maxX - minX).coerceAtLeast(10f)
        val srcH = (maxY - minY).coerceAtLeast(10f)
        val padding = 80f
        val targetMax = 1000f
        val scale = (targetMax / max(srcW, srcH)).coerceIn(0.5f, 3.0f)

        val outW = (srcW * scale + padding * 2).toInt().coerceIn(320, 1400)
        val outH = (srcH * scale + padding * 2).toInt().coerceIn(220, 1400)

        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.BLACK
        }

        valid.forEach { stroke ->
            paint.strokeWidth = (stroke.strokeWidth * scale).coerceIn(8f, 16f)
            val path = Path()
            val first = stroke.points.first()
            path.moveTo((first.x - minX) * scale + padding, (first.y - minY) * scale + padding)
            for (i in 1 until stroke.points.size) {
                val prev = stroke.points[i - 1]
                val curr = stroke.points[i]
                val px = (prev.x - minX) * scale + padding
                val py = (prev.y - minY) * scale + padding
                val cx = (curr.x - minX) * scale + padding
                val cy = (curr.y - minY) * scale + padding
                path.quadTo(px, py, (px + cx) / 2f, (py + cy) / 2f)
            }
            canvas.drawPath(path, paint)
        }
        return bitmap
    }
}
