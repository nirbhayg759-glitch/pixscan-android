package com.scanveda.app

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScanStorage {
    private const val SCANS_DIR = "scans"
    private const val SIG_DIR = "signatures"
    private const val INDEX_FILE = "index.json"
    private const val FOLDERS_FILE = "folders.json"
    private const val SIG_INDEX_FILE = "signatures.json"
    private const val PREFS = "scanveda_prefs"

    val defaultFolders = listOf("All Docs", "ID Cards", "Receipts", "Notes", "Work")

    private fun scansDir(context: Context): File =
        File(context.filesDir, SCANS_DIR).apply { if (!exists()) mkdirs() }

    private fun sigDir(context: Context): File =
        File(context.filesDir, SIG_DIR).apply { if (!exists()) mkdirs() }

    private fun thumbsDir(context: Context): File =
        File(context.cacheDir, "thumbs").apply { if (!exists()) mkdirs() }

    fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    private fun indexFile(context: Context): File = File(scansDir(context), INDEX_FILE)
    private fun foldersFile(context: Context): File = File(scansDir(context), FOLDERS_FILE)
    private fun sigIndexFile(context: Context): File = File(sigDir(context), SIG_INDEX_FILE)

    fun pdfFile(context: Context, record: ScanRecord): File =
        File(scansDir(context), record.pdfFileName)

    fun sigFile(context: Context, sig: SignatureRecord): File =
        File(sigDir(context), sig.fileName)

    fun thumbFile(context: Context, record: ScanRecord): File {
        val pdf = pdfFile(context, record)
        val stamp = if (pdf.exists()) "${pdf.lastModified()}_${pdf.length()}" else "0"
        return File(thumbsDir(context), "${record.id}_$stamp.jpg")
    }

    fun newTempPdfFile(context: Context, prefix: String = "tmp"): File =
        File(exportsDir(context), "${prefix}_${System.currentTimeMillis()}.pdf")

    fun loadAll(context: Context): List<ScanRecord> {
        val file = indexFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val record = ScanRecord(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        pdfFileName = o.getString("pdfFileName"),
                        pageCount = o.optInt("pageCount", 1),
                        sizeBytes = o.optLong("sizeBytes", 0L),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        folder = o.optString("folder", ScanRecord.DEFAULT_FOLDER),
                        starred = o.optBoolean("starred", false),
                        ocrSnippet = o.optString("ocrSnippet", "")
                    )
                    if (pdfFile(context, record).exists()) add(record)
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    private fun saveAll(context: Context, items: List<ScanRecord>) {
        val arr = JSONArray()
        items.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("pdfFileName", r.pdfFileName)
                    put("pageCount", r.pageCount)
                    put("sizeBytes", r.sizeBytes)
                    put("createdAt", r.createdAt)
                    put("folder", r.folder)
                    put("starred", r.starred)
                    put("ocrSnippet", r.ocrSnippet)
                }
            )
        }
        indexFile(context).writeText(arr.toString())
    }

    fun importPdf(
        context: Context,
        sourceUri: Uri,
        pageCountHint: Int = 1,
        titlePrefix: String = "ScanVeda",
        folder: String = ScanRecord.DEFAULT_FOLDER
    ): ScanRecord? {
        val now = System.currentTimeMillis()
        val id = "scan_$now"
        val stamp = SimpleDateFormat("dd MMM HHmm", Locale.getDefault()).format(Date(now))
        val fileName = "$id.pdf"
        val dest = File(scansDir(context), fileName)

        val copied = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } != null
        }.getOrDefault(false)

        if (!copied || !dest.exists() || dest.length() == 0L) {
            dest.delete()
            return null
        }

        val realPages = PdfEngine.getPageCount(dest).coerceAtLeast(pageCountHint.coerceAtLeast(1))
        val record = ScanRecord(
            id = id,
            title = "$titlePrefix $stamp",
            pdfFileName = fileName,
            pageCount = realPages,
            sizeBytes = dest.length(),
            createdAt = now,
            folder = folder
        )
        saveAll(context, listOf(record) + loadAll(context))
        return record
    }

    fun saveGeneratedPdf(
        context: Context,
        tempPdf: File,
        title: String,
        folder: String = ScanRecord.DEFAULT_FOLDER
    ): ScanRecord? {
        if (!tempPdf.exists() || tempPdf.length() == 0L) return null
        val now = System.currentTimeMillis()
        val id = "scan_${now}_${(100..999).random()}"
        val fileName = "$id.pdf"
        val dest = File(scansDir(context), fileName)
        runCatching {
            tempPdf.copyTo(dest, overwrite = true)
            tempPdf.delete()
        }.onFailure {
            dest.delete()
            return null
        }
        val realPages = PdfEngine.getPageCount(dest).coerceAtLeast(1)
        val record = ScanRecord(
            id = id,
            title = title.trim().ifEmpty { "ScanVeda Doc" },
            pdfFileName = fileName,
            pageCount = realPages,
            sizeBytes = dest.length(),
            createdAt = now,
            folder = folder
        )
        saveAll(context, listOf(record) + loadAll(context))
        return record
    }

    fun replaceRecordPdf(context: Context, recordId: String, updatedTempPdf: File): ScanRecord? {
        if (!updatedTempPdf.exists() || updatedTempPdf.length() == 0L) return null
        val all = loadAll(context)
        val existing = all.firstOrNull { it.id == recordId } ?: return null
        val dest = pdfFile(context, existing)
        val ok = runCatching {
            val backup = File(dest.parentFile, "${dest.name}.bak")
            if (dest.exists()) dest.copyTo(backup, overwrite = true)
            updatedTempPdf.copyTo(dest, overwrite = true)
            updatedTempPdf.delete()
            backup.delete()
            true
        }.getOrDefault(false)
        if (!ok) return null

        val newPages = PdfEngine.getPageCount(dest).coerceAtLeast(1)
        val updated = existing.copy(pageCount = newPages, sizeBytes = dest.length())
        saveAll(context, all.map { if (it.id == recordId) updated else it })
        return updated
    }

    fun rename(context: Context, id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        saveAll(context, loadAll(context).map { if (it.id == id) it.copy(title = clean) else it })
    }

    fun moveToFolder(context: Context, id: String, folder: String) {
        saveAll(context, loadAll(context).map { if (it.id == id) it.copy(folder = folder) else it })
    }

    fun toggleStar(context: Context, id: String) {
        saveAll(context, loadAll(context).map { if (it.id == id) it.copy(starred = !it.starred) else it })
    }

    fun saveOcrText(context: Context, id: String, text: String) {
        val snippet = text.trim().take(400)
        saveAll(context, loadAll(context).map { if (it.id == id) it.copy(ocrSnippet = snippet) else it })
    }

    fun delete(context: Context, record: ScanRecord) {
        pdfFile(context, record).delete()
        thumbsDir(context).listFiles { f -> f.name.startsWith("${record.id}_") }?.forEach { it.delete() }
        saveAll(context, loadAll(context).filterNot { it.id == record.id })
    }

    // Folders
    fun loadFolders(context: Context): List<String> {
        val f = foldersFile(context)
        if (!f.exists()) return defaultFolders
        return runCatching {
            val arr = JSONArray(f.readText())
            val custom = buildList {
                for (i in 0 until arr.length()) {
                    val name = arr.optString(i).trim()
                    if (name.isNotEmpty()) add(name)
                }
            }
            (defaultFolders + custom).distinct()
        }.getOrDefault(defaultFolders)
    }

    fun addFolder(context: Context, name: String): List<String> {
        val clean = name.trim()
        val current = loadFolders(context)
        if (clean.isEmpty() || current.any { it.equals(clean, ignoreCase = true) }) return current
        val updated = current + clean
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        foldersFile(context).writeText(arr.toString())
        return updated
    }

    // Signatures Vault
    fun loadSignatures(context: Context): List<SignatureRecord> {
        val f = sigIndexFile(context)
        if (!f.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val s = SignatureRecord(
                        id = o.getString("id"),
                        name = o.optString("name", "Signature"),
                        fileName = o.getString("fileName"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                    if (sigFile(context, s).exists()) add(s)
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    fun saveSignature(context: Context, bitmap: Bitmap, name: String = "My Signature"): SignatureRecord? {
        val now = System.currentTimeMillis()
        val id = "sig_$now"
        val fileName = "$id.png"
        val dest = File(sigDir(context), fileName)
        val ok = runCatching {
            dest.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }.getOrDefault(false)
        if (!ok) return null

        val record = SignatureRecord(id, name.trim().ifEmpty { "Signature" }, fileName, now)
        val updated = listOf(record) + loadSignatures(context)
        val arr = JSONArray()
        updated.forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("name", it.name)
                    put("fileName", it.fileName)
                    put("createdAt", it.createdAt)
                }
            )
        }
        sigIndexFile(context).writeText(arr.toString())
        return record
    }

    fun deleteSignature(context: Context, sig: SignatureRecord) {
        sigFile(context, sig).delete()
        val updated = loadSignatures(context).filterNot { it.id == sig.id }
        val arr = JSONArray()
        updated.forEach {
            arr.put(
                JSONObject().apply {
                    put("id", it.id)
                    put("name", it.name)
                    put("fileName", it.fileName)
                    put("createdAt", it.createdAt)
                }
            )
        }
        sigIndexFile(context).writeText(arr.toString())
    }

    // Settings
    fun loadSettings(context: Context): AppSettings {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val compressName = sp.getString("default_compress", CompressPreset.BALANCED.name)
        val preset = runCatching { CompressPreset.valueOf(compressName ?: "") }
            .getOrDefault(CompressPreset.BALANCED)
        return AppSettings(
            scannerMode = sp.getInt("scanner_mode", GmsDocumentScannerOptions.SCANNER_MODE_FULL),
            defaultCompress = preset,
            isGridView = sp.getBoolean("is_grid_view", true),
            defaultWatermark = sp.getString("default_watermark", "FOR KYC ONLY") ?: "FOR KYC ONLY"
        )
    }

    fun saveSettings(context: Context, settings: AppSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("scanner_mode", settings.scannerMode)
            .putString("default_compress", settings.defaultCompress.name)
            .putBoolean("is_grid_view", settings.isGridView)
            .putString("default_watermark", settings.defaultWatermark)
            .apply()
    }

    fun cacheSizeBytes(context: Context): Long {
        val thumbBytes = thumbsDir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val exportBytes = exportsDir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return thumbBytes + exportBytes
    }

    fun clearCache(context: Context) {
        thumbsDir(context).listFiles()?.forEach { it.delete() }
        exportsDir(context).listFiles()?.forEach { it.delete() }
    }
}
