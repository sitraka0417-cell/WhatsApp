package mg.waarchive

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast

class MainActivity : Activity() {

    // Zoom fanombohana (%): ahena raha mbola lehibe loatra, ampitomboina raha kely loatra
    private val initialZoom = 35
    private val url = "https://web.whatsapp.com/"

    private lateinit var web: WebView
    private lateinit var archive: ArchiveView
    private lateinit var cm: ConnectivityManager
    private var offline = false

    private val desktopUa =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"

    private val viewportJs =
        "(function(){var m=document.querySelector('meta[name=viewport]');" +
            "if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}" +
            "m.content='width=1100, user-scalable=yes';})();"

    private val netCb = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) {
            setOffline(!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
        }
        override fun onLost(n: Network) { setOffline(true) }
    }

    private fun isOnline(): Boolean {
        val n = cm.activeNetwork ?: return false
        return cm.getNetworkCapabilities(n)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }

    private fun applyState() {
        if (offline) {
            archive.showChats()
            archive.visibility = View.VISIBLE
        } else {
            archive.visibility = View.GONE
            web.loadUrl(url) // maka ny hafatra vaovao rehetra
        }
    }

    private fun setOffline(v: Boolean) = runOnUiThread {
        if (v == offline) return@runOnUiThread
        offline = v
        applyState()
        Toast.makeText(this, if (v) "Hors ligne" else "Miverina ny internet", Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val root = FrameLayout(this)
        web = WebView(this)
        archive = ArchiveView(this).apply { visibility = View.GONE }
        root.addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        root.addView(archive, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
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
        web.setInitialScale(initialZoom)
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        web.addJavascriptInterface(JsBridge(applicationContext), "AndroidArchive")
        web.webChromeClient = WebChromeClient()
        web.setDownloadListener { _, _, _, _, _ ->
            Toast.makeText(this, "Voatahiry ao amin'ny archive (raha tafiditra)", Toast.LENGTH_SHORT).show()
        }
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, u: String) {
                if (u.contains("web.whatsapp.com")) {
                    view.evaluateJavascript(viewportJs, null)
                    view.evaluateJavascript(assets.open("inject.js").bufferedReader().readText(), null)
                }
            }
        }

        offline = !isOnline()
        applyState()
        cm.registerDefaultNetworkCallback(netCb)
    }

    override fun onDestroy() {
        try { cm.unregisterNetworkCallback(netCb) } catch (_: Exception) {}
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            archive.visibility == View.VISIBLE -> if (!archive.onBack()) super.onBackPressed()
            web.canGoBack() -> web.goBack()
            else -> super.onBackPressed()
        }
    }
}
