package com.vutaride.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import org.osmdroid.config.Configuration
import java.io.File
import java.util.Locale

/** Metadata for a locally imported MBTiles archive. */
data class OfflineMapPack(
    val fileName: String,
    val file: File,
    val tileCount: Long,
    val minZoom: Int?,
    val maxZoom: Int?,
    val displayName: String?,
    val attribution: String?,
    val sizeBytes: Long
) {
    fun sizeLabel(): String = when {
        sizeBytes >= 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.2f GB", sizeBytes / (1024.0 * 1024.0 * 1024.0))
        sizeBytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", sizeBytes / (1024.0 * 1024.0))
        else -> String.format(Locale.getDefault(), "%.0f KB", sizeBytes / 1024.0)
    }
}

/**
 * MBTiles archives are placed directly in osmdroidBasePath. osmdroid's
 * MapTileFileArchiveProvider discovers registered .mbtiles archives there.
 */
object OfflineMapPackManager {
    private fun baseDir(context: Context): File {
        val configured = Configuration.getInstance().osmdroidBasePath
        return (configured ?: File(context.filesDir, "osmdroid")).apply { mkdirs() }
    }

    fun list(context: Context): List<OfflineMapPack> = baseDir(context).listFiles()
        .orEmpty()
        .filter { it.isFile && it.extension.equals("mbtiles", ignoreCase = true) }
        .mapNotNull { file -> inspect(file) }
        .sortedBy { it.fileName.lowercase(Locale.ROOT) }

    fun delete(context: Context, fileName: String): Boolean {
        // Accept only a plain filename, never a path supplied by UI or an external source.
        if (fileName.isBlank() || File(fileName).name != fileName || !fileName.endsWith(".mbtiles", true)) return false
        val target = File(baseDir(context), fileName).canonicalFile
        if (target.parentFile != baseDir(context).canonicalFile) return false
        return !target.exists() || target.delete()
    }

    fun import(context: Context, uri: Uri): OfflineMapPack {
        val displayName = context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } ?: "offline-map.mbtiles"
        require(displayName.endsWith(".mbtiles", ignoreCase = true)) { "Chỉ hỗ trợ tệp .mbtiles." }

        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(90)
            .ifBlank { "offline-map.mbtiles" }
            .let { if (it.endsWith(".mbtiles", true)) it else "$it.mbtiles" }
        val base = baseDir(context)
        val target = File(base, safeName)
        val temp = File(base, "$safeName.${System.nanoTime()}.part")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("Không mở được tệp bản đồ đã chọn.")
            input.use { source -> temp.outputStream().buffered().use { sink -> source.copyTo(sink) } }
            val stagedPack = inspect(temp) ?: error("Tệp không hợp lệ hoặc không có tile bản đồ.")
            require(stagedPack.tileCount > 0) { "MBTiles không chứa tile." }
            AtomicFileInstaller.install(temp, target) { candidate ->
                val verified = inspect(candidate)
                verified != null && verified.tileCount > 0
            }
            return inspect(target) ?: error("Không thể đọc lại gói bản đồ sau khi nhập.")
        } catch (error: Exception) {
            temp.delete()
            throw error
        }
    }

    private fun inspect(file: File): OfflineMapPack? {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        return try {
            val db = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { database ->
                val tables = mutableSetOf<String>()
                database.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) tables += c.getString(0)
                }
                if ("tiles" !in tables) return null
                val columns = mutableSetOf<String>()
                database.rawQuery("PRAGMA table_info(tiles)", null).use { c ->
                    while (c.moveToNext()) columns += c.getString(c.getColumnIndexOrThrow("name"))
                }
                if (!setOf("zoom_level", "tile_column", "tile_row", "tile_data").all { it in columns }) return null

                val integrity = database.rawQuery("PRAGMA integrity_check(1)", null).use { c ->
                    c.moveToFirst() && c.getString(0).equals("ok", ignoreCase = true)
                }
                if (!integrity) return null

                var count = 0L
                var minZoom: Int? = null
                var maxZoom: Int? = null
                database.rawQuery("SELECT COUNT(*), MIN(zoom_level), MAX(zoom_level) FROM tiles", null).use { c ->
                    if (c.moveToFirst()) {
                        count = c.getLong(0)
                        if (!c.isNull(1)) minZoom = c.getInt(1)
                        if (!c.isNull(2)) maxZoom = c.getInt(2)
                    }
                }
                if (count <= 0L) return null

                var name: String? = null
                var attribution: String? = null
                if ("metadata" in tables) {
                    val metadataColumns = mutableSetOf<String>()
                    database.rawQuery("PRAGMA table_info(metadata)", null).use { c ->
                        while (c.moveToNext()) metadataColumns += c.getString(c.getColumnIndexOrThrow("name"))
                    }
                    if ("name" in metadataColumns && "value" in metadataColumns) {
                        database.rawQuery("SELECT name, value FROM metadata WHERE name IN ('name','attribution')", null).use { c ->
                            while (c.moveToNext()) when (c.getString(0)) {
                                "name" -> name = c.getString(1)
                                "attribution" -> attribution = c.getString(1)
                            }
                        }
                    }
                }
                OfflineMapPack(file.name, file, count, minZoom, maxZoom, name, attribution, file.length())
            }
        } catch (_: Exception) { null }
    }
}
