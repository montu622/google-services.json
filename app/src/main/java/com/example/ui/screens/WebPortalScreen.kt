package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.BdGreenDark
import com.example.ui.theme.BdGreenPrimary
import com.example.ui.theme.BdRedPrimary

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private fun destroyWebViewSafely(view: WebView?) {
    if (view == null) return
    try {
        view.stopLoading()
        view.webChromeClient = null
        (view.parent as? ViewGroup)?.removeView(view)
        view.destroy()
    } catch (_: Exception) {
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPortalScreen(
    homeUrl: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewKey by remember { mutableIntStateOf(0) }
    var startUrl by remember(homeUrl) { mutableStateOf(homeUrl) }
    var rendererCrashed by remember { mutableStateOf(false) }
    var currentUrl by remember(homeUrl) { mutableStateOf(homeUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var desktopMode by remember { mutableStateOf(false) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var urlInput by remember(homeUrl) { mutableStateOf(homeUrl) }
    var fileUploadCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val recreateWebView: (String) -> Unit = { targetUrl ->
        pageError = null
        currentUrl = targetUrl
        startUrl = targetUrl
        isLoading = true
        loadProgress = 0
        canGoBack = false
        canGoForward = false
        rendererCrashed = false
        destroyWebViewSafely(webViewRef)
        webViewRef = null
        webViewKey++
    }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        fileUploadCallback?.onReceiveValue(uris)
        fileUploadCallback = null
    }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            fileUploadCallback?.onReceiveValue(null)
            fileUploadCallback = null
            CookieManager.getInstance().flush()
            destroyWebViewSafely(webViewRef)
            webViewRef = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Bangladesh green top control bar
        Surface(
            color = BdGreenDark,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // URL Pill row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = BdGreenPrimary,
                        shape = RoundedCornerShape(50),
                        onClick = {
                            urlInput = currentUrl
                            showUrlDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("web_url_bar"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color(0xFFA7F3D0),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentUrl.removePrefix("https://").removePrefix("http://"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "URL পরিবর্তন করুন",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                            } catch (_: Exception) {
                                Toast.makeText(context, "ব্রাউজার খোলা যায়নি", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("web_open_external"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = "বাহ্যিক ব্রাউজারে খুলুন",
                            tint = Color.White,
                        )
                    }
                }

                // Navigation controls row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BdGreenPrimary)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { webViewRef?.goBack() },
                        enabled = canGoBack,
                        modifier = Modifier.testTag("web_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "পিছনে",
                            tint = if (canGoBack) Color.White else Color.White.copy(alpha = 0.35f),
                        )
                    }
                    IconButton(
                        onClick = { webViewRef?.goForward() },
                        enabled = canGoForward,
                        modifier = Modifier.testTag("web_forward_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "সামনে",
                            tint = if (canGoForward) Color.White else Color.White.copy(alpha = 0.35f),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (rendererCrashed || webViewRef == null) {
                                recreateWebView(homeUrl)
                            } else {
                                pageError = null
                                webViewRef?.loadUrl(homeUrl)
                            }
                        },
                        modifier = Modifier.testTag("web_home_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = "মূল পোর্টাল",
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (rendererCrashed || webViewRef == null) {
                                recreateWebView(currentUrl)
                            } else {
                                pageError = null
                                webViewRef?.reload()
                            }
                        },
                        modifier = Modifier.testTag("web_reload_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "রিলোড",
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = {
                            desktopMode = !desktopMode
                            webViewRef?.let { wv ->
                                wv.settings.userAgentString = if (desktopMode) DESKTOP_USER_AGENT else null
                                wv.settings.useWideViewPort = true
                                wv.settings.loadWithOverviewMode = true
                                wv.reload()
                            }
                            Toast.makeText(
                                context,
                                if (desktopMode) "ডেস্কটপ ভিউ চালু হয়েছে" else "মোবাইল ভিউ চালু হয়েছে",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        modifier = Modifier.testTag("web_desktop_toggle"),
                    ) {
                        Icon(
                            imageVector = if (desktopMode) Icons.Filled.DesktopWindows else Icons.Filled.Smartphone,
                            contentDescription = "ডেস্কটপ/মোবাইল ভিউ",
                            tint = if (desktopMode) Color(0xFFFFD6DC) else Color.White,
                        )
                    }
                }
            }
        }

        if (isLoading && loadProgress < 100) {
            LinearProgressIndicator(
                progress = { (loadProgress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = BdRedPrimary,
                trackColor = MaterialTheme.colorScheme.primaryContainer,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (!rendererCrashed) {
                key(webViewKey) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("web_portal_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                val cm = CookieManager.getInstance()
                                cm.setAcceptCookie(true)
                                cm.setAcceptThirdPartyCookies(this, true)

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_BOUND, true)
                                }

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    javaScriptCanOpenWindowsAutomatically = true
                                    useWideViewPort = true
                                    loadWithOverviewMode = true
                                    setSupportZoom(true)
                                    builtInZoomControls = true
                                    displayZoomControls = false
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    allowFileAccess = true
                                    if (desktopMode) {
                                        userAgentString = DESKTOP_USER_AGENT
                                    }
                                }

                                setDownloadListener { url, _, _, _, _ ->
                                    try {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (_: Exception) {
                                        Toast.makeText(ctx, "ডাউনলোড শুরু করা যায়নি", Toast.LENGTH_SHORT).show()
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        if (rendererCrashed) return
                                        loadProgress = newProgress
                                        isLoading = newProgress < 100
                                    }

                                    override fun onShowFileChooser(
                                        webView: WebView?,
                                        filePathCallback: ValueCallback<Array<Uri>>?,
                                        fileChooserParams: FileChooserParams?,
                                    ): Boolean {
                                        fileUploadCallback?.onReceiveValue(null)
                                        fileUploadCallback = filePathCallback
                                        return try {
                                            val intent = fileChooserParams?.createIntent()
                                            if (intent != null) {
                                                fileChooserLauncher.launch(intent)
                                                true
                                            } else {
                                                fileUploadCallback = null
                                                false
                                            }
                                        } catch (_: Exception) {
                                            fileUploadCallback = null
                                            false
                                        }
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val uri = request?.url ?: return false
                                        val scheme = uri.scheme?.lowercase() ?: ""
                                        if (scheme == "http" || scheme == "https") {
                                            return false
                                        }
                                        return try {
                                            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            true
                                        } catch (_: Exception) {
                                            true
                                        }
                                    }

                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        if (rendererCrashed) return
                                        if (url != null) currentUrl = url
                                        isLoading = true
                                        pageError = null
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        if (rendererCrashed) return
                                        if (url != null) currentUrl = url
                                        isLoading = false
                                        canGoBack = view?.canGoBack() == true
                                        canGoForward = view?.canGoForward() == true
                                        CookieManager.getInstance().flush()
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?,
                                    ) {
                                        if (rendererCrashed) return
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            pageError = error?.description?.toString()
                                                ?: "ওয়েব পোর্টাল লোড করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করুন।"
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?,
                                    ) {
                                        handler?.cancel()
                                        if (rendererCrashed) return
                                        isLoading = false
                                        pageError = "নিরাপদ SSL সংযোগে সমস্যা হয়েছে। অনুগ্রহ করে বাহ্যিক ব্রাউজারে খুলুন।"
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?,
                                    ): Boolean {
                                        rendererCrashed = true
                                        isLoading = false
                                        canGoBack = false
                                        canGoForward = false
                                        pageError = "ওয়েব ব্রাউজারটি সাময়িকভাবে বন্ধ হয়ে গেছে। আবার চালু করতে নিচের বাটনে চাপুন।"
                                        if (webViewRef === view) {
                                            webViewRef = null
                                        }
                                        destroyWebViewSafely(view)
                                        // Return true so Android keeps the app running instead of crashing it.
                                        return true
                                    }
                                }

                                webViewRef = this
                                loadUrl(startUrl)
                            }
                        },
                        onRelease = { view ->
                            if (webViewRef === view) {
                                webViewRef = null
                            }
                            destroyWebViewSafely(view)
                        },
                    )
                }
            }

            if (pageError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = BdRedPrimary,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "পোর্টাল লোড হয়নি",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = pageError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    if (rendererCrashed || webViewRef == null) {
                                        recreateWebView(currentUrl)
                                    } else {
                                        pageError = null
                                        webViewRef?.loadUrl(currentUrl)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BdGreenPrimary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("আবার চেষ্টা করুন")
                            }
                            OutlinedButton(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(homeUrl)))
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("ব্রাউজারে খুলুন")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("ওয়েব ঠিকানা (URL)") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("ঠিকানা লিখুন") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = urlInput.trim()
                        val target = when {
                            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                            trimmed.isNotBlank() -> "https://$trimmed"
                            else -> homeUrl
                        }
                        if (rendererCrashed || webViewRef == null) {
                            recreateWebView(target)
                        } else {
                            pageError = null
                            currentUrl = target
                            webViewRef?.loadUrl(target)
                        }
                        showUrlDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BdGreenPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("যান")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("বাতিল")
                }
            },
        )
    }
}
