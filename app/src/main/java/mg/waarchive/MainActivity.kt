package mg.waarchive

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class MainActivity : Activity() {

    // Zoom fanombohana (%): ahena raha mbola lehibe loatra, ampitomboina raha kely loatra
    private val initialZoom = 35
    // Hatrany amin'ny inona (dp) avy eo ambony no azo tarihana hanaovana actualisation
    private val pullZoneDp = 120
    private val url = "https://web.whatsapp.com/"

    private lateinit var web: WebView
    private lateinit var archive: ArchiveView
    private lateinit var webHolder: SwipeRefreshLayout
    private lateinit var archiveHolder: SwipeRefreshLayout
    private lateinit var cm: ConnectivityManager
    private var offline = false
    private var downY = 0f

    private val reqFile = 1001
    private val reqPerm = 1002
    private val reqStorage = 1003
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var pendingPerm: PermissionRequest? = null

    // Ilaina mba ho afaka mandefa rakitra (sary, video, doc), micro, caméra
    private val chrome = object : WebChromeClient() {
        override fun onShowFileChooser(
            w: WebView, cb: ValueCallback<Array<Uri>>, params: WebChromeClient.FileChooserParams
        ): Boolean {
            fileCb?.onReceiveValue(null)
            fileCb = cb
            return try {
                startActivityForResult(params.createIntent(), reqFile)
                true
            } catch (e: Exception) {
                fileCb = null
                Toast.makeText(this@MainActivity, "Tsy afaka misokatra ny mpanao fisafidianana rakitra", Toast.LENGTH_SHORT).show()
                false
            }
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            runOnUiThread {
                val needed = mutableListOf<String>()
                for (r in request.resources) when (r) {
                    PermissionRequest.RESOURCE_AUDIO_CAPTURE -> needed.add(Manifest.permission.RECORD_AUDIO)
                    PermissionRequest.RESOURCE_VIDEO_CAPTURE -> needed.add(Manifest.permission.CAMERA)
                }
                val missing = needed.filter {
                    checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
                }
                if (missing.isEmpty()) {
                    request.grant(request.resources)
                } else {
                    pendingPerm = request
                    requestPermissions(missing.toTypedArray(), reqPerm)
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == reqFile) {
            fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
            fileCb = null
        } else {
            @Suppress("DEPRECATION")
            super.onActivityResult(requestCode, resultCode, data)
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<String>, results: IntArray) {
        if (code == reqPerm) {
            val p = pendingPerm
            pendingPerm = null
            if (p != null) {
                if (results.isNotEmpty() && results.all { it == PackageManager.PERMISSION_GRANTED }) p.grant(p.resources)
                else p.deny()
            }
        } else if (code == reqStorage) {
            if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED)
                Thread { Exporter.exportAll(applicationContext) }.start()
        } else {
            super.onRequestPermissionsResult(code, perms, results)
        }
    }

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
            archiveHolder.visibility = View.VISIBLE
        } else {
            archiveHolder.visibility = View.GONE
            web.loadUrl(url) // maka ny hafatra vaovao rehetra
        }
    }

    private fun setOffline(v: Boolean) = runOnUiThread {
        if (v == offline) return@runOnUiThread
        offline = v
        applyState()
        Toast.makeText(this, if (v) "Hors ligne" else "Miverina ny internet", Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        web = WebView(this)
        archive = ArchiveView(this)

        webHolder = SwipeRefreshLayout(this).apply {
            addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        archiveHolder = SwipeRefreshLayout(this).apply {
            addView(archive, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            visibility = View.GONE
        }
        val root = FrameLayout(this)
        root.addView(webHolder, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        root.addView(archiveHolder, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setContentView(root)

        // Actualisation WhatsApp Web: tarihina midina avy eo an-tampon'ny efijery
        val zonePx = pullZoneDp * resources.displayMetrics.density
        web.setOnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN) downY = e.y
            false
        }
        webHolder.setOnChildScrollUpCallback { _, _ -> downY > zonePx }
        webHolder.setOnRefreshListener { web.reload() }

        // Actualisation archive hors ligne
        archiveHolder.setOnRefreshListener {
            archive.refresh()
            archiveHolder.isRefreshing = false
        }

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
        web.webChromeClient = chrome
        web.setDownloadListener { _, _, _, _, _ ->
            Toast.makeText(this, "Voatahiry ao amin'ny archive (raha tafiditra)", Toast.LENGTH_SHORT).show()
        }
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, u: String) {
                webHolder.isRefreshing = false
                if (u.contains("web.whatsapp.com")) {
                    view.evaluateJavascript(viewportJs, null)
                    view.evaluateJavascript(assets.open("inject.js").bufferedReader().readText(), null)
                }
            }
        }

        offline = !isOnline()
        applyState()
        cm.registerDefaultNetworkCallback(netCb)

        // Android 9 sy ambany: mila alalana hanoratra ao amin'ny dossier malalaka
        if (android.os.Build.VERSION.SDK_INT < 29 &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), reqStorage)
        }
        // Mandika ny media efa voatahiry ao amin'ny archive any amin'ny Galerie/Téléchargements
        Thread { Exporter.exportAll(applicationContext) }.start()
    }

    override fun onDestroy() {
        try { cm.unregisterNetworkCallback(netCb) } catch (_: Exception) {}
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            archiveHolder.visibility == View.VISIBLE -> if (!archive.onBack()) super.onBackPressed()
            web.canGoBack() -> web.goBack()
            else -> super.onBackPressed()
        }
    }
}
