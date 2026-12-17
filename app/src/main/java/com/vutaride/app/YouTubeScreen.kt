package com.vutaride.app

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebStorage
import android.app.Activity
import android.app.DownloadManager.Query
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import android.webkit.DownloadListener
import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import android.net.Uri
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.net.URLEncoder

private const val BROWSER_HOME = "https://m.youtube.com/"
private val BrowserBackground = Color(0xFF101820)
private val BrowserAccent = Color(0xFFB7F36B)
private const val BROWSER_PREFS = "vutaride_browser_store"
private const val HISTORY_KEY = "history_v1"
private const val BOOKMARKS_KEY = "bookmarks_v1"
private const val TABS_KEY = "tabs_v1"
private const val DRIVE_BOOKMARK_SYNC_KEY = "drive_bookmark_sync_enabled"
private const val GEO_ALLOW_KEY = "geo_allow_origins_v1"

private data class BrowserEntry(val title: String, val url: String, val time: Long = System.currentTimeMillis())

private fun readBrowserEntries(context: Context, key: String): List<BrowserEntry> {
    val raw = context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE).getString(key, "[]") ?: "[]"
    return runCatching {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            BrowserEntry(item.optString("title"), item.optString("url"), item.optLong("time"))
        }
    }.getOrDefault(emptyList())
}

private fun writeBrowserEntries(context: Context, key: String, entries: List<BrowserEntry>) {
    val array = JSONArray()
    entries.forEach { entry ->
        array.put(JSONObject().put("title", entry.title).put("url", entry.url).put("time", entry.time))
    }
    context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE).edit().putString(key, array.toString()).apply()
}

private class VutaBrowserTab(val id: Int, val view: WebView, val incognito: Boolean = false) {
    var address by mutableStateOf(BROWSER_HOME)
    var title by mutableStateOf("Tab mới")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(true)
    var canBack by mutableStateOf(false)
    var canForward by mutableStateOf(false)
    var error by mutableStateOf("")
}

private fun disposeBrowserTab(tab: VutaBrowserTab) {
    val webView = tab.view
    runCatching {
        webView.stopLoading()
        webView.onPause()
        webView.pauseTimers()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.loadUrl("about:blank")
        webView.removeAllViews()
        webView.destroy()
    }
}

/** Opens the current YouTube URL in the official app when installed, then falls back to a browser. */
private fun openYouTubeInApp(context: Context, pageUrl: String) {
    val safeUrl = pageUrl.takeIf {
        it.startsWith("https://www.youtube.com/", true) ||
            it.startsWith("https://m.youtube.com/", true) ||
            it.startsWith("https://youtu.be/", true)
    } ?: BROWSER_HOME
    val appIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
        setPackage("com.google.android.youtube")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(appIntent)
    } catch (_: android.content.ActivityNotFoundException) {
        val browserIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(browserIntent)
            Toast.makeText(context, "Chưa tìm thấy ứng dụng YouTube; đã chuyển sang trình duyệt.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Không mở được YouTube. Hãy kiểm tra ứng dụng hoặc kết nối mạng.", Toast.LENGTH_LONG).show()
        }
    } catch (_: Exception) {
        Toast.makeText(context, "Không thể mở ứng dụng YouTube trên thiết bị này.", Toast.LENGTH_LONG).show()
    }
}

