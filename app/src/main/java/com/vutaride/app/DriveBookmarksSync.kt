package com.vutaride.app

import android.content.Context
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.Scope
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Opt-in, two-way merge of browser bookmarks only. No history, cookies or passwords are uploaded. */
object DriveBookmarksSync {
    private const val NAME = "VutaRide_Bookmarks.json"
    private const val MIME = "application/json"
    private const val API = "https://www.googleapis.com/drive/v3/files"
    private const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"

    suspend fun sync(context: Context, local: List<BrowserBookmark>): List<BrowserBookmark> = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context)
            ?: error("Hãy đăng nhập Google và cấp quyền Google Drive trước.")
        check(GoogleSignIn.hasPermissions(account, Scope(DriveBackupManager.DRIVE_SCOPE))) {
            "Tài khoản chưa cấp quyền Google Drive cho VutaRide."
        }
        val googleAccount = account.account ?: error("Không lấy được tài khoản Google.")
        val token = GoogleAuthUtil.getToken(context, googleAccount, "oauth2:${DriveBackupManager.DRIVE_SCOPE}")
        fun request(url: String, method: String = "GET", body: ByteArray? = null, contentType: String? = null): Pair<Int, ByteArray> {
            val c = URL(url).openConnection() as HttpURLConnection
            try {
                c.requestMethod = method; c.connectTimeout = 25000; c.readTimeout = 45000
                c.setRequestProperty("Authorization", "Bearer $token")
                if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", contentType ?: MIME); c.outputStream.use { it.write(body) } }
                val code = c.responseCode
                val stream = if (code in 200..299) c.inputStream else c.errorStream
                val bytes = stream?.use { it.readBytes() } ?: byteArrayOf()
                if (code !in 200..299) error("Google Drive HTTP $code: ${bytes.toString(Charsets.UTF_8).take(300)}")
                return code to bytes
            } finally { c.disconnect() }
        }
        val q = "name='$NAME' and trashed=false"
        val list = JSONObject(request("$API?q=${URLEncoder.encode(q, "UTF-8")}&fields=files(id,name)&pageSize=10").second.toString(Charsets.UTF_8)).optJSONArray("files") ?: JSONArray()
        val fileId = if (list.length() > 0) list.getJSONObject(0).optString("id") else ""
        val remote = if (fileId.isNotBlank()) runCatching {
            val raw = request("$API/${URLEncoder.encode(fileId, "UTF-8")}?alt=media").second.toString(Charsets.UTF_8)
            JSONArray(raw)
        }.getOrDefault(JSONArray()) else JSONArray()

        val byUrl = linkedMapOf<String, BrowserBookmark>()
        fun add(entry: BrowserBookmark) { if (entry.url.startsWith("http")) {
            val old = byUrl[entry.url]
            if (old == null || entry.time > old.time) byUrl[entry.url] = entry
        } }
        for (i in 0 until remote.length()) remote.optJSONObject(i)?.let { add(BrowserBookmark(it.optString("title"), it.optString("url"), it.optLong("time"))) }
        local.forEach(::add)
        val merged = byUrl.values.sortedByDescending { it.time }.take(500)
        val payload = JSONArray().apply { merged.forEach { put(JSONObject().put("title", it.title).put("url", it.url).put("time", it.time)) } }.toString().toByteArray(Charsets.UTF_8)
        if (fileId.isBlank()) {
            val boundary = "vutaride_bookmarks_${System.currentTimeMillis()}"
            val metadata = JSONObject().put("name", NAME).put("mimeType", MIME).toString().toByteArray()
            val body = java.io.ByteArrayOutputStream().apply {
                write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray()); write(metadata)
                write("\r\n--$boundary\r\nContent-Type: $MIME\r\n\r\n".toByteArray()); write(payload); write("\r\n--$boundary--".toByteArray())
            }.toByteArray()
            request("$UPLOAD?uploadType=multipart&fields=id", "POST", body, "multipart/related; boundary=$boundary")
        } else request("$UPLOAD/${URLEncoder.encode(fileId, "UTF-8")}?uploadType=media", "PATCH", payload, MIME)
        merged
    }
}

data class BrowserBookmark(val title: String, val url: String, val time: Long)
