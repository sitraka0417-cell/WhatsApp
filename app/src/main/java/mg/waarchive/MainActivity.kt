package mg.waarchive

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.ConnectivityManager
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import android.app.Activity

class MainActivity : Activity() {

    private lateinit var web: WebView

    private val desktopUa =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"

    private fun online(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.activeNetworkInfo?.isConnected == true
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Tsy misy connexion => sokafy mivantana ny archive
        if (!online()) {
            Toast.makeText(this, "Hors ligne: archive", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, ArchiveActivity::class.java))
        }

        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        val btn = Button(this).apply {
            text = "Archive"
            alpha = 0.9f
            setBackgroundColor(Color.parseColor("#128C7E"))
            setTextColor(Color.WHITE)
            setOnClickListener { startActivity(Intent(this@MainActivity, ArchiveActivity::class.java)) }
        }
        root.addView(
            btn,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { gravity = Gravity.BOTTOM or Gravity.END; setMargins(0, 0, 24, 24) }
        )
        setContentView(root)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            userAgentString = desktopUa
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        web.addJavascriptInterface(JsBridge(applicationContext), "AndroidArchive")
        web.webChromeClient = WebChromeClient()
        web.setDownloadListener { _, _, _, _, _ ->
            Toast.makeText(this, "Voatahiry ao amin'ny archive (raha tafiditra)", Toast.LENGTH_SHORT).show()
        }
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                if (url.contains("web.whatsapp.com")) {
                    val js = assets.open("inject.js").bufferedReader().readText()
                    view.evaluateJavascript(js, null)
                }
            }
        }
        web.loadUrl("https://web.whatsapp.com/")
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
