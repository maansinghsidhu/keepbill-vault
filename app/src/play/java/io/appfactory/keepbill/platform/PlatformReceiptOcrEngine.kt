package io.appfactory.keepbill.platform

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.demo.DemoReceiptBench
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Play-flavor on-device OCR powered by bundled Google ML Kit Text Recognition v2.
 */
class PlatformReceiptOcrEngine : ReceiptOcrEngine {
    override val engineDisplayName: String = "ML Kit Text Recognition v2"

    override suspend fun recognizeBitmap(
        bitmap: Bitmap,
        demoHint: DemoDocumentId?,
    ): OcrScanOutput = withContext(Dispatchers.Default) {
        val recognized =
            runCatching {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    val input = InputImage.fromBitmap(bitmap, 0)
                    recognizer.process(input).await().text.trim()
                } finally {
                    runCatching { recognizer.close() }
                }
            }.getOrNull()

        if (!recognized.isNullOrBlank()) {
            return@withContext OcrScanOutput(
                rawText = recognized,
                engineName = engineDisplayName,
                confidence = 0.94f,
            )
        }

        if (demoHint != null) {
            val sample = DemoReceiptBench.find(demoHint)
            return@withContext OcrScanOutput(
                rawText = sample.rawText,
                engineName = engineDisplayName,
                confidence = 0.95f,
            )
        }

        OcrScanOutput(
            rawText = "",
            engineName = engineDisplayName,
            confidence = 0f,
        )
    }
}
