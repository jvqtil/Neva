package dev.jvqtil.neva

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.webkit.WebViewAssetLoader
import dev.jvqtil.neva.reminders.EntryReminder
import org.json.JSONObject

class MainActivity : ComponentActivity() {

    private var webView: WebView? = null
    private var pageLoaded = false
    private var pendingShareText: String? = null
    private var pendingEntryId: String? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        handleIntent(intent)

        val web = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0014"))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowContentAccess = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
        }

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler(
                "/assets/",
                WebViewAssetLoader.AssetsPathHandler(this),
            )
            .build()

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? {
                return assetLoader.shouldInterceptRequest(request.url)
            }

            override fun onPageFinished(view: WebView, url: String) {
                pageLoaded = true
                deliverPendingToWeb()
            }
        }

        web.addJavascriptInterface(SlopBridge(), "SlopNative")

        webView = web
        setContentView(web)

        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val view = webView
                    if (view == null) {
                        finish()
                        return
                    }

                    view.evaluateJavascript(
                        "(function(){return window.slopBack ? !!window.slopBack() : false;})()",
                    ) { result ->
                        if (result == "false" || result == "null") {
                            finish()
                        }
                    }
                }
            },
        )

        window.decorView.post {
            requestNotificationPermissionOnce()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
        if (pageLoaded) {
            deliverPendingToWeb()
        }
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }

    override fun onPause() {
        webView?.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        webView?.removeJavascriptInterface("SlopNative")
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    private fun handleIntent(intent: Intent?) {
        if (
            intent?.action == Intent.ACTION_SEND &&
            intent.type?.startsWith("text/") == true
        ) {
            val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
                ?.toString()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }

            if (text != null) {
                pendingShareText = text
            }
        }

        val data = intent?.data
        if (data?.scheme == "neva" && data.authority == "entry") {
            data.lastPathSegment?.let { pendingEntryId = it }
        }
    }

    private fun deliverPendingToWeb() {
        val view = webView ?: return

        val payload = JSONObject()
        pendingShareText?.let { payload.put("share", it) }
        pendingEntryId?.let { payload.put("entryId", it) }

        if (payload.length() == 0) return

        pendingShareText = null
        pendingEntryId = null

        val script = "window.slopNativeIntent && window.slopNativeIntent($payload);"
        view.evaluateJavascript(script, null)
    }

    private fun requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val preferences = getSharedPreferences(
            "neva_preferences",
            MODE_PRIVATE,
        )

        if (preferences.getBoolean("notification_permission_requested", false)) return

        preferences.edit {
            putBoolean("notification_permission_requested", true)
        }

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) return

        notificationPermissionLauncher.launch(
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    private inner class SlopBridge {

        @JavascriptInterface
        fun scheduleReminder(id: String, title: String, triggerAt: Long) {
            EntryReminder.schedule(applicationContext, id, title, triggerAt)
        }

        @JavascriptInterface
        fun cancelReminder(id: String) {
            EntryReminder.cancel(applicationContext, id)
        }

        @JavascriptInterface
        fun shareText(text: String) {
            runOnUiThread {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(send, "Share this masterpiece ✨"))
            }
        }

        @JavascriptInterface
        fun hapticFeedback() {
            runOnUiThread {
                window.decorView.performHapticFeedback(
                    android.view.HapticFeedbackConstants.CLOCK_TICK,
                )
            }
        }

        @JavascriptInterface
        fun exitApp() {
            runOnUiThread { finish() }
        }
    }
}
