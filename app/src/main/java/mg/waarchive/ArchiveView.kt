package mg.waarchive

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.TextUtils
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/** Pejy archive hors ligne (miseho ho azy rehefa tsy misy internet). */
@SuppressLint("SetJavaScriptEnabled")
class ArchiveView(ctx: Context) : WebView(ctx) {

    private val db = ArchiveDb.get(ctx)
    var inChat = false
        private set
    private var current: String? = null

    /** Mamaky indray ny data (actualisation) */
    fun refresh() {
        val c = current
        if (c != null) showChat(c) else showChats()
    }

    private val css = """
        body{font-family:sans-serif;margin:0;background:#ece5dd}
        h2{margin:0;padding:14px;background:#128C7E;color:#fff;font-size:18px;position:sticky;top:0}
        a.chat{display:block;padding:14px;background:#fff;border-bottom:1px solid #ddd;color:#000;text-decoration:none}
        a.chat small{color:#667781}
        .m{max-width:80%;margin:6px 10px;padding:8px 10px;border-radius:8px;background:#fff;word-wrap:break-word}
        .me{margin-left:auto;background:#d9fdd3}
        .s{font-size:12px;color:#128C7E;font-weight:bold}
        .t{font-size:11px;color:#667781;text-align:right}
        img,video{max-width:100%;border-radius:6px}
        audio{width:100%}
        a.doc{display:inline-block;padding:8px;background:#f0f0f0;border-radius:6px;color:#000}
    """.trimIndent()

    init {
        setBackgroundColor(0xFFECE5DD.toInt())
        settings.allowFileAccess = true
        settings.mediaPlaybackRequiresUserGesture = true
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val u = r.url
                when (u.scheme) {
                    "app" -> showChat(u.getQueryParameter("name") ?: "")
                    "file" -> openDoc(File(u.path!!))
                }
                return true
            }
        }
    }

    private fun page(body: String) =
        "<html><head><meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<style>$css</style></head><body>$body</body></html>"

    private fun show(html: String) =
        loadDataWithBaseURL("file:///android_asset/", html, "text/html", "utf-8", null)

    fun showChats() {
        inChat = false
        current = null
        val chats = db.chats()
        val sb = StringBuilder(
            "<h2>${context.getString(R.string.app_name)}" +
                "<br><small style='font-weight:normal'>Hors ligne</small></h2>"
        )
        if (chats.isEmpty())
            sb.append("<p style='padding:14px'>Tsy mbola misy hafatra voatahiry. Sokafy ny chat rehefa misy internet mba hitahiry azy.</p>")
        for (c in chats) {
            sb.append(
                "<a class='chat' href='app://chat?name=${Uri.encode(c.name)}'>" +
                    "${TextUtils.htmlEncode(c.name)}<br><small>${c.count} hafatra</small></a>"
            )
        }
        show(page(sb.toString()))
    }

    private fun showChat(name: String) {
        inChat = true
        current = name
        val sb = StringBuilder(
            "<h2>${TextUtils.htmlEncode(name)}" +
                "<br><small style='font-weight:normal'>${context.getString(R.string.brand_by)}</small></h2>"
        )
        for (m in db.messages(name)) {
            val cls = if (m.id.startsWith("true_")) "m me" else "m"
            sb.append("<div class='$cls'>")
            if (m.sender.isNotEmpty()) sb.append("<div class='s'>${TextUtils.htmlEncode(m.sender)}</div>")
            if (m.file != null) {
                val uri = "file://" + File(context.filesDir, "media/" + m.file).absolutePath
                val mime = m.mime ?: ""
                when {
                    mime.startsWith("image/") -> sb.append("<img src='$uri'>")
                    mime.startsWith("video/") -> sb.append("<video controls src='$uri'></video>")
                    mime.startsWith("audio/") -> sb.append("<audio controls src='$uri'></audio>")
                    else -> sb.append("<a class='doc' href='$uri'>📄 ${TextUtils.htmlEncode(m.name ?: m.file)}</a>")
                }
            }
            if (m.body.isNotEmpty())
                sb.append("<div>${TextUtils.htmlEncode(m.body).replace("\n", "<br>")}</div>")
            sb.append("<div class='t'>${TextUtils.htmlEncode(m.ts)}</div></div>")
        }
        show(page(sb.toString()))
    }

    private fun openDoc(f: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "mg.waarchive.files", f)
            val mime = context.contentResolver.getType(uri) ?: "*/*"
            context.startActivity(
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: Exception) {
            Toast.makeText(context, "Tsy misy app hamaky an'io rakitra io", Toast.LENGTH_SHORT).show()
        }
    }

    /** true raha tontosa ny back ao anaty archive */
    fun onBack(): Boolean {
        if (inChat) { showChats(); return true }
        return false
    }
}