/**
 * Multi-tab WebView browser. Each tab owns a persistent WebView instance;
 * inactive tabs remain attached but invisible so media sessions are not destroyed.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeScreen(modifier: Modifier = Modifier, onOpenMap: () -> Unit = {}) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val tabs = remember { mutableStateListOf<VutaBrowserTab>() }
    var nextId by remember { mutableIntStateOf(1) }
    var activeId by remember { mutableIntStateOf(0) }
    val history = remember { mutableStateListOf<BrowserEntry>().apply { addAll(readBrowserEntries(context, HISTORY_KEY)) } }
    val bookmarks = remember { mutableStateListOf<BrowserEntry>().apply { addAll(readBrowserEntries(context, BOOKMARKS_KEY)) } }
    var showLibrary by remember { mutableStateOf("") }
    var incognitoMode by remember { mutableStateOf(false) }
    var readerMode by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }
    var showPermissions by remember { mutableStateOf(false) }
    var driveSync by remember { mutableStateOf(context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE).getBoolean(DRIVE_BOOKMARK_SYNC_KEY, false)) }
    var downloads by remember { mutableStateOf<List<String>>(emptyList()) }
    var privacyMessage by remember { mutableStateOf("") }
    val active = tabs.firstOrNull { it.id == activeId }
    val isYouTubePage = active?.address?.contains("youtube.com", ignoreCase = true) == true || active?.address?.contains("youtu.be", ignoreCase = true) == true

    fun createTab(initialUrl: String = BROWSER_HOME, private: Boolean = incognitoMode): VutaBrowserTab {
        val id = nextId++
        val tab = VutaBrowserTab(id, WebView(context), private)
        val view = tab.view
        view.layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        view.setBackgroundColor(android.graphics.Color.WHITE)
        view.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = if (private) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            if (private) { blockNetworkLoads = false }
            setGeolocationEnabled(true)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            safeBrowsingEnabled = true
            userAgentString = "$userAgentString VutaRideAndroid/3.1.0"
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(view, !private)
        }
        view.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            runCatching {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(mimeType)
                    addRequestHeader("User-Agent", userAgent)
                    setTitle(android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType))
                    setDescription("Đang tải xuống từ VutaRide Browser")
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                        android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType))
                    setAllowedOverMetered(true)
                    setAllowedOverRoaming(false)
                }
                val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                manager.enqueue(request)
                Toast.makeText(context, "Đã bắt đầu tải xuống", Toast.LENGTH_SHORT).show()
            }.onFailure { Toast.makeText(context, "Không thể tải tệp: ${it.message}", Toast.LENGTH_LONG).show() }
        })
        view.webChromeClient = object : WebChromeClient() {
            override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: GeolocationPermissions.Callback?) {
                val allowed = context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE)
                    .getStringSet(GEO_ALLOW_KEY, emptySet()).orEmpty().contains(origin.orEmpty()) && !tab.incognito
                callback?.invoke(origin, allowed, false)
            }
            override fun onPermissionRequest(request: PermissionRequest?) {
                // Camera/microphone are denied until an explicit Android runtime-permission flow is implemented.
                request?.deny()
            }
            override fun onProgressChanged(v: WebView?, value: Int) {
                tab.progress = value
                tab.loading = value < 100
            }
            override fun onReceivedTitle(v: WebView?, title: String?) {
                tab.title = title.orEmpty().ifBlank { "Trang web" }
            }
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView?, request: WebResourceRequest?): Boolean {
                val target = request?.url ?: return false
                when (target.scheme?.lowercase()) {
                    "http", "https" -> return false
                    "vnd.youtube" -> {
                        openYouTubeInApp(context, tab.address)
                        return true
                    }
                    "intent" -> {
                        val externalIntent = runCatching {
                            android.content.Intent.parseUri(target.toString(), android.content.Intent.URI_INTENT_SCHEME)
                        }.getOrNull()
                        val isYouTubeIntent = externalIntent?.`package` == "com.google.android.youtube" ||
                            target.toString().contains("youtube.com", ignoreCase = true) ||
                            target.toString().contains("youtu.be", ignoreCase = true)
                        if (isYouTubeIntent) {
                            val launched = runCatching {
                                val safeIntent = externalIntent ?: error("Liên kết YouTube không hợp lệ")
                                safeIntent.`package` = "com.google.android.youtube"
                                safeIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(safeIntent)
                            }.isSuccess
                            if (!launched) openYouTubeInApp(context, tab.address)
                        } else {
                            Toast.makeText(context, "Liên kết ứng dụng này không được hỗ trợ trong VutaRide.", Toast.LENGTH_SHORT).show()
                        }
                        return true
                    }
                    else -> return true
                }
            }
            override fun onPageStarted(v: WebView?, url: String?, favicon: Bitmap?) {
                tab.loading = true
                tab.error = ""
                if (!url.isNullOrBlank()) tab.address = url
            }
            override fun onPageFinished(v: WebView?, url: String?) {
                tab.loading = false
                tab.progress = 100
                if (!url.isNullOrBlank()) {
                    tab.address = url
                    if (!tab.incognito && url.startsWith("http")) {
                        val entry = BrowserEntry(tab.title.ifBlank { url }, url)
                        history.removeAll { it.url == url }
                        history.add(0, entry)
                        while (history.size > 100) history.removeAt(history.lastIndex)
                        writeBrowserEntries(context, HISTORY_KEY, history.toList())
                    }
                }
                tab.canBack = v?.canGoBack() == true
                tab.canForward = v?.canGoForward() == true
            }
            override fun onReceivedError(v: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                if (request?.isForMainFrame == true) {
                    tab.loading = false
                    tab.error = error?.description?.toString() ?: "Kiểm tra kết nối Internet rồi thử lại."
                }
            }
            override fun onReceivedHttpError(v: WebView?, request: WebResourceRequest?, response: android.webkit.WebResourceResponse?) {
                if (request?.isForMainFrame == true && (response?.statusCode ?: 200) >= 400) {
                    tab.error = "Máy chủ trả về lỗi HTTP ${response?.statusCode}."
                }
            }
        }
        tabs.add(tab)
        activeId = id
        view.loadUrl(initialUrl)
        return tab
    }

    fun loadAddress(tab: VutaBrowserTab, input: String) {
        val value = input.trim()
        if (value.isBlank()) return
        val target = when {
            value.startsWith("https://", true) || value.startsWith("http://", true) -> value
            value.contains('.') && !value.contains(' ') -> "https://$value"
            else -> "https://www.google.com/search?q=${URLEncoder.encode(value, "UTF-8")}"
        }
        tab.address = target
        tab.error = ""
        tab.view.loadUrl(target)
    }

    if (tabs.isEmpty()) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            val saved = context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE).getString(TABS_KEY, null)
            val urls = runCatching { JSONArray(saved ?: "[]").let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.startsWith("http") }.take(8) } }.getOrDefault(emptyList())
            if (urls.isEmpty()) createTab(BROWSER_HOME, false) else urls.forEachIndexed { index, url ->
                val t = createTab(url, false); if (index == 0) activeId = t.id
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(tabs.size, activeId, tabs.map { it.address }) {
        val normalTabs = tabs.filter { !it.incognito }.map { it.address }.filter { it.startsWith("http") }
        context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE).edit()
            .putString(TABS_KEY, JSONArray(normalTabs).toString()).apply()
    }

    BackHandler(enabled = active?.canBack == true) { active?.view?.goBack() }

    DisposableEffect(Unit) {
        onDispose {
            context.findActivity()?.window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            tabs.toList().forEach(::disposeBrowserTab)
            tabs.clear()
        }
    }

    DisposableEffect(lifecycleOwner, tabs.size) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> tabs.forEach { it.view.onResume() }
                Lifecycle.Event.ON_PAUSE -> tabs.forEach { it.view.onPause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier.fillMaxSize().background(BrowserBackground).padding(horizontal = if (isYouTubePage) 3.dp else 10.dp, vertical = if (isYouTubePage) 2.dp else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (isYouTubePage) 3.dp else 7.dp)
    ) {
        if (!isYouTubePage) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("VUTARIDE · BROWSER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Trình duyệt web nhiều tab", color = Color.LightGray, fontSize = 10.sp)
            }
            IconButton(onClick = { createTab() }) {
                Icon(Icons.Default.Add, contentDescription = "Mở tab mới", tint = BrowserAccent)
            }
        }

        // Browser tools are collapsed while YouTube is open to maximize video area.
        if (!isYouTubePage) Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                incognitoMode = !incognitoMode
                if (incognitoMode) createTab(BROWSER_HOME, true)
                else {
                    tabs.filter { it.incognito }.toList().forEach { t -> tabs.remove(t); disposeBrowserTab(t) }
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    WebStorage.getInstance().deleteAllData()
                    if (tabs.none { !it.incognito }) createTab(BROWSER_HOME, false)
                    else activeId = tabs.last { !it.incognito }.id
                }
            }) { Text(if (incognitoMode) "Ẩn danh: BẬT" else "Ẩn danh", color = if (incognitoMode) BrowserAccent else Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = { showPrivacy = true }) { Icon(Icons.Default.Security, null, tint = BrowserAccent); Text("Riêng tư", color = Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = { showDownloads = true; refreshDownloads(context) { downloads = it } }) { Icon(Icons.Default.Download, null, tint = BrowserAccent); Text("Tải xuống", color = Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = {
                driveSync = !driveSync
                context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE).edit().putBoolean(DRIVE_BOOKMARK_SYNC_KEY, driveSync).apply()
                Toast.makeText(context, if (driveSync) "Đã bật tùy chọn đồng bộ dấu trang Drive" else "Đã tắt đồng bộ dấu trang Drive", Toast.LENGTH_SHORT).show()
            }) { Text(if (driveSync) "Drive ✓" else "Drive", color = if (driveSync) BrowserAccent else Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = {
                val current = active
                if (current != null) {
                    val existing = bookmarks.indexOfFirst { it.url == current.address }
                    if (existing >= 0) bookmarks.removeAt(existing)
                    else bookmarks.add(0, BrowserEntry(current.title.ifBlank { current.address }, current.address))
                    writeBrowserEntries(context, BOOKMARKS_KEY, bookmarks.toList())
                }
            }) { Icon(Icons.Default.Bookmark, null, tint = BrowserAccent); Text("Dấu trang", color = Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = { showLibrary = "bookmarks" }) { Text("Đã lưu (${bookmarks.size})", color = Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = { showLibrary = "history" }) { Icon(Icons.Default.History, null, tint = BrowserAccent); Text("Lịch sử", color = Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = {
                readerMode = !readerMode
                active?.let { if (readerMode) it.view.evaluateJavascript(READER_SCRIPT, null) else it.view.reload() }
            }) { Icon(Icons.Default.Visibility, null, tint = BrowserAccent); Text("Đọc", color = Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = { showPermissions = true }) { Icon(Icons.Default.Security, null, tint = BrowserAccent); Text("Quyền", color = Color.White, fontSize = 11.sp, maxLines = 1) }
            TextButton(onClick = {
                fullscreen = !fullscreen
                val activity = context.findActivity()
                if (fullscreen) activity?.window?.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
                else activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            }) { Icon(if (fullscreen) Icons.Default.CloseFullscreen else Icons.Default.Fullscreen, null, tint = BrowserAccent) }
        }

        if (isYouTubePage) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenMap) {
                    Text("Bản đồ", color = BrowserAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                TextButton(onClick = { openYouTubeInApp(context, active?.address ?: BROWSER_HOME) }) {
                    Text("Mở ứng dụng YouTube", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                Surface(
                    color = if (tab.id == activeId) Color(0xFF35472A) else Color(0xFF263640),
                    shape = RoundedCornerShape(18.dp),
                    onClick = { activeId = tab.id }
                ) {
                    Row(Modifier.padding(start = 12.dp, end = 5.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tab.title.ifBlank { "Tab" }.take(16), color = Color.White, fontSize = 11.sp, maxLines = 1)
                        IconButton(onClick = {
                            val removed = tabs.firstOrNull { it.id == tab.id }
                            if (removed != null) {
                                // Select a surviving tab before detaching the active WebView.
                                val replacement = if (tabs.size == 1) createTab(BROWSER_HOME, false) else null
                                if (activeId == removed.id && replacement == null) {
                                    activeId = tabs.lastOrNull { it.id != removed.id }?.id ?: 0
                                }
                                tabs.remove(removed)
                                disposeBrowserTab(removed)
                                if (replacement != null) activeId = replacement.id
                            }
                        }, modifier = Modifier.height(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng tab", tint = Color.LightGray)
                        }
                    }
                }
            }
        }

        if (active != null && !isYouTubePage) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = active.address,
                    onValueChange = { active.address = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                    label = { Text("Địa chỉ website hoặc tìm kiếm") },
                    shape = RoundedCornerShape(12.dp)
                )
                IconButton(onClick = { loadAddress(active, active.address) }) {
                    Icon(Icons.Default.Search, contentDescription = "Mở địa chỉ", tint = BrowserAccent)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { active.view.goBack() }, enabled = active.canBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = if (active.canBack) Color.White else Color.Gray)
                }
                IconButton(onClick = { active.view.goForward() }, enabled = active.canForward) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Tiến", tint = if (active.canForward) Color.White else Color.Gray)
                }
                IconButton(onClick = { active.error = ""; active.view.reload() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Tải lại", tint = Color.White)
                }
                IconButton(onClick = { active.address = BROWSER_HOME; active.error = ""; active.view.loadUrl(BROWSER_HOME) }) {
                    Icon(Icons.Default.Home, contentDescription = "Trang chủ", tint = Color.White)
                }
                IconButton(onClick = { active.view.stopLoading(); active.loading = false }) {
                    Icon(Icons.Default.Stop, contentDescription = "Dừng tải", tint = Color.White)
                }
            }

            if (active.loading || active.progress in 1..99) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { active.progress.coerceIn(0, 100) / 100f },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = BrowserAccent
                )
            }
            if (active.error.isNotBlank()) {
                Surface(color = Color(0xFF293640), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Không tải được trang", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(active.error, color = Color.LightGray, fontSize = 12.sp)
                        Button(onClick = { active.error = ""; active.view.reload() }) { Text("Thử lại") }
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            tabs.forEach { tab ->
                AndroidView(
                    factory = { tab.view },
                    modifier = Modifier.fillMaxSize().zIndex(if (tab.id == activeId) 1f else 0f),
                    update = { view ->
                        view.visibility = if (tab.id == activeId) View.VISIBLE else View.INVISIBLE
                    }
                )
            }
            if (active == null) {
                CircularProgressIndicator(color = BrowserAccent, modifier = Modifier.align(Alignment.Center))
            }
        }
        if (active != null && !isYouTubePage) {
            Text((if (active.incognito) "ẨN DANH · " else "") + active.title, color = Color.LightGray, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (active != null && isYouTubePage && (active.loading || active.progress in 1..99)) {
            androidx.compose.material3.LinearProgressIndicator(
                progress = { active.progress.coerceIn(0, 100) / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = BrowserAccent
            )
        }
        if (active != null && isYouTubePage && active.error.isNotBlank()) {
            Surface(color = Color(0xFF293640), shape = RoundedCornerShape(10.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(active.error, color = Color.LightGray, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 2)
                    TextButton(onClick = { active.error = ""; active.view.reload() }) { Text("Thử lại", color = BrowserAccent, fontSize = 10.sp) }
                }
            }
        }
    }

    if (showLibrary.isNotBlank()) {
        val isBookmarks = showLibrary == "bookmarks"
        val entries = if (isBookmarks) bookmarks else history
        AlertDialog(
            onDismissRequest = { showLibrary = "" },
            containerColor = Color(0xFF17232C),
            title = { Text(if (isBookmarks) "Dấu trang" else "Lịch sử duyệt web", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (entries.isEmpty()) Text(if (isBookmarks) "Chưa có dấu trang." else "Chưa có lịch sử.", color = Color.LightGray)
                    entries.take(30).forEach { entry ->
                        Column {
                            TextButton(onClick = {
                                val tab = tabs.firstOrNull { it.id == activeId } ?: createTab()
                                loadAddress(tab, entry.url)
                                showLibrary = ""
                            }) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(entry.title.ifBlank { entry.url }, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(entry.url, color = BrowserAccent, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (isBookmarks) TextButton(onClick = {
                                bookmarks.removeAll { it.url == entry.url }
                                writeBrowserEntries(context, BOOKMARKS_KEY, bookmarks.toList())
                            }) { Text("Xóa dấu trang", color = Color(0xFFFFA36B), fontSize = 10.sp) }
                        }
                    }
                    if (isBookmarks) {
                        TextButton(enabled = driveSync, onClick = {
                            scope.launch {
                                runCatching { DriveBookmarksSync.sync(context, bookmarks.map { BrowserBookmark(it.title, it.url, it.time) }) }
                                    .onSuccess { merged ->
                                        bookmarks.clear(); bookmarks.addAll(merged.map { BrowserEntry(it.title, it.url, it.time) })
                                        writeBrowserEntries(context, BOOKMARKS_KEY, merged.map { BrowserEntry(it.title, it.url, it.time) })
                                        Toast.makeText(context, "Đã đồng bộ ${merged.size} dấu trang với Google Drive", Toast.LENGTH_LONG).show()
                                    }
                                    .onFailure { Toast.makeText(context, "Đồng bộ thất bại: ${it.message}", Toast.LENGTH_LONG).show() }
                            }
                        }) { Text(if (driveSync) "Đồng bộ Google Drive" else "Bật Drive ở thanh trên để đồng bộ", color = if (driveSync) BrowserAccent else Color.Gray) }
                    }
                }
            },
            confirmButton = {
                Row {
                    if (!isBookmarks) TextButton(onClick = {
                        history.clear()
                        writeBrowserEntries(context, HISTORY_KEY, emptyList())
                    }) { Text("Xóa lịch sử", color = Color(0xFFFFA36B)) }
                    TextButton(onClick = { showLibrary = "" }) { Text("Đóng", color = BrowserAccent) }
                }
            }
        )
    }
    if (showPrivacy) AlertDialog(
        onDismissRequest = { showPrivacy = false }, containerColor = Color(0xFF17232C),
        title = { Text("Quyền riêng tư", color = Color.White) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Chế độ ẩn danh không lưu lịch sử và tab sau khi đóng. Lưu ý: WebView Android dùng kho cookie chung trong cùng ứng dụng; chế độ này chưa đạt mức cô lập cookie như Chrome.", color = Color(0xFFFFC078), fontSize = 11.sp)
            Text("Xóa dữ liệu duyệt web trên thiết bị này.", color = Color.LightGray)
            Text("Lưu ý: cookie và bộ nhớ WebView dùng chung giữa các tab thông thường; xóa chúng sẽ đăng xuất khỏi một số website.", color = Color(0xFFFFC078), fontSize = 11.sp)
            Text(privacyMessage, color = BrowserAccent, fontSize = 11.sp)
        } },
        confirmButton = { TextButton(onClick = {
            history.clear(); writeBrowserEntries(context, HISTORY_KEY, emptyList())
            CookieManager.getInstance().removeAllCookies { }
            CookieManager.getInstance().flush(); WebStorage.getInstance().deleteAllData()
            context.cacheDir.listFiles()?.filter { it.name.contains("webview", true) }?.forEach { it.deleteRecursively() }
            privacyMessage = "Đã yêu cầu xóa lịch sử, cookie và dữ liệu website."; tabs.filter { !it.incognito }.forEach { it.view.clearCache(true) }
        }) { Text("Xóa dữ liệu", color = Color(0xFFFFA36B)) } },
        dismissButton = { TextButton(onClick = { showPrivacy = false }) { Text("Đóng", color = BrowserAccent) } }
    )

    if (showPermissions) AlertDialog(
        onDismissRequest = { showPermissions = false }, containerColor = Color(0xFF17232C),
        title = { Text("Quyền website", color = Color.White) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Website hiện tại: ${active?.address?.let { originOf(it) } ?: "Không có"}", color = Color.LightGray, fontSize = 11.sp)
            Text("Vị trí chỉ được cho phép khi bạn bật cho website hiện tại. Camera và microphone hiện bị từ chối mặc định.", color = Color.LightGray, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                var allowed by remember(active?.address) {
                    mutableStateOf(context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE).getStringSet(GEO_ALLOW_KEY, emptySet()).orEmpty().contains(active?.address?.let { originOf(it) }.orEmpty()))
                }
                Checkbox(checked = allowed, onCheckedChange = { checked ->
                    allowed = checked
                    val prefs = context.getSharedPreferences(BROWSER_PREFS, Context.MODE_PRIVATE)
                    val set = prefs.getStringSet(GEO_ALLOW_KEY, emptySet()).orEmpty().toMutableSet()
                    val origin = active?.address?.let { originOf(it) }.orEmpty()
                    if (checked && origin.isNotBlank()) set.add(origin) else set.remove(origin)
                    prefs.edit().putStringSet(GEO_ALLOW_KEY, set).apply()
                    active?.view?.reload()
                })
                Text("Cho phép vị trí cho website này", color = Color.White, fontSize = 12.sp)
            }
        } },
        confirmButton = { TextButton(onClick = { showPermissions = false }) { Text("Xong", color = BrowserAccent) } }
    )

    if (showDownloads) AlertDialog(
        onDismissRequest = { showDownloads = false }, containerColor = Color(0xFF17232C),
        title = { Text("Quản lý tải xuống", color = Color.White) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (downloads.isEmpty()) Text("Chưa có mục tải xuống hoặc DownloadManager không trả về dữ liệu.", color = Color.LightGray)
            downloads.take(30).forEach { Text(it, color = Color.White, fontSize = 11.sp) }
            TextButton(onClick = { refreshDownloads(context) { downloads = it } }) { Text("Làm mới", color = BrowserAccent) }
            Text("Tạm dừng/tiếp tục phụ thuộc hỗ trợ của Android DownloadManager; mở danh sách hệ thống để thao tác chi tiết.", color = Color.LightGray, fontSize = 10.sp)
        } },
        confirmButton = { TextButton(onClick = { showDownloads = false; runCatching { context.startActivity(android.content.Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) } }) { Text("Mở trình quản lý Android", color = BrowserAccent) } },
        dismissButton = { TextButton(onClick = { showDownloads = false }) { Text("Đóng", color = Color.White) } }
    )

}


private const val READER_SCRIPT = """(function(){const a=document.querySelector('article')||document.querySelector('main')||document.body;const t=(a.innerText||'').trim();document.documentElement.innerHTML='<html><head><meta name=viewport content=width=device-width,initial-scale=1><title>Chế độ đọc</title><style>body{font:18px/1.7 system-ui;max-width:760px;margin:36px auto;padding:0 22px;color:#222;background:#fafafa;white-space:pre-wrap}h1{font-size:28px}</style></head><body><h1>'+((document.title||'Bài viết').replace(/[&<>]/g,''))+'</h1>'+t.replace(/[&<>]/g,' ')+'</body></html>';})();"""

private fun originOf(url: String): String = runCatching { val u = android.net.Uri.parse(url); "${u.scheme}://${u.host}" }.getOrDefault("")

private fun refreshDownloads(context: Context, done: (List<String>) -> Unit) {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val result = mutableListOf<String>()
    runCatching {
        manager.query(DownloadManager.Query()).use { cursor ->
            val id = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
            val title = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
            val status = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val total = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val soFar = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            while (cursor.moveToNext()) {
                val st = when (cursor.getInt(status)) {
                    DownloadManager.STATUS_SUCCESSFUL -> "Hoàn tất"
                    DownloadManager.STATUS_FAILED -> "Thất bại"
                    DownloadManager.STATUS_PAUSED -> "Tạm dừng"
                    DownloadManager.STATUS_PENDING -> "Đang chờ"
                    DownloadManager.STATUS_RUNNING -> "Đang tải"
                    else -> "Không rõ"
                }
                val bytes = cursor.getLong(soFar).coerceAtLeast(0)
                val all = cursor.getLong(total).coerceAtLeast(0)
                val pct = if (all > 0) " · ${bytes * 100 / all}%" else ""
                result.add("${cursor.getLong(id)} · ${cursor.getString(title)} · $st$pct")
            }
        }
    }
    done(result)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
