package com.pixfix.pixscan

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ScanRecord(
    val id: String,
    val title: String,
    val pdfFileName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val createdAt: Long
)

object ScanStorage {
    private const val SCANS_DIR = "scans"
    private const val INDEX_FILE = "index.json"

    private fun scansDir(context: Context): File {
        val dir = File(context.filesDir, SCANS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun indexFile(context: Context): File = File(scansDir(context), INDEX_FILE)

    fun pdfFile(context: Context, record: ScanRecord): File =
        File(scansDir(context), record.pdfFileName)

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
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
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
                }
            )
        }
        indexFile(context).writeText(arr.toString())
    }

    fun importPdf(context: Context, sourceUri: Uri, pageCount: Int): ScanRecord? {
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

        if (!copied || !dest.exists()) return null

        val record = ScanRecord(
            id = id,
            title = "Scan $stamp",
            pdfFileName = fileName,
            pageCount = pageCount.coerceAtLeast(1),
            sizeBytes = dest.length(),
            createdAt = now
        )
        saveAll(context, listOf(record) + loadAll(context))
        return record
    }

    fun rename(context: Context, id: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        val updated = loadAll(context).map { if (it.id == id) it.copy(title = clean) else it }
        saveAll(context, updated)
    }

    fun delete(context: Context, record: ScanRecord) {
        pdfFile(context, record).delete()
        val updated = loadAll(context).filterNot { it.id == record.id }
        saveAll(context, updated)
    }
}
