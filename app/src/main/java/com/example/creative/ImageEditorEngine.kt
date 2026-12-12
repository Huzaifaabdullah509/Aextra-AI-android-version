package com.example.creative

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF

enum class ImageEditOperation(val id: String, val label: String) {
    UPSCALE_2X("upscale_2x", "2x Upscale"),
    REMOVE_DARK_BG("remove_bg", "Transparent BG"),
    NEON_GRADE("neon_grade", "Neon Cyber"),
    WARM_CINEMA("warm_cinema", "Warm Film"),
    GRAYSCALE_NOIR("noir", "Noir Mono"),
    WATERMARK_BADGE("badge", "Brand Stamp")
}

/**
 * Real on-device Bitmap non-destructive Image Editing Engine for Aextra AI Creative Studio.
 * Performs upscaling, dark-chroma background removal, color grading, and brand stamping cleanly.
 */
object ImageEditorEngine {

    fun applyEdit(
        source: Bitmap,
        operation: ImageEditOperation,
        badgeLabel: String = "AEXTRA AI"
    ): Bitmap {
        return when (operation) {
            ImageEditOperation.UPSCALE_2X -> {
                val targetW = (source.width * 2).coerceIn(1, 2048)
                val targetH = (source.height * 2).coerceIn(1, 2048)
                Bitmap.createScaledBitmap(source, targetW, targetH, true)
            }
            ImageEditOperation.REMOVE_DARK_BG -> removeDarkBackground(source)
            ImageEditOperation.NEON_GRADE -> applyColorMatrix(
                source,
                ColorMatrix().apply {
                    setSaturation(1.45f)
                    val contrast = 1.18f
                    val translate = (-0.5f * contrast + 0.5f) * 255f
                    postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                contrast, 0f, 0f, 0f, translate - 10f,
                                0f, contrast * 1.05f, 0f, 0f, translate + 6f,
                                0f, 0f, contrast * 1.12f, 0f, translate + 16f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
            )
            ImageEditOperation.WARM_CINEMA -> applyColorMatrix(
                source,
                ColorMatrix(
                    floatArrayOf(
                        1.14f, 0.04f, 0f, 0f, 10f,
                        0.02f, 1.04f, 0f, 0f, 4f,
                        0f, 0f, 0.88f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            ImageEditOperation.GRAYSCALE_NOIR -> applyColorMatrix(
                source,
                ColorMatrix().apply {
                    setSaturation(0f)
                    postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                1.25f, 0f, 0f, 0f, -24f,
                                0f, 1.25f, 0f, 0f, -24f,
                                0f, 0f, 1.25f, 0f, -24f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
            )
            ImageEditOperation.WATERMARK_BADGE -> stampBrandBadge(source, badgeLabel)
        }
    }

    private fun applyColorMatrix(source: Bitmap, matrix: ColorMatrix): Bitmap {
        val out = Bitmap.createBitmap(source.width.coerceAtLeast(1), source.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun removeDarkBackground(source: Bitmap): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            val luma = (0.299f * r + 0.587f * g + 0.114f * b)
            val newAlpha = when {
                luma < 26f -> 0
                luma < 48f -> ((luma - 26f) / 22f * a).toInt().coerceIn(0, a)
                else -> a
            }
            pixels[i] = Color.argb(newAlpha, r, g, b)
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }

    private fun stampBrandBadge(source: Bitmap, label: String): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val pad = (out.width * 0.03f).coerceAtLeast(12f)
        val textSize = (out.width * 0.035f).coerceIn(14f, 44f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            this.textSize = textSize
            isFakeBoldText = true
        }
        val clean = label.trim().ifEmpty { "AEXTRA AI" }.uppercase()
        val textW = textPaint.measureText(clean)
        val boxW = textW + pad * 1.6f
        val boxH = textSize + pad
        val rect = RectF(
            out.width - boxW - pad,
            out.height - boxH - pad,
            out.width - pad,
            out.height - pad
        )
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 8, 16, 32)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
        canvas.drawText(clean, rect.left + pad * 0.8f, rect.bottom - pad * 0.45f, textPaint)
        return out
    }
}
