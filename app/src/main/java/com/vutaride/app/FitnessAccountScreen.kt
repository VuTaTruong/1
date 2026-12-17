package com.vutaride.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.app.Activity
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private val AccountInk = Color(0xFF101820)
private val AccountPanel = Color(0xFF1B2933)
private val AccountLime = Color(0xFFB7F36B)

@Composable
fun FitnessAccountScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vutaride_profile", Context.MODE_PRIVATE) }
    var fullName by remember { mutableStateOf(prefs.getString("full_name", "") ?: "") }
    var email by remember { mutableStateOf(prefs.getString("email", "") ?: "") }
    var phone by remember { mutableStateOf(prefs.getString("phone", "") ?: "") }
    var birthDate by remember { mutableStateOf(prefs.getString("birth_date", "") ?: "") }
    var emergencyContact by remember { mutableStateOf(prefs.getString("emergency_contact", "") ?: "") }
    var message by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var showDriveRestoreConfirm by remember { mutableStateOf(false) }
    var showAppExitConfirm by remember { mutableStateOf(false) }
    var signedInEmail by remember { mutableStateOf(GoogleSignIn.getLastSignedInAccount(context)?.email.orEmpty()) }
    val scope = rememberCoroutineScope()
    val googleLauncher = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                try {
                    val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
                    check(GoogleSignIn.hasPermissions(account, com.google.android.gms.common.api.Scope(DriveBackupManager.DRIVE_SCOPE))) {
                        "Google chưa cấp quyền Google Drive. Vui lòng đăng nhập lại và chấp thuận quyền truy cập Drive."
                    }
                    signedInEmail = account.email.orEmpty()
                    email = signedInEmail
                    prefs.edit().putString("email", email).apply()
                    DriveBackupManager.scheduleDaily(context)
                    message = "Đã đăng nhập Google và bật sao lưu Google Drive hằng ngày."
                } catch (e: Exception) { message = "Đăng nhập thất bại: ${e.message ?: "hãy kiểm tra cấu hình OAuth Google và quyền Drive"}" }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            try {
                exportVutaRideBackup(context, uri)
                message = "Đã tạo bản sao lưu thành công."
            } catch (e: Exception) {
                message = "Không thể sao lưu: ${e.message ?: "lỗi không xác định"}"
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                importVutaRideBackup(context, uri)
                message = "Đã khôi phục dữ liệu. Hãy đóng và mở lại ứng dụng để nạp dữ liệu mới."
                fullName = prefs.getString("full_name", "") ?: ""
                email = prefs.getString("email", "") ?: ""
                phone = prefs.getString("phone", "") ?: ""
                birthDate = prefs.getString("birth_date", "") ?: ""
                emergencyContact = prefs.getString("emergency_contact", "") ?: ""
            } catch (e: Exception) {
                message = "Không thể khôi phục: ${e.message ?: "tệp không hợp lệ"}"
            }
        }
    }

    if (showAppExitConfirm) {
        AlertDialog(
            onDismissRequest = { showAppExitConfirm = false },
            title = { Text("Đăng xuất ứng dụng?") },
            text = { Text("Thao tác này sẽ dừng phát nhạc, kết thúc ghi GPS đang chạy và đóng VutaRide. Hồ sơ, lịch sử và tài khoản Google Drive vẫn được giữ nguyên.") },
            confirmButton = {
                TextButton(onClick = {
                    showAppExitConfirm = false
                    // Stop foreground services explicitly; finishAffinity alone leaves
                    // Media3 audio playing because playback is owned by a Service.
                    runCatching {
                        context.startService(Intent(context, MusicPlaybackService::class.java).setAction(MusicPlaybackService.ACTION_STOP))
                    }
                    runCatching {
                        context.startService(Intent(context, RideTrackingService::class.java).setAction(RideTrackingService.ACTION_STOP))
                    }
                    (context as? Activity)?.finishAffinity()
                }) { Text("ĐĂNG XUẤT & ĐÓNG ỨNG DỤNG") }
            },
            dismissButton = { TextButton(onClick = { showAppExitConfirm = false }) { Text("HỦY") } }
        )
    }

    if (showDriveRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showDriveRestoreConfirm = false },
            title = { Text("Khôi phục dữ liệu từ Google Drive?") },
            text = { Text("Thao tác này sẽ thay thế lịch sử tập luyện và hồ sơ hiện tại bằng bản sao lưu mới nhất trên Drive. Hãy chắc chắn bạn muốn tiếp tục.") },
            confirmButton = {
                TextButton(onClick = {
                    showDriveRestoreConfirm = false
                    scope.launch { try { message = DriveBackupManager.restoreLatest(context) } catch (e: Exception) { message = "Khôi phục Drive thất bại: ${e.message}" } }
                }) { Text("KHÔI PHỤC") }
            },
            dismissButton = { TextButton(onClick = { showDriveRestoreConfirm = false }) { Text("HỦY") } }
        )
    }

    if (showSettings) {
        Column(Modifier.fillMaxSize()) {
            TextButton(onClick = { showSettings = false }) { Text("← QUAY LẠI TÀI KHOẢN", color = AccountLime) }
            RideSettingsScreen()
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = AccountPanel, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("VUTARIDE 2.2.0", color = AccountLime, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Text("Hồ sơ & dữ liệu của bạn", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Quản lý thông tin cá nhân, tài khoản trên thiết bị và bản sao lưu.", color = Color.LightGray, fontSize = 12.sp)
            }
        }
        Surface(color = AccountPanel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("THÔNG TIN CÁ NHÂN", color = AccountLime, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                ProfileField("Họ và tên", fullName) { fullName = it }
                ProfileField("Email", email) { email = it }
                ProfileField("Số điện thoại", phone) { phone = it }
                ProfileField("Ngày sinh (dd/mm/yyyy)", birthDate) { birthDate = it }
                ProfileField("Liên hệ khẩn cấp", emergencyContact) { emergencyContact = it }
                Button(onClick = {
                    prefs.edit().putString("full_name", fullName.trim()).putString("email", email.trim())
                        .putString("phone", phone.trim()).putString("birth_date", birthDate.trim())
                        .putString("emergency_contact", emergencyContact.trim()).apply()
                    message = "Đã lưu hồ sơ trên thiết bị."
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = AccountLime)) {
                    Text("LƯU THÔNG TIN", color = AccountInk, fontWeight = FontWeight.Bold)
                }
            }
        }
        Surface(color = AccountPanel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TÀI KHOẢN & ĐĂNG NHẬP", color = AccountLime, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(if (signedInEmail.isBlank()) "Đăng nhập Google để cấp quyền lưu bản sao lưu VutaRide vào thư mục riêng trên Google Drive." else "Đã kết nối Google Drive: $signedInEmail", color = Color.LightGray, fontSize = 12.sp)
                if (signedInEmail.isBlank()) {
                    Button(onClick = {
                        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestEmail()
                            .requestScopes(com.google.android.gms.common.api.Scope(DriveBackupManager.DRIVE_SCOPE))
                            .build()
                        googleLauncher.launch(GoogleSignIn.getClient(context, options).signInIntent)
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = AccountLime)) {
                        Text("ĐĂNG NHẬP BẰNG GOOGLE", color = AccountInk, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text("Sao lưu tự động mỗi 24 giờ khi có kết nối mạng và pin không yếu.", color = Color.LightGray, fontSize = 12.sp)
                    OutlinedButton(onClick = { scope.launch { try { GoogleSignIn.getClient(context, GoogleSignInOptions.DEFAULT_SIGN_IN).signOut().await(); DriveBackupManager.cancelDaily(context); signedInEmail = ""; message = "Đã đăng xuất Google và tạm dừng sao lưu tự động." } catch (e: Exception) { message = "Không thể đăng xuất: ${e.message}" } } }, modifier = Modifier.fillMaxWidth()) {
                        Text("ĐĂNG XUẤT GOOGLE", color = Color.White)
                    }
                }
            }
        }
        Surface(color = AccountPanel, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SAO LƯU & KHÔI PHỤC", color = AccountLime, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Bản sao lưu được lưu trong thư mục VutaRide Backups trên Google Drive của bạn. Ứng dụng giữ tối đa 30 bản gần nhất.", color = Color.LightGray, fontSize = 12.sp)
                Text(DriveBackupManager.lastBackupLabel(context), color = AccountLime, fontSize = 12.sp)
                Button(onClick = {
                    if (signedInEmail.isBlank()) message = "Hãy đăng nhập Google trước."
                    else scope.launch { try { message = DriveBackupManager.backupNow(context) } catch (e: Exception) { message = "Sao lưu Drive thất bại: ${e.message}" } }
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = AccountLime)) {
                    Text("SAO LƯU NGAY LÊN GOOGLE DRIVE", color = AccountInk, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = {
                    if (signedInEmail.isBlank()) message = "Hãy đăng nhập Google trước."
                    else showDriveRestoreConfirm = true
                }, modifier = Modifier.fillMaxWidth()) { Text("KHÔI PHỤC BẢN MỚI NHẤT TỪ DRIVE", color = Color.White) }
                OutlinedButton(onClick = { exportLauncher.launch("VutaRide_Backup.zip") }, modifier = Modifier.fillMaxWidth()) {
                    Text("XUẤT TỆP ZIP NGOẠI TUYẾN", color = Color.White)
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("NHẬP TỆP ZIP NGOẠI TUYẾN", color = Color.White)
                }
            }
        }
        OutlinedButton(onClick = { showSettings = true }, modifier = Modifier.fillMaxWidth()) {
            Text("THIẾT LẬP ỨNG DỤNG", color = Color.White)
        }
        OutlinedButton(
            onClick = { showAppExitConfirm = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8A80))
        ) {
            Text("ĐĂNG XUẤT & ĐÓNG ỨNG DỤNG", fontWeight = FontWeight.Bold)
        }
        if (message.isNotBlank()) Text(message, color = AccountLime, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ProfileField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onValueChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth(), singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White, unfocusedTextColor = Color.White,
            focusedBorderColor = AccountLime, unfocusedBorderColor = Color.Gray,
            focusedLabelColor = AccountLime, unfocusedLabelColor = Color.LightGray,
            cursorColor = AccountLime
        ))
}

