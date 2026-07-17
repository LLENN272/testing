package com.mangatranslator.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.toRectF
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * Everything needed to turn a screenshot into a "translated overlay" bitmap:
 * transparent everywhere, except a white box + English text drawn exactly
 * where Japanese text was detected. Runs entirely on-device — no server,
 * no per-call cost, no daily limit. The trade-off against the browser
 * extension's pipeline is that this is general-purpose OCR rather than a
 * manga-tuned model, so it reads clean printed dialogue well but may miss
 * stylized SFX text or unusual fonts.
 */
class TranslationEngine {

    private val recognizer = TextRecognition.getClient(
        JapaneseTextRecognizerOptions.Builder().build()
    )

    private val translator = Translation.getClient(
        TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.JAPANESE)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
    )

    private var modelReady = false

    /** Downloads the small on-device JA->EN model once (needs Wi-Fi/data the first time only). */
    suspend fun ensureModelDownloaded() {
        if (modelReady) return
        translator.downloadModelIfNeeded().await()
        modelReady = true
    }

    /**
     * Returns a transparent bitmap the same size as [screenshot], with a
     * white box + translated English text drawn over every detected
     * Japanese text block. Returns null if no text was found.
     */
    suspend fun translateToOverlay(screenshot: Bitmap): Bitmap? {
        ensureModelDownloaded()

        val image = InputImage.fromBitmap(screenshot, 0)
        val visionText = recognizer.process(image).await()

        if (visionText.textBlocks.isEmpty()) return null

        val overlay = Bitmap.createBitmap(
            screenshot.width, screenshot.height, Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(overlay)

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
        }

        var anyDrawn = false

        for (block in visionText.textBlocks) {
            val box = block.boundingBox ?: continue
            val original = block.text.trim()
            if (original.isEmpty()) continue

            val translated = try {
                translator.translate(original).await()
            } catch (e: Exception) {
                continue
            }
            if (translated.isBlank()) continue

            val rect = box.toRectF()
            // small padding so the white box fully covers the original glyphs
            rect.inset(-6f, -6f)
            canvas.drawRoundRect(rect, 10f, 10f, boxPaint)

            drawFittedText(canvas, translated, rect, textPaint)
            anyDrawn = true
        }

        return if (anyDrawn) overlay else null
    }

    /** Draws [text] centered in [rect], wrapping and shrinking the font size to fit. */
    private fun drawFittedText(canvas: Canvas, text: String, rect: RectF, paint: Paint) {
        var fontSize = rect.height() * 0.35f
        val minFontSize = 18f
        val words = text.split(" ")

        while (fontSize >= minFontSize) {
            paint.textSize = fontSize
            val lines = wrapText(words, paint, rect.width() - 12f)
            val lineHeight = paint.fontSpacing
            val totalHeight = lineHeight * lines.size
            if (totalHeight <= rect.height() - 8f) {
                var y = rect.centerY() - totalHeight / 2f + lineHeight * 0.8f
                for (line in lines) {
                    canvas.drawText(line, rect.centerX(), y, paint)
                    y += lineHeight
                }
                return
            }
            fontSize -= 2f
        }

        // Fallback: draw at the smallest size even if it overflows slightly,
        // rather than showing nothing.
        paint.textSize = minFontSize
        val lines = wrapText(words, paint, rect.width() - 12f)
        var y = rect.top + paint.fontSpacing
        for (line in lines) {
            canvas.drawText(line, rect.centerX(), y, paint)
            y += paint.fontSpacing
        }
    }

    private fun wrapText(words: List<String>, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "${current} $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    fun close() {
        recognizer.close()
        translator.close()
    }
}
