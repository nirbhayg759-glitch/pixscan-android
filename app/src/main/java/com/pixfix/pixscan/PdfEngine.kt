package com.pixfix.pixscan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object PdfEngine {
    // Standard A4 portrait at 150 DPI equivalent ratio
    private const val A4_WIDTH = 1240
    private const val A4_HEIGHT = 1754

    fun getPageCount(pdfFile: File): Int {
        if (!pdfFile.exists()) return 0
        return runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    fun renderPage(pdfFile: File, pageIndex: Int, maxDim: Int = 1400): Bitmap? {
        if (!pdfFile.exists()) return null
        return runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
                    val page = renderer.openPage(pageIndex)
                    try {
                        val srcW = page.width.coerceAtLeast(1)
                        val srcH = page.height.coerceAtLeast(1)
                        val scale = maxDim.toFloat() / max(srcW, srcH).toFloat()
                        val w = (srcW * scale).roundToInt().coerceAtLeast(1)
                        val h = (srcH * scale).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    } finally {
                        page.close()
                    }
                }
            }
        }.getOrNull()
    }

    fun renderThumbnailIfMissing(pdfFile: File, thumbFile: File, maxDim: Int = 420): Bitmap? {
        if (thumbFile.exists() && thumbFile.length() > 0L) {
            return BitmapFactory.decodeFile(thumbFile.absolutePath)
        }
        val bmp = renderPage(pdfFile, 0, maxDim) ?: return null
        runCatching {
            thumbFile.parentFile?.mkdirs()
            thumbFile.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }
        }
        return bmp
    }

    fun decodeUriBitmap(context: Context, uri: Uri, maxDim: Int = 1650): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val srcMax = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (srcMax / (sample * 2) >= maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val rotation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            val oriented = if (rotation != 0f) rotateBitmap(decoded, rotation) else decoded
            if (oriented !== decoded) decoded.recycle()
            scaleDownIfNeeded(oriented, maxDim)
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val m = max(src.width, src.height)
        if (m <= maxDim) return src
        val ratio = maxDim.toFloat() / m.toFloat()
        val dst = Bitmap.createScaledBitmap(
            src,
            (src.width * ratio).roundToInt().coerceAtLeast(1),
            (src.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
        if (dst !== src) src.recycle()
        return dst
    }

    fun rotateBitmap(src: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    fun applyFilter(src: Bitmap, mode: FilterMode): Bitmap {
        if (mode == FilterMode.ORIGINAL) return src.copy(Bitmap.Config.ARGB_8888, false)
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val cm = when (mode) {
            FilterMode.ORIGINAL -> ColorMatrix()
            FilterMode.MAGIC_COLOR -> {
                // CamScanner-style Magic Color: whiter paper + crisp saturated ink
                val sat = ColorMatrix().apply { setSaturation(1.22f) }
                val contrast = 1.32f
                val bright = -24f
                val bc = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, bright,
                        0f, contrast, 0f, 0f, bright,
                        0f, 0f, contrast, 0f, bright,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                sat.postConcat(bc)
                sat
            }
            FilterMode.BW -> {
                // Crisp high-contrast B&W document look
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val contrast = 2.1f
                val bright = -140f
                val bc = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, bright,
                        0f, contrast, 0f, 0f, bright,
                        0f, 0f, contrast, 0f, bright,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                gray.postConcat(bc)
                gray
            }
            FilterMode.GRAYSCALE -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val contrast = 1.18f
                val bright = -10f
                val bc = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, bright,
                        0f, contrast, 0f, 0f, bright,
                        0f, 0f, contrast, 0f, bright,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                gray.postConcat(bc)
                gray
            }
            FilterMode.LIGHTEN -> {
                ColorMatrix(
                    floatArrayOf(
                        1.15f, 0f, 0f, 0f, 24f,
                        0f, 1.15f, 0f, 0f, 24f,
                        0f, 0f, 1.15f, 0f, 24f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
        }

        paint.colorFilter = ColorMatrixColorFilter(cm)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun reencodeJpeg(bmp: Bitmap, quality: Int): Bitmap {
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(25, 95), baos)
        val bytes = baos.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: bmp
    }

    private fun drawBitmapAsPdfPage(doc: PdfDocument, pageNum: Int, bitmap: Bitmap, jpegQuality: Int, fitA4: Boolean = false) {
        val compressed = reencodeJpeg(bitmap, jpegQuality)
        val pageW = if (fitA4) A4_WIDTH else compressed.width.coerceAtLeast(1)
        val pageH = if (fitA4) A4_HEIGHT else compressed.height.coerceAtLeast(1)
        val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
        val page = doc.startPage(info)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        if (fitA4) {
            val margin = 36f
            val availW = pageW - margin * 2f
            val availH = pageH - margin * 2f
            val scale = min(availW / compressed.width.toFloat(), availH / compressed.height.toFloat())
            val drawW = compressed.width * scale
            val drawH = compressed.height * scale
            val left = (pageW - drawW) / 2f
            val top = (pageH - drawH) / 2f
            canvas.drawBitmap(compressed, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawBitmap(compressed, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        doc.finishPage(page)
        if (compressed !== bitmap) compressed.recycle()
    }

    fun imagesToPdf(
        context: Context,
        uris: List<Uri>,
        outputFile: File,
        filterMode: FilterMode = FilterMode.MAGIC_COLOR,
        jpegQuality: Int = 78
    ): Boolean {
        if (uris.isEmpty()) return false
        return runCatching {
            val doc = PdfDocument()
            var count = 0
            uris.forEach { uri ->
                val raw = decodeUriBitmap(context, uri, 1550) ?: return@forEach
                val filtered = applyFilter(raw, filterMode)
                if (filtered !== raw) raw.recycle()
                count++
                drawBitmapAsPdfPage(doc, count, filtered, jpegQuality, fitA4 = true)
                filtered.recycle()
            }
            if (count == 0) {
                doc.close()
                return false
            }
            outputFile.parentFile?.mkdirs()
            outputFile.outputStream().use { doc.writeTo(it) }
            doc.close()
            true
        }.getOrDefault(false)
    }

    /**
     * Classic CamScanner 2-in-1 ID Card Mode:
     * Places Front & Back nicely centered on a single crisp A4 PDF page with subtle cut frames.
     */
    fun idCardPdfToA4(sourceScanPdf: File, outputFile: File): Boolean {
        if (!sourceScanPdf.exists()) return false
        return runCatching {
            val count = getPageCount(sourceScanPdf)
            if (count <= 0) return false
            val front = renderPage(sourceScanPdf, 0, 1200) ?: return false
            val back = if (count >= 2) renderPage(sourceScanPdf, 1, 1200) else null

            val doc = PdfDocument()
            val info = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
            val page = doc.startPage(info)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
            }

            fun drawCardSlot(bmp: Bitmap, centerY: Float, label: String) {
                val maxW = A4_WIDTH * 0.72f
                val maxH = A4_HEIGHT * 0.34f
                val scale = min(maxW / bmp.width.toFloat(), maxH / bmp.height.toFloat())
                val w = bmp.width * scale
                val h = bmp.height * scale
                val rect = RectF(
                    (A4_WIDTH - w) / 2f,
                    centerY - h / 2f,
                    (A4_WIDTH + w) / 2f,
                    centerY + h / 2f
                )
                val padRect = RectF(rect.left - 16f, rect.top - 16f, rect.right + 16f, rect.bottom + 16f)
                canvas.drawRoundRect(padRect, 18f, 18f, framePaint)
                canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.drawText(label, A4_WIDTH / 2f, padRect.bottom + 36f, labelPaint)
            }

            if (back != null) {
                drawCardSlot(front, A4_HEIGHT * 0.29f, "FRONT SIDE")
                drawCardSlot(back, A4_HEIGHT * 0.71f, "BACK SIDE")
                back.recycle()
            } else {
                drawCardSlot(front, A4_HEIGHT * 0.50f, "ID CARD")
            }
            front.recycle()

            doc.finishPage(page)
            outputFile.parentFile?.mkdirs()
            outputFile.outputStream().use { doc.writeTo(it) }
            doc.close()
            true
        }.getOrDefault(false)
    }

    fun mergePdfs(
        sourceFiles: List<File>,
        outputFile: File,
        maxDim: Int = 1400,
        jpegQuality: Int = 78
    ): Boolean {
        if (sourceFiles.isEmpty()) return false
        return runCatching {
            val doc = PdfDocument()
            var pageNum = 0
            sourceFiles.forEach { pdf ->
                if (!pdf.exists()) return@forEach
                val count = getPageCount(pdf)
                for (i in 0 until count) {
                    val bmp = renderPage(pdf, i, maxDim) ?: continue
                    pageNum++
                    drawBitmapAsPdfPage(doc, pageNum, bmp, jpegQuality)
                    bmp.recycle()
                }
            }
            if (pageNum == 0) {
                doc.close()
                return false
            }
            outputFile.parentFile?.mkdirs()
            outputFile.outputStream().use { doc.writeTo(it) }
            doc.close()
            true
        }.getOrDefault(false)
    }

    fun transformPdfPages(
        sourcePdf: File,
        outputFile: File,
        maxDim: Int = 1450,
        jpegQuality: Int = 78,
        orderIndices: List<Int>? = null,
        transform: (pageIndex: Int, bmp: Bitmap) -> Bitmap
    ): Boolean {
        if (!sourcePdf.exists()) return false
        return runCatching {
            val count = getPageCount(sourcePdf)
            val indices = orderIndices ?: (0 until count).toList()
            if (indices.isEmpty()) return false
            val doc = PdfDocument()
            var outPage = 0
            indices.forEach { idx ->
                val raw = renderPage(sourcePdf, idx, maxDim) ?: return@forEach
                val processed = transform(idx, raw)
                outPage++
                drawBitmapAsPdfPage(doc, outPage, processed, jpegQuality)
                if (processed !== raw) processed.recycle()
                raw.recycle()
            }
            if (outPage == 0) {
                doc.close()
                return false
            }
            outputFile.parentFile?.mkdirs()
            outputFile.outputStream().use { doc.writeTo(it) }
            doc.close()
            true
        }.getOrDefault(false)
    }

    fun compressPdf(sourcePdf: File, outputFile: File, preset: CompressPreset): Boolean {
        return transformPdfPages(
            sourcePdf = sourcePdf,
            outputFile = outputFile,
            maxDim = preset.maxDim,
            jpegQuality = preset.quality
        ) { _, bmp -> bmp }
    }

    fun rotatePage(sourcePdf: File, pageIndex: Int, degrees: Float, outputFile: File): Boolean {
        return transformPdfPages(sourcePdf, outputFile) { idx, bmp ->
            if (idx == pageIndex) rotateBitmap(bmp, degrees) else bmp
        }
    }

    fun applyFilterToPage(sourcePdf: File, pageIndex: Int, mode: FilterMode, outputFile: File): Boolean {
        return transformPdfPages(sourcePdf, outputFile) { idx, bmp ->
            if (idx == pageIndex) applyFilter(bmp, mode) else bmp
        }
    }

    fun applyFilterToAll(sourcePdf: File, mode: FilterMode, outputFile: File): Boolean {
        return transformPdfPages(sourcePdf, outputFile) { _, bmp ->
            applyFilter(bmp, mode)
        }
    }

    fun deletePage(sourcePdf: File, removeIndex: Int, outputFile: File): Boolean {
        val count = getPageCount(sourcePdf)
        if (count <= 1) return false
        val keep = (0 until count).filter { it != removeIndex }
        return transformPdfPages(sourcePdf, outputFile, orderIndices = keep) { _, bmp -> bmp }
    }

    fun movePage(sourcePdf: File, fromIndex: Int, toIndex: Int, outputFile: File): Boolean {
        val count = getPageCount(sourcePdf)
        if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) return false
        val list = (0 until count).toMutableList()
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        return transformPdfPages(sourcePdf, outputFile, orderIndices = list) { _, bmp -> bmp }
    }

    fun stampSignatureOnPage(
        sourcePdf: File,
        pageIndex: Int,
        signatureBitmap: Bitmap,
        normCenterX: Float,
        normCenterY: Float,
        normWidth: Float,
        outputFile: File
    ): Boolean {
        return transformPdfPages(sourcePdf, outputFile) { idx, bmp ->
            if (idx != pageIndex) return@transformPdfPages bmp
            val copy = bmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(copy)
            val targetW = (copy.width * normWidth).coerceIn(copy.width * 0.12f, copy.width * 0.78f)
            val aspect = signatureBitmap.height.toFloat() / signatureBitmap.width.coerceAtLeast(1).toFloat()
            val targetH = targetW * aspect
            val cx = copy.width * normCenterX
            val cy = copy.height * normCenterY
            val dst = RectF(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)
            canvas.drawBitmap(signatureBitmap, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            copy
        }
    }

    fun applyWatermark(sourcePdf: File, watermarkText: String, outputFile: File): Boolean {
        val clean = watermarkText.trim()
        if (clean.isEmpty()) return false
        return transformPdfPages(sourcePdf, outputFile) { _, bmp ->
            val copy = bmp.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(copy)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(58, 15, 118, 110) // Subtle translucent teal KYC stamp
                textSize = (copy.width * 0.052f).coerceIn(28f, 80f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.rotate(-32f, copy.width / 2f, copy.height / 2f)
            val stepY = copy.height * 0.24f
            val stepX = copy.width * 0.72f
            var y = -copy.height * 0.4f
            while (y < copy.height * 1.4f) {
                var x = -copy.width * 0.3f
                while (x < copy.width * 1.3f) {
                    canvas.drawText(clean, x, y, paint)
                    x += stepX
                }
                y += stepY
            }
            canvas.restore()
            copy
        }
    }

    fun exportPagesAsJpgs(context: Context, record: ScanRecord): List<File> {
        val pdf = ScanStorage.pdfFile(context, record)
        val count = getPageCount(pdf)
        val dir = ScanStorage.exportsDir(context)
        val safeTitle = record.title.replace(Regex("[^a-zA-Z0-9_-]+"), "_").take(30).ifEmpty { "PixScan" }
        return buildList {
            for (i in 0 until count) {
                val bmp = renderPage(pdf, i, 1500) ?: continue
                val out = File(dir, "${safeTitle}_p${i + 1}.jpg")
                runCatching {
                    out.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                    add(out)
                }
                bmp.recycle()
            }
        }
    }

    suspend fun extractTextFromBitmap(bitmap: Bitmap): Result<String> =
        suspendCancellableCoroutine { cont ->
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val image = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(Result.success(result.text.trim()))
                }
                .addOnFailureListener { e ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(Result.failure(e))
                }
        }
}
