package mg.waarchive

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.net.URLConnection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mandika ny media voatahiry (sary, video, audio, doc) any amin'ny dossier malalaka:
 *  - Sary  -> Pictures/WA by Nambinintsoa   (hita ao amin'ny Galerie)
 *  - Video -> Movies/WA by Nambinintsoa
 *  - Audio -> Music/WA by Nambinintsoa
 *  - Doc   -> Download/WA by Nambinintsoa
 */
object Exporter {
    private const val FOLDER = "WA by Nambinintsoa"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("exported", Context.MODE_PRIVATE)

    @Synchronized
    fun export(ctx: Context, file: File, mime: String, name: String) {
        if (!file.exists()) return
        val p = prefs(ctx)
        val done = p.getStringSet("done", emptySet()) ?: emptySet()
        if (done.contains(file.name)) return

        val type = mime.ifBlank { URLConnection.guessContentTypeFromName(file.name) ?: "application/octet-stream" }
        val ext = file.name.substringAfterLast('.', "")
        val display = if (name.isNotBlank() && name.contains('.')) name
        else "WA_" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date()) + "_" +
            file.name.substringBeforeLast('.').takeLast(6) + (if (ext.isNotEmpty()) ".$ext" else "")

        val ok = try {
            if (Build.VERSION.SDK_INT >= 29) viaMediaStore(ctx, file, type, display)
            else legacy(ctx, file, type, display)
        } catch (e: Exception) { false }

        if (ok) {
            val s = HashSet(done)
            s.add(file.name)
            p.edit().putStringSet("done", s).apply()
        }
    }

    /** Mandika ny media rehetra efa voatahiry ao amin'ny archive fa mbola tsy nalefa. */
    fun exportAll(ctx: Context) {
        val dir = File(ctx.filesDir, "media")
        for ((mime, name, fileName) in ArchiveDb.get(ctx).allMedia()) {
            export(ctx, File(dir, fileName), mime, name)
        }
    }

    private fun viaMediaStore(ctx: Context, f: File, type: String, display: String): Boolean {
        val (collection, base) = when {
            type.startsWith("image/") -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_PICTURES
            type.startsWith("video/") -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MOVIES
            type.startsWith("audio/") -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MUSIC
            else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_DOWNLOADS
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, display)
            put(MediaStore.MediaColumns.MIME_TYPE, type)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$base/$FOLDER")
        }
        val uri = ctx.contentResolver.insert(collection, values) ?: return false
        ctx.contentResolver.openOutputStream(uri)?.use { out ->
            f.inputStream().use { it.copyTo(out) }
        } ?: return false
        return true
    }

    @Suppress("DEPRECATION")
    private fun legacy(ctx: Context, f: File, type: String, display: String): Boolean {
        val base = when {
            type.startsWith("image/") -> Environment.DIRECTORY_PICTURES
            type.startsWith("video/") -> Environment.DIRECTORY_MOVIES
            type.startsWith("audio/") -> Environment.DIRECTORY_MUSIC
            else -> Environment.DIRECTORY_DOWNLOADS
        }
        val dir = File(Environment.getExternalStoragePublicDirectory(base), FOLDER)
        if (!dir.exists() && !dir.mkdirs()) return false
        val out = File(dir, display)
        f.copyTo(out, overwrite = true)
        MediaScannerConnection.scanFile(ctx, arrayOf(out.absolutePath), arrayOf(type), null)
        return true
    }
}
