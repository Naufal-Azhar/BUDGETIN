package com.myduit.app.data

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.myduit.app.intelligence.parser.ReceiptBounds
import com.myduit.app.intelligence.parser.ReceiptLine
import com.myduit.app.intelligence.parser.ReceiptParser
import com.myduit.app.intelligence.parser.ReceiptScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Local OCR adapter. The result stays in memory for review. */
internal object ReceiptOcr {
    suspend fun scan(ctx: Context, uri: Uri): ReceiptScanResult = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(ctx, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val result = Tasks.await(recognizer.process(image))
            val lines = result.textBlocks.flatMap { block ->
                block.lines.map { line ->
                    ReceiptLine(
                        line.text,
                        line.boundingBox?.let { ReceiptBounds(it.left, it.top, it.right, it.bottom) }
                    )
                }
            }
            ReceiptParser.parse(result.text, lines)
        } finally {
            recognizer.close()
        }
    }
}
