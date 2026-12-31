package com.pixfix.pixscan

import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions

data class ScanRecord(
    val id: String,
    val title: String,
    val pdfFileName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val createdAt: Long,
    val folder: String = DEFAULT_FOLDER,
    val starred: Boolean = false,
    val ocrSnippet: String = ""
) {
    companion object {
        const val DEFAULT_FOLDER = "All Docs"
    }
}

data class SignatureRecord(
    val id: String,
    val name: String,
    val fileName: String,
    val createdAt: Long
)

enum class FilterMode(val label: String) {
    ORIGINAL("Original"),
    MAGIC_COLOR("Magic Color"),
    BW("B&W"),
    GRAYSCALE("Grayscale"),
    LIGHTEN("Lighten")
}

enum class CompressPreset(val label: String, val subtitle: String, val maxDim: Int, val quality: Int) {
    LIGHT("Light", "Best sharpness · ~20% smaller", 1650, 80),
    BALANCED("Balanced", "Recommended · ~50% smaller", 1240, 60),
    MAX("Small File", "Email & form ready · ~75% smaller", 900, 42)
}

enum class MainTab(val label: String) {
    HOME("Home"),
    FILES("Files"),
    TOOLS("Tools"),
    ME("Me")
}

enum class SortOption(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    NAME("Name A-Z"),
    SIZE("Largest")
}

enum class ScanPurpose {
    SMART_SCAN,
    ID_CARD,
    APPEND_TO_DOC,
    DIRECT_OCR
}

data class AppSettings(
    val scannerMode: Int = GmsDocumentScannerOptions.SCANNER_MODE_FULL,
    val defaultCompress: CompressPreset = CompressPreset.BALANCED,
    val isGridView: Boolean = true,
    val defaultWatermark: String = "FOR KYC ONLY"
)

sealed class AppScreen {
    data object Main : AppScreen()
    data class DocDetail(val docId: String) : AppScreen()
    data class PageEditor(val docId: String, val pageIndex: Int) : AppScreen()
    data class SignaturePad(val docId: String, val pageIndex: Int) : AppScreen()
    data class OcrResult(val docId: String?, val title: String, val text: String) : AppScreen()
}
