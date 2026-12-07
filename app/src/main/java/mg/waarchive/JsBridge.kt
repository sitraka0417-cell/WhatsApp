package mg.waarchive

import android.content.Context
import android.webkit.JavascriptInterface
import java.io.File
import java.io.FileOutputStream
import android.util.Base64

/** Tetezana ampiasain'ny inject.js hitahiry hafatra sy media. */
class JsBridge(private val ctx: Context) {
    private val db = ArchiveDb.get(ctx)
    private val dir = File(ctx.filesDir, "media").apply { mkdirs() }
    private val streams = HashMap<String, FileOutputStream>()
    private val meta = HashMap<String, Triple<File, String, String>>()

    private fun safe(id: String) = id.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(120)

    @JavascriptInterface
    fun saveMessage(json: String) {
        try {
            val o = org.json.JSONObject(json)
            db.saveMessage(
                o.getString("id"), o.optString("chat", "?"), o.optString("sender"),
                o.optString("ts"), o.optString("body")
            )
        } catch (_: Exception) {}
    }

    @JavascriptInterface
    fun saveChats(jsonArray: String) {
        try {
            val a = org.json.JSONArray(jsonArray)
            db.saveChats((0 until a.length()).map { a.getString(it) }.filter { it.isNotBlank() })
        } catch (_: Exception) {}
    }

    @JavascriptInterface
    fun hasMedia(id: String): Boolean = db.hasMedia(id)

    @JavascriptInterface
    fun mediaStart(id: String, mime: String, name: String) {
        try {
            val f = File(dir, safe(id) + extFor(mime, name))
            streams[id]?.close()
            streams[id] = FileOutputStream(f)
            meta[id] = Triple(f, mime, name)
            db.mediaStart(id, mime, name, f.name)
        } catch (_: Exception) {}
    }

    @JavascriptInterface
    fun mediaChunk(id: String, b64: String) {
        try { streams[id]?.write(Base64.decode(b64, Base64.DEFAULT)) } catch (_: Exception) {}
    }

    @JavascriptInterface
    fun mediaEnd(id: String) {
        try {
            streams.remove(id)?.close()
            db.mediaEnd(id)
            meta.remove(id)?.let { (f, mime, name) -> Exporter.export(ctx, f, mime, name) }
        } catch (_: Exception) {}
    }

    private fun extFor(mime: String, name: String): String {
        val dot = name.lastIndexOf('.')
        if (dot in 1 until name.length - 1 && name.length - dot <= 6) return name.substring(dot)
        return when {
            mime.contains("jpeg") -> ".jpg"
            mime.contains("png") -> ".png"
            mime.contains("webp") -> ".webp"
            mime.contains("mp4") -> ".mp4"
            mime.contains("ogg") -> ".ogg"
            mime.contains("mpeg") -> ".mp3"
            mime.contains("pdf") -> ".pdf"
            else -> ".bin"
        }
    }
}