private fun exportVutaRideBackup(context: Context, destination: Uri) {
    val guard = RideDatabase(context)
    val unfinishedRide = try { guard.getUnfinishedRide() } finally { guard.close() }
    require(unfinishedRide == null) { "Hãy kết thúc chuyến tập đang ghi trước khi sao lưu." }
    val dbFile = context.getDatabasePath("vutaride.db")
    require(dbFile.exists()) { "Chưa có dữ liệu lịch sử để sao lưu." }
    // Flush SQLite's write-ahead log into the main database before copying.
    val sqlite = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
    try { sqlite.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() } } finally { sqlite.close() }
    val profileFile = File(context.applicationInfo.dataDir, "shared_prefs/vutaride_profile.xml")
    context.contentResolver.openOutputStream(destination)?.use { output ->
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("vutaride.db"))
            dbFile.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
            if (profileFile.exists()) {
                zip.putNextEntry(ZipEntry("vutaride_profile.xml"))
                profileFile.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    } ?: error("Không thể ghi tệp sao lưu.")
}

private fun importVutaRideBackup(context: Context, source: Uri) {
    val guard = RideDatabase(context)
    val unfinishedRide = try { guard.getUnfinishedRide() } finally { guard.close() }
    require(unfinishedRide == null) { "Hãy kết thúc chuyến tập đang ghi trước khi khôi phục." }
    val tempDb = File(context.cacheDir, "restore_vutaride.db")
    val tempProfile = File(context.cacheDir, "restore_vutaride_profile.xml")
    tempDb.delete(); tempProfile.delete()
    context.contentResolver.openInputStream(source)?.use { input ->
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                when (entry.name) {
                    "vutaride.db" -> tempDb.outputStream().use { zip.copyTo(it) }
                    "vutaride_profile.xml" -> tempProfile.outputStream().use { zip.copyTo(it) }
                    else -> { /* Ignore unrecognized archive entries. */ }
                }
                zip.closeEntry()
            }
        }
    } ?: error("Không thể đọc tệp.")
    require(tempDb.exists() && tempDb.length() > 0L) { "Tệp sao lưu không chứa cơ sở dữ liệu VutaRide." }
    // Validate the incoming SQLite file before replacing the active database.
    val checkDb = SQLiteDatabase.openDatabase(tempDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
    try {
        checkDb.rawQuery("PRAGMA quick_check", null).use { cursor ->
            require(cursor.moveToFirst() && cursor.getString(0) == "ok") { "Cơ sở dữ liệu sao lưu bị lỗi." }
        }
    } finally { checkDb.close() }

    val target = context.getDatabasePath("vutaride.db")
    target.parentFile?.mkdirs()
    if (target.exists()) {
        val active = SQLiteDatabase.openDatabase(target.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        try { active.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() } } finally { active.close() }
    }
    File(target.absolutePath + "-wal").delete()
    File(target.absolutePath + "-shm").delete()
    tempDb.copyTo(target, overwrite = true)
    if (tempProfile.exists()) {
        val profile = File(context.applicationInfo.dataDir, "shared_prefs/vutaride_profile.xml")
        profile.parentFile?.mkdirs()
        tempProfile.copyTo(profile, overwrite = true)
    }
    tempDb.delete(); tempProfile.delete()
}
