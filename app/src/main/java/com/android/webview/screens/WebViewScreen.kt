package com.android.webview.screens

import android.graphics.Bitmap
import android.net.http.SslError                 // ✅ correct import
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext    // ✅ get context outside remember
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun WebViewScreen(
    url: String = "https://d15nzclfrdsit8.cloudfront.net/chat.html"
) {
    val context = LocalContext.current               // ✅ read CompositionLocal here
    var loading by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf(0) }
    var lastError by remember { mutableStateOf<String?>(null) }
    val snack = remember { SnackbarHostState() }

    // ✅ key remember by context so the instance survives recomposition safely
    val webView = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.loadsImagesAutomatically = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.userAgentString = settings.userAgentString + " AppWebView"
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    loading = true
                    lastError = null
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    loading = false
                }
                override fun shouldOverrideUrlLoading(
                    view: WebView?, request: WebResourceRequest?
                ): Boolean = false

                override fun onReceivedError(
                    view: WebView?, request: WebResourceRequest?, error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        lastError = "Error: ${error?.errorCode} ${error?.description}"
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?
                ) {
                    if (request?.isForMainFrame == true) {
                        lastError = "HTTP ${errorResponse?.statusCode} ${errorResponse?.reasonPhrase}"
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?, handler: SslErrorHandler?, error: SslError?
                ) {
                    lastError = "SSL error: ${error?.primaryError}"
                    handler?.cancel()
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress = newProgress
                }
            }
        }
    }

    LaunchedEffect(lastError) {
        lastError?.let { snack.showSnackbar(it) }
    }

    BackHandler(enabled = webView.canGoBack()) { webView.goBack() }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { webView },
            update = { it.loadUrl(url) }
        )
        if (loading) {
            LinearProgressIndicator(progress = progress / 100f)
        }
        SnackbarHost(hostState = snack)
    }

    DisposableEffect(Unit) { onDispose { webView.destroy() } }
}

@Composable
fun ChatPage() { WebViewScreen() }
