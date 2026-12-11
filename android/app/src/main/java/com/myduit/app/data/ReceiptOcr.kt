package com.myduit.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.ExifInterface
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
        recognize(InputImage.fromFilePath(ctx, uri))
    }

    suspend fun scanStored(ctx: Context, path: String): ReceiptScanResult = withContext(Dispatchers.IO) {
        val data = PhotoStore.load(ctx, path)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, options)
        val largest = maxOf(options.outWidth, options.outHeight)
        require(largest > 0) { "Format foto tidak dapat dibaca" }
        options.inSampleSize = 1
        while (largest / options.inSampleSize > 4096) options.inSampleSize *= 2
        options.inJustDecodeBounds = false
        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(data, 0, data.size, options))
        try {
            val orientation = runCatching {
                ExifInterface(data.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
            }.getOrDefault(1)
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSVERSE -> 90
                ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
                ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSPOSE -> 270
                else -> 0
            }
            recognize(InputImage.fromBitmap(bitmap, degrees))
        } finally {
            bitmap.recycle()
        }
    }

    private fun recognize(image: InputImage): ReceiptScanResult {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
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
