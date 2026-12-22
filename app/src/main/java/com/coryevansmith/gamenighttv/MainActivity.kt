package com.coryevansmith.gamenighttv

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var rootContainer: FrameLayout
    private lateinit var webView: WebView
    private lateinit var splashOverlay: LinearLayout
    private lateinit var offlineOverlay: LinearLayout
    private lateinit var retryButton: Button
    private lateinit var quickMenuOverlay: LinearLayout
    private lateinit var quickMenuReloadButton: Button

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastLoadedUrl: String = UrlPolicy.HOME_URL
    private var hasMainFrameError = false
    private var lastBackPressTimeMs = 0L
    private val splashTimeoutRunnable = Runnable { hideSplashOverlay() }

    companion object {
        private const val HOME_URL = UrlPolicy.HOME_URL
        private const val ALLOWED_HOST = UrlPolicy.ALLOWED_HOST
        private const val KEY_LAST_URL = "last_loaded_url"
        private const val SPLASH_TIMEOUT_MS = 8000L
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        lastLoadedUrl = savedInstanceState?.getString(KEY_LAST_URL) ?: HOME_URL

        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#061c14"))
        }

        webView = createWebView()
        splashOverlay = createSplashOverlay()
        offlineOverlay = createOfflineOverlay()
        quickMenuOverlay = createQuickMenuOverlay()

        rootContainer.addView(
            webView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        rootContainer.addView(
            splashOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        rootContainer.addView(
            offlineOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        rootContainer.addView(
            quickMenuOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(rootContainer)
        applyImmersiveMode()
        webView.requestFocus()

        mainHandler.postDelayed(splashTimeoutRunnable, SPLASH_TIMEOUT_MS)

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl(lastLoadedUrl)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(): WebView {
        return WebView(this).apply {
            setBackgroundColor(Color.parseColor("#061c14"))
            isFocusable = true
            isFocusableInTouchMode = true
            overScrollMode = View.OVER_SCROLL_NEVER
            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                allowFileAccess = false
                allowContentAccess = false
                setSupportMultipleWindows(false)
                textZoom = 100
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(false)
                builtInZoomControls = false
                displayZoomControls = false
                cacheMode = WebSettings.LOAD_DEFAULT
            }

            webChromeClient = WebChromeClient()

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return false
                    return handleUrl(uri)
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    hasMainFrameError = false
                    lastBackPressTimeMs = 0L
                    if (!url.isNullOrBlank()) {
                        lastLoadedUrl = url
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (!url.isNullOrBlank()) {
                        lastLoadedUrl = url
                    }
                    applyImmersiveMode()
                    if (!hasMainFrameError) {
                        hideOfflineOverlay()
                        hideSplashOverlay()
                    }
                    restoreNavigationFocus()
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        hasMainFrameError = true
                        hideSplashOverlay()
                        showOfflineOverlay()
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    super.onReceivedHttpError(view, request, errorResponse)
                    if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                        hasMainFrameError = true
                        hideSplashOverlay()
                        showOfflineOverlay()
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    recreateWebViewAfterCrash()
                    return true
                }
            }
        }
    }

    private fun createSplashOverlay(): LinearLayout {
        val density = resources.displayMetrics.density
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#061c14"))

            val crest = ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.ic_sf_crest)
                contentDescription = "Smith Family Game Night"
            }
            val crestSize = (120 * density).toInt()
            addView(crest, LinearLayout.LayoutParams(crestSize, crestSize))

            val progress = ProgressBar(this@MainActivity).apply {
                isIndeterminate = true
                indeterminateTintList = ColorStateList.valueOf(Color.parseColor("#dfc075"))
            }
            val progressParams = LinearLayout.LayoutParams(
                (36 * density).toInt(),
                (36 * density).toInt()
            ).apply {
                topMargin = (24 * density).toInt()
            }
            addView(progress, progressParams)
        }
    }

    private fun createOfflineOverlay(): LinearLayout {
        val density = resources.displayMetrics.density
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#061c14"))
            visibility = View.GONE
            val pad = (32 * density).toInt()
            setPadding(pad, pad, pad, pad)

            val title = TextView(this@MainActivity).apply {
                text = "Unable to connect"
                setTextColor(Color.parseColor("#fbf5e6"))
                textSize = 24f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }
            addView(title)

            val subtitle = TextView(this@MainActivity).apply {
                text = "Check your TV's Wi-Fi connection and try again."
                setTextColor(Color.parseColor("#e3d6ba"))
                textSize = 16f
                gravity = Gravity.CENTER
            }
            addView(
                subtitle,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (10 * density).toInt()
                    bottomMargin = (24 * density).toInt()
                }
            )

            val buttonRow = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            retryButton = Button(this@MainActivity).apply {
                text = "Retry"
                isFocusable = true
                isFocusableInTouchMode = true
                setBackgroundColor(Color.parseColor("#dfc075"))
                setTextColor(Color.parseColor("#061c14"))
                setOnClickListener {
                    hideOfflineOverlay()
                    webView.loadUrl(lastLoadedUrl)
                }
            }
            buttonRow.addView(
                retryButton,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (16 * density).toInt()
                }
            )

            val wifiButton = Button(this@MainActivity).apply {
                text = "Wi-Fi Settings"
                isFocusable = true
                isFocusableInTouchMode = true
                setBackgroundColor(Color.parseColor("#123f2e"))
                setTextColor(Color.parseColor("#fbf5e6"))
                setOnClickListener {
                    try {
                        startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    } catch (_: ActivityNotFoundException) {
                        // Ignore on devices without Wi-Fi settings activity
                    }
                }
            }
            buttonRow.addView(wifiButton)
            addView(buttonRow)
        }
    }

    private fun hideSplashOverlay() {
        mainHandler.removeCallbacks(splashTimeoutRunnable)
        if (splashOverlay.visibility != View.VISIBLE) return
        splashOverlay.animate()
            .alpha(0f)
            .setDuration(300L)
            .withEndAction {
                splashOverlay.visibility = View.GONE
            }
            .start()
    }

    private fun showOfflineOverlay() {
        offlineOverlay.visibility = View.VISIBLE
        restoreNavigationFocus()
    }

    private fun hideOfflineOverlay() {
        offlineOverlay.visibility = View.GONE
        restoreNavigationFocus()
    }

    private fun restoreNavigationFocus() {
        when {
            quickMenuOverlay.visibility == View.VISIBLE -> {
                if (!quickMenuOverlay.hasFocus()) quickMenuReloadButton.requestFocus()
            }
            offlineOverlay.visibility == View.VISIBLE -> {
                if (!offlineOverlay.hasFocus()) retryButton.requestFocus()
            }
            else -> webView.requestFocus()
        }
    }

    private fun recreateWebViewAfterCrash() {
        val oldWebView = webView
        (oldWebView.parent as? ViewGroup)?.removeView(oldWebView)
        oldWebView.destroy()

        webView = createWebView()
        rootContainer.addView(
            webView,
            0,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        webView.loadUrl(lastLoadedUrl.ifBlank { HOME_URL })
        restoreNavigationFocus()
    }

    private fun createQuickMenuOverlay(): LinearLayout {
        val density = resources.displayMetrics.density
        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#E6061C14"))
            visibility = View.GONE
            val pad = (32 * density).toInt()
            setPadding(pad, pad, pad, pad)

            val title = TextView(this@MainActivity).apply {
                text = "TV Quick Menu"
                setTextColor(Color.parseColor("#dfc075"))
                textSize = 24f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }
            addView(
                title,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (20 * density).toInt()
                }
            )

            quickMenuReloadButton = Button(this@MainActivity).apply {
                text = "Reload Page"
                isFocusable = true
                isFocusableInTouchMode = true
                setBackgroundColor(Color.parseColor("#dfc075"))
                setTextColor(Color.parseColor("#061c14"))
                setOnClickListener {
                    toggleQuickMenu(false)
                    webView.reload()
                }
            }
            addView(
                quickMenuReloadButton,
                LinearLayout.LayoutParams(
                    (240 * density).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (12 * density).toInt()
                }
            )

            val hubButton = Button(this@MainActivity).apply {
                text = "Return to Hub"
                isFocusable = true
                isFocusableInTouchMode = true
                setBackgroundColor(Color.parseColor("#123f2e"))
                setTextColor(Color.parseColor("#fbf5e6"))
                setOnClickListener {
                    toggleQuickMenu(false)
                    webView.loadUrl(HOME_URL)
                }
            }
            addView(
                hubButton,
                LinearLayout.LayoutParams(
                    (240 * density).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = (20 * density).toInt()
                }
            )

            val versionText = TextView(this@MainActivity).apply {
                text = "Version $versionName"
                setTextColor(Color.parseColor("#e3d6ba"))
                textSize = 14f
                gravity = Gravity.CENTER
            }
            addView(versionText)
        }
    }

    private fun toggleQuickMenu(show: Boolean = quickMenuOverlay.visibility != View.VISIBLE) {
        if (show) {
            quickMenuOverlay.visibility = View.VISIBLE
            lastBackPressTimeMs = 0L
            quickMenuReloadButton.requestFocus()
        } else {
            quickMenuOverlay.visibility = View.GONE
            restoreNavigationFocus()
        }
    }

    private fun handleUrl(uri: Uri): Boolean {
        return when (UrlPolicy.decide(uri.toString(), ALLOWED_HOST)) {
            UrlPolicy.Action.AllowInApp -> false
            UrlPolicy.Action.OpenExternal -> {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(
                        this,
                        "No browser installed to open external link",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                true
            }
            UrlPolicy.Action.Block -> true
        }
    }

    private fun isAtHubRoot(urlString: String?): Boolean = UrlPolicy.isHubRoot(urlString)

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            if (event?.repeatCount == 0) toggleQuickMenu()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            toggleQuickMenu()
            return true
        }
        return super.onKeyLongPress(keyCode, event)
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (quickMenuOverlay.visibility == View.VISIBLE) {
            toggleQuickMenu(false)
            return
        }
        if (offlineOverlay.visibility == View.VISIBLE) {
            promptExit()
            return
        }

        val backWebView = webView
        val backUrl = backWebView.url
        val js = """
            (function() {
                var evt = new KeyboardEvent('keydown', {
                    key: 'Escape',
                    code: 'Escape',
                    keyCode: 27,
                    which: 27,
                    bubbles: true,
                    cancelable: true
                });
                return !(document.activeElement || document).dispatchEvent(evt);
            })();
        """.trimIndent()

        backWebView.evaluateJavascript(js) { result ->
            if (webView !== backWebView || webView.url != backUrl ||
                quickMenuOverlay.visibility == View.VISIBLE || offlineOverlay.visibility == View.VISIBLE
            ) return@evaluateJavascript
            val handledByPage = result == "true"
            if (handledByPage) {
                lastBackPressTimeMs = 0L
                return@evaluateJavascript
            }
            val currentUrl = webView.url
            when {
                isAtHubRoot(currentUrl) -> promptExit()
                webView.canGoBack() -> webView.goBack()
                else -> webView.loadUrl(HOME_URL)
            }
        }
    }

    private fun promptExit() {
        val now = SystemClock.elapsedRealtime()
        if (lastBackPressTimeMs != 0L && now - lastBackPressTimeMs < 2000L) {
            finish()
        } else {
            lastBackPressTimeMs = now
            Toast.makeText(this, "Press Back again to exit", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveMode()
            restoreNavigationFocus()
        }
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        applyImmersiveMode()
        restoreNavigationFocus()
    }

    override fun onPause() {
        webView.onPause()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_LAST_URL, lastLoadedUrl)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(splashTimeoutRunnable)
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.onPause()
        webView.webChromeClient = null
        webView.webViewClient = WebViewClient()
        webView.destroy()
        super.onDestroy()
    }
}
