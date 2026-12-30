package it.alby.security

import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.net.http.SslError
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

/**
 * Noorio's own security portal, displayed inside ALBY SECURITY.
 * We do not access, inject, store, or proxy credentials or video streams.
 * The logged-in session remains in Android WebView's app-private cookie store.
 */
class NoorioActivity : Activity() {
    private val portal = "https://webclient.noorio.com/"
    private val bg = Color.rgb(13, 19, 29)
    private lateinit var root: FrameLayout
    private lateinit var page: LinearLayout
    private lateinit var web: WebView
    private lateinit var progress: ProgressBar
    private lateinit var notice: TextView
    private var fullView: View? = null
    private var fullCallback: WebChromeClient.CustomViewCallback? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun trusted(uri: Uri): Boolean =
        uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals("webclient.noorio.com", ignoreCase = true) &&
            (uri.port == -1 || uri.port == 443) && uri.userInfo == null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        root = FrameLayout(this).apply { setBackgroundColor(bg); fitsSystemWindows = true }
        page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(3), dp(6), dp(3))
        }
        header.addView(Button(this).apply {
            text = "‹ Indietro"
            setTextColor(Color.rgb(240,190,95))
            setOnClickListener { finish() }
        })
        header.addView(TextView(this).apply {
            text = "NOORIO"
            setTextColor(Color.WHITE)
            textSize = 17f
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, dp(44), 1f))
        header.addView(Button(this).apply {
            text = "↻"
            contentDescription = "Ricarica il portale"
            setOnClickListener { web.reload() }
        })
        page.addView(header)
        page.addView(TextView(this).apply {
            text = "Portale ufficiale • webclient.noorio.com"
            setTextColor(Color.LTGRAY)
            textSize = 10f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(4))
        })
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        page.addView(progress, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3)))
        notice = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(dp(10), dp(6), dp(10), dp(6))
            visibility = View.GONE
        }
        page.addView(notice)
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.setSupportMultipleWindows(false)
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.mediaPlaybackRequiresUserGesture = true
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (!request.isForMainFrame) return false
                    if (trusted(request.url)) return false
                    notice.text = "Link esterno bloccato. Resta nel portale ufficiale Noorio."
                    notice.visibility = View.VISIBLE
                    return true
                }
                override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                    if (url != null && !trusted(Uri.parse(url))) {
                        view.stopLoading()
                        notice.text = "Indirizzo esterno non consentito."
                        notice.visibility = View.VISIBLE
                    } else {
                        notice.visibility = View.GONE
                    }
                }
                override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                    handler.cancel()
                    notice.text = "Connessione sicura Noorio non verificabile. Riprova più tardi."
                    notice.visibility = View.VISIBLE
                }
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) {
                        notice.text = "Il portale non risponde. Premi ↻ per riprovare."
                        notice.visibility = View.VISIBLE
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    this@NoorioActivity.progress.progress = newProgress
                    this@NoorioActivity.progress.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
                }
                override fun onPermissionRequest(request: PermissionRequest) {
                    // Viewing incoming video needs no access to the phone camera or microphone.
                    request.deny()
                }
                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    if (fullView != null) { callback.onCustomViewHidden(); return }
                    fullView = view
                    fullCallback = callback
                    page.visibility = View.GONE
                    root.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                override fun onHideCustomView() { closeFullScreen() }
            }
        }
        page.addView(web, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(page)
        setContentView(root)
        web.loadUrl(portal)
    }

    private fun closeFullScreen() {
        val full = fullView ?: return
        root.removeView(full)
        fullView = null
        page.visibility = View.VISIBLE
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        fullCallback?.onCustomViewHidden()
        fullCallback = null
    }

    @Deprecated("Android legacy back callback")
    override fun onBackPressed() {
        when {
            fullView != null -> closeFullScreen()
            web.canGoBack() -> web.goBack()
            else -> finish()
        }
    }

    override fun onPause() {
        if (::web.isInitialized) web.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (::web.isInitialized) web.onResume()
    }

    override fun onDestroy() {
        if (::web.isInitialized) {
            closeFullScreen()
            CookieManager.getInstance().flush()
            web.stopLoading()
            page.removeView(web)
            web.destroy()
        }
        super.onDestroy()
    }
}
