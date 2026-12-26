package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.ModelBundleEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class GgufHeaderInfo(
    val valid: Boolean,
    val version: Int,
    val tensorCount: Long,
    val kvCount: Long
)

object ModelScanner {
    private val GGUF_MAGIC = byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte())

    suspend fun scanSafFolder(context: Context, treeUri: Uri): List<ModelBundleEntity> = withContext(Dispatchers.IO) {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        data class RawEntry(
            val uri: Uri,
            val name: String,
            val size: Long,
            val header: GgufHeaderInfo
        )

        val entries = mutableListOf<RawEntry>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            while (cursor.moveToNext()) {
                val childDocId = cursor.getString(idIdx) ?: continue
                val name = cursor.getString(nameIdx) ?: continue
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                if (!name.endsWith(".gguf", ignoreCase = true) && !name.endsWith(".bin", ignoreCase = true)) continue
                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childDocId)
                val header = if (name.endsWith(".gguf", ignoreCase = true)) {
                    readGgufHeader(context, fileUri)
                } else {
                    GgufHeaderInfo(valid = false, version = 0, tensorCount = 0L, kvCount = 0L)
                }
                entries.add(RawEntry(fileUri, name, size, header))
            }
        }

        val grouped = entries.groupBy { normalizeBundleName(it.name) }
        grouped.entries.mapIndexed { idx, (bundleName, files) ->
            val primary = files.firstOrNull { it.header.valid } ?: files.first()
            ModelBundleEntity(
                id = "${bundleName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_$idx",
                bundleName = bundleName,
                folderUri = treeUri.toString(),
                fileNamesCsv = files.joinToString(",") { it.name },
                totalBytes = files.sumOf { it.size },
                ggufVersion = primary.header.version,
                tensorCount = files.sumOf { it.header.tensorCount },
                hasPleShard = files.any { it.name.contains("00002-of-00002", true) || it.name.contains("ple", true) },
                hasMmproj = files.any { it.name.contains("mmproj", true) },
                hasLora = files.any { it.name.contains("lora", true) },
                isActive = idx == 0
            )
        }
    }

    private fun readGgufHeader(context: Context, uri: Uri): GgufHeaderInfo {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(24)
                var readTotal = 0
                while (readTotal < header.size) {
                    val r = stream.read(header, readTotal, header.size - readTotal)
                    if (r <= 0) break
                    readTotal += r
                }
                if (readTotal < 24) return GgufHeaderInfo(false, 0, 0L, 0L)
                val magicMatch = header[0] == GGUF_MAGIC[0] &&
                    header[1] == GGUF_MAGIC[1] &&
                    header[2] == GGUF_MAGIC[2] &&
                    header[3] == GGUF_MAGIC[3]
                if (!magicMatch) return GgufHeaderInfo(false, 0, 0L, 0L)
                val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
                buf.position(4)
                val version = buf.int
                val tensorCount = buf.long
                val kvCount = buf.long
                GgufHeaderInfo(true, version, tensorCount, kvCount)
            } ?: GgufHeaderInfo(false, 0, 0L, 0L)
        }.getOrDefault(GgufHeaderInfo(false, 0, 0L, 0L))
    }

    private fun normalizeBundleName(fileName: String): String {
        return fileName
            .removeSuffix(".gguf")
            .removeSuffix(".GGUF")
            .removeSuffix(".bin")
            .replace(Regex("-0000\\d+-of-0000\\d+"), "")
            .replace(Regex("^mmproj-", RegexOption.IGNORE_CASE), "")
            .replace(Regex("-Repair-LoRA$", RegexOption.IGNORE_CASE), "")
            .trim()
    }
}
