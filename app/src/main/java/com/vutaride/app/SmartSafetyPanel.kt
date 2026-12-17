package com.vutaride.app

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract
import android.database.Cursor
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vutaride.app.protection.SpamPolicy
import com.vutaride.app.protection.SpamStore
import com.vutaride.app.protection.SmsRisk
import com.vutaride.app.protection.SmsScamAnalyzer
import com.vutaride.app.protection.QuietScheduleStore
import java.util.UUID

private val SafetyInk = Color(0xFF0B1118)
private val SafetyPanel = Color(0xFF17232E)
private val SafetyAccent = Color(0xFFD8BD82)
private val SafetyLine = Color(0xFF34414D)


private data class NumberPickRow(val id: String, val number: String, val label: String)

private fun loadNumberPickerRows(context: Context, source: String): List<NumberPickRow> {
    val resolver = context.contentResolver
    val rows = mutableListOf<NumberPickRow>()
    val uri: android.net.Uri
    val projection: Array<String>
    val sortOrder: String
    when (source) {
        "CONTACTS" -> {
            uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            projection = arrayOf(ContactsContract.CommonDataKinds.Phone._ID, ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC"
        }
        "CALLS" -> {
            uri = CallLog.Calls.CONTENT_URI
            projection = arrayOf(CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME)
            sortOrder = "${CallLog.Calls.DATE} DESC"
        }
        else -> {
            uri = android.net.Uri.parse("content://sms")
            projection = arrayOf("_id", "address", "body")
            sortOrder = "date DESC"
        }
    }
    runCatching {
        resolver.query(uri, projection, null, null, sortOrder)?.use { cursor ->
            val idIndex = cursor.getColumnIndex(projection[0])
            val numberIndex = cursor.getColumnIndex(projection[1])
            val labelIndex = cursor.getColumnIndex(projection[2])
            while (cursor.moveToNext() && rows.size < 200) {
                val id = if (idIndex >= 0) cursor.getString(idIndex).orEmpty() else ""
                val number = if (numberIndex >= 0) cursor.getString(numberIndex).orEmpty().trim() else ""
                val rawLabel = if (labelIndex >= 0) cursor.getString(labelIndex).orEmpty() else ""
                if (number.isNotBlank()) {
                    val label = if (source == "SMS") rawLabel.replace(Regex("\\s+"), " ").take(72).ifBlank { "Tin nhắn SMS" } else rawLabel.ifBlank { number }
                    rows += NumberPickRow(id.ifBlank { "$number-${rows.size}" }, number, label)
                }
            }
        }
    }
    return rows.distinctBy { it.number }.take(100)
}

/** Local call allow/block lists, contact policies, weekly quiet hours and SMS scam checker. */
@Composable
internal fun SmartSafetyPanel() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SpamPolicy.PREFS, Context.MODE_PRIVATE) }
    val store = remember { SpamStore(context) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var callRoleHeld by remember { mutableStateOf(hasCallScreeningRole(context)) }
    var smsRoleHeld by remember { mutableStateOf(hasSmsRole(context)) }
    var smsKeywords by remember { mutableStateOf(prefs.getString("sms_block_keywords", "").orEmpty()) }
    var smsAutoFilter by remember { mutableStateOf(prefs.getBoolean("sms_auto_filter_scam", true)) }
    var smsFilterEnabled by remember { mutableStateOf(prefs.getBoolean("sms_filter_enabled", true)) }
    var contactsGranted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) }
    var callLogGranted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED) }
    var smsReadGranted by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) }
    var pickerSource by remember { mutableStateOf<String?>(null) }
    var pickerRows by remember { mutableStateOf<List<NumberPickRow>>(emptyList()) }
    var pickerSelected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var enabled by remember { mutableStateOf(prefs.getBoolean(SpamPolicy.ENABLED, true)) }
    var blockContacts by remember { mutableStateOf(prefs.getBoolean("block_contacts", false)) }
    var blockOutside by remember { mutableStateOf(prefs.getBoolean(SpamPolicy.BLOCK_NOT_CONTACTS, false)) }
    var blockHidden by remember { mutableStateOf(prefs.getBoolean(SpamPolicy.BLOCK_UNKNOWN, false)) }
    var blockListCalls by remember { mutableStateOf(prefs.getBoolean("call_block_list", true)) }
    var blockListSms by remember { mutableStateOf(prefs.getBoolean("sms_block_list", true)) }
    var scheduleRules by remember { mutableStateOf(QuietScheduleStore.list(context)) }
    var editingScheduleId by remember { mutableStateOf<String?>(null) }
    var scheduleName by remember { mutableStateOf("Lịch mới") }
    var startText by remember { mutableStateOf("22:00") }
    var endText by remember { mutableStateOf("07:00") }
    var scheduleDays by remember { mutableStateOf((1..7).toSet()) }
    var scheduleDate by remember { mutableStateOf("") }
    var scheduleError by remember { mutableStateOf("") }
    var newNumber by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    var smsText by remember { mutableStateOf("") }
    var smsResult by remember { mutableStateOf<SmsRisk?>(null) }
    var smsInboxTab by remember { mutableStateOf("IN") }
    var smsInboxQuery by remember { mutableStateOf("") }
    var smsImportantOnly by remember { mutableStateOf(false) }
    var expandedSmsId by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var listTab by remember { mutableStateOf("BLOCK") }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { callRoleHeld = hasCallScreeningRole(context) }
    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { contactsGranted = it }
    val callLogPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { callLogGranted = it }
    val smsReadPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        smsReadGranted = granted
        if (granted) { pickerSource = "SMS"; pickerRows = loadNumberPickerRows(context, "SMS"); pickerSelected = emptySet() }
    }
    val contactPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) runCatching {
                context.contentResolver.query(uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) { newNumber = c.getString(0).orEmpty(); newLabel = c.getString(1).orEmpty() }
                }
            }
        }
    }
    val callLogPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) runCatching {
                context.contentResolver.query(uri, arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) { newNumber = c.getString(0).orEmpty(); newLabel = c.getString(1).orEmpty().ifBlank { "Từ lịch sử cuộc gọi" } }
                }
            }
        }
    }
    val smsRoleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { smsRoleHeld = hasSmsRole(context) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) { callRoleHeld = hasCallScreeningRole(context); smsRoleHeld = hasSmsRole(context); contactsGranted = context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED; callLogGranted = context.checkSelfPermission(Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED; smsReadGranted = context.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED; refresh++ } }
        lifecycleOwner.lifecycle.addObserver(observer); onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    fun resetScheduleForm() {
        editingScheduleId = null
        scheduleName = "Lịch mới"
        startText = "22:00"
        endText = "07:00"
        scheduleDays = (1..7).toSet()
        scheduleDate = ""
        scheduleError = ""
    }
    fun saveSchedule() {
        val a = parseClock(startText)
        val b = parseClock(endText)
        if (a == null || b == null) { scheduleError = "Giờ phải đúng định dạng HH:mm (00:00–23:59)."; return }
        val date = scheduleDate.trim().ifBlank { null }
        val rule = runCatching {
            QuietScheduleStore.Rule(
                id = editingScheduleId ?: UUID.randomUUID().toString(),
                name = scheduleName.trim(), enabled = scheduleRules.firstOrNull { it.id == editingScheduleId }?.enabled ?: true,
                startMinute = a, endMinute = b,
                weekdays = if (date == null) scheduleDays else emptySet(),
                specificDate = date
            ).also { it.validate() }
        }.getOrElse { scheduleError = it.message ?: "Thông tin lịch chưa hợp lệ."; return }
        QuietScheduleStore.save(context, rule)
        scheduleRules = QuietScheduleStore.list(context)
        resetScheduleForm()
    }
    fun editSchedule(rule: QuietScheduleStore.Rule) {
        editingScheduleId = rule.id
        scheduleName = rule.name
        startText = "%02d:%02d".format(rule.startMinute / 60, rule.startMinute % 60)
        endText = "%02d:%02d".format(rule.endMinute / 60, rule.endMinute % 60)
        scheduleDays = rule.weekdays.ifEmpty { (1..7).toSet() }
        scheduleDate = rule.specificDate.orEmpty()
        scheduleError = ""
    }
    val list = remember(refresh, listTab) { store.numbers(listTab) }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SafetyPanel), border = androidx.compose.foundation.BorderStroke(1.dp,SafetyLine)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("SMART SAFETY · CALL & SMS GUARD", color=SafetyAccent, fontWeight=FontWeight.ExtraBold, fontSize=13.sp)
            Text("Quản lý danh sách trắng/đen, chặn theo danh bạ và lịch tuần. Quy tắc được lưu trên thiết bị.", color=Color(0xFFCBD5DC), fontSize=11.sp)
            Section("QUYỀN HỆ THỐNG") {
                Text(if(callRoleHeld) "Đã có quyền sàng lọc cuộc gọi" else "Cần đặt VutaRide làm ứng dụng sàng lọc cuộc gọi", color=if(callRoleHeld) SafetyAccent else Color.White, fontSize=11.sp)
                Button(onClick={ if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q) runCatching { val rm=context.getSystemService(RoleManager::class.java); if(rm?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)==true && !rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)) } }, enabled=Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q && !callRoleHeld, colors=ButtonDefaults.buttonColors(containerColor=SafetyAccent,contentColor=SafetyInk), modifier=Modifier.fillMaxWidth()) { Text(if(callRoleHeld) "ĐÃ KÍCH HOẠT" else "CẤP QUYỀN CHẶN CUỘC GỌI") }
                Text(if(contactsGranted) "Đã cấp quyền đọc danh bạ" else "Cần quyền danh bạ để phân biệt số trong/ngoài danh bạ." , color=Color.LightGray,fontSize=10.sp)
                if(!contactsGranted) OutlinedButton(onClick={contactsLauncher.launch(Manifest.permission.READ_CONTACTS)}) { Text("CẤP QUYỀN DANH BẠ") }
            }
            Section("QUYỀN ỨNG DỤNG SMS MẶC ĐỊNH") {
                Text(if (smsRoleHeld) "VutaRide đang giữ vai trò ứng dụng SMS mặc định." else "Cần đặt VutaRide làm ứng dụng SMS mặc định để nhận và xử lý SMS đến.", color=if(smsRoleHeld) SafetyAccent else Color.White, fontSize=10.sp)
                Button(onClick={ if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q) runCatching { val rm=context.getSystemService(RoleManager::class.java); if(rm?.isRoleAvailable(RoleManager.ROLE_SMS)==true && !rm.isRoleHeld(RoleManager.ROLE_SMS)) smsRoleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_SMS)) } else smsRoleLauncher.launch(android.content.Intent("android.provider.Telephony.ACTION_CHANGE_DEFAULT").putExtra("package",context.packageName)) }, enabled=!smsRoleHeld, modifier=Modifier.fillMaxWidth(), colors=ButtonDefaults.buttonColors(containerColor=SafetyAccent,contentColor=SafetyInk)) { Text(if(smsRoleHeld) "ĐÃ LÀ ỨNG DỤNG SMS MẶC ĐỊNH" else "ĐẶT VUTARIDE LÀM ỨNG DỤNG SMS MẶC ĐỊNH") }
                Text("SMS thông thường được lưu vào hộp thư Android; SMS bị lọc được lưu riêng trong kho VutaRide. MMS chưa được giải mã trong bản nền Fix7.", color=Color.LightGray, fontSize=9.sp)
            }
            Section("QUY TẮC CHẶN CUỘC GỌI") {
                SettingSwitch("Bật bảo vệ cuộc gọi", enabled) { enabled=it; prefs.edit().putBoolean(SpamPolicy.ENABLED,it).apply() }
                SettingSwitch("Chặn số trong danh bạ", blockContacts) { blockContacts=it; prefs.edit().putBoolean("block_contacts",it).apply() }
                SettingSwitch("Chặn số ngoài danh bạ", blockOutside) { blockOutside=it; prefs.edit().putBoolean(SpamPolicy.BLOCK_NOT_CONTACTS,it).apply() }
                SettingSwitch("Chặn số ẩn / không xác định", blockHidden) { blockHidden=it; prefs.edit().putBoolean(SpamPolicy.BLOCK_UNKNOWN,it).apply() }
                SettingSwitch("Áp dụng danh sách đen cho cuộc gọi", blockListCalls) { blockListCalls=it; prefs.edit().putBoolean("call_block_list",it).apply() }
                Text("Danh sách trắng luôn ưu tiên cho phép. Số khẩn cấp luôn được miễn chặn.", color=Color.LightGray,fontSize=9.sp)
            }
            Section("DANH SÁCH TRẮNG / DANH SÁCH ĐEN") {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected=listTab=="ALLOW",onClick={listTab="ALLOW"},label={Text("TRẮNG (${store.numbers("ALLOW").size})")})
                    FilterChip(selected=listTab=="BLOCK",onClick={listTab="BLOCK"},label={Text("ĐEN (${store.numbers("BLOCK").size})")})
                }
                OutlinedTextField(value=newNumber,onValueChange={newNumber=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Số điện thoại")},placeholder={Text("+84... hoặc 0...")})
                OutlinedTextField(value=newLabel,onValueChange={newLabel=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Tên / ghi chú (không bắt buộc)")})
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (contactsGranted) { pickerSource = "CONTACTS"; pickerRows = loadNumberPickerRows(context, "CONTACTS"); pickerSelected = emptySet() }
                            else contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("CHỌN NHIỀU DANH BẠ", fontSize=9.sp) }
                    OutlinedButton(
                        onClick = {
                            if (callLogGranted) { pickerSource = "CALLS"; pickerRows = loadNumberPickerRows(context, "CALLS"); pickerSelected = emptySet() }
                            else callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("CHỌN NHIỀU CUỘC GỌI", fontSize=9.sp) }
                }
                OutlinedButton(
                    onClick = {
                        if (smsReadGranted) { pickerSource = "SMS"; pickerRows = loadNumberPickerRows(context, "SMS"); pickerSelected = emptySet() }
                        else smsReadPermissionLauncher.launch(Manifest.permission.READ_SMS)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("CHỌN SỐ TỪ TIN NHẮN SMS", fontSize=9.sp) }
                Text("Chọn nhiều mục trong một lần. Quyền chỉ được yêu cầu khi mở nguồn tương ứng.", color=Color.LightGray, fontSize=8.sp)
                Button(onClick={ if(newNumber.isNotBlank()) { store.addNumber(newNumber,newLabel, listTab); newNumber=""; newLabel=""; refresh++ } }, enabled=newNumber.isNotBlank(), colors=ButtonDefaults.buttonColors(containerColor=SafetyAccent,contentColor=SafetyInk), modifier=Modifier.fillMaxWidth()) { Text(if(listTab=="ALLOW") "THÊM VÀO DANH SÁCH TRẮNG" else "THÊM VÀO DANH SÁCH ĐEN") }
                if(list.isEmpty()) Text("Chưa có số nào trong danh sách này.",color=Color.LightGray,fontSize=10.sp)
                list.forEach { (number,label) -> Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) { Column(Modifier.weight(1f)) { Text(label,color=Color.White,fontSize=11.sp); Text(number,color=Color.LightGray,fontSize=10.sp) }; TextButton(onClick={store.removeNumber(number);refresh++}) { Text("XÓA",color=Color(0xFFFF8A80)) } } }
            }
            Section("NHIỀU LỊCH CHẶN THEO GIỜ / NGÀY") {
                Text("Có thể tạo nhiều lịch tuần hoặc lịch chỉ áp dụng một ngày. Lịch qua đêm được tính theo ngày bắt đầu.", color=Color.LightGray, fontSize=9.sp)
                if (scheduleRules.isEmpty()) Text("Chưa có lịch. Hãy tạo lịch bên dưới.", color=Color.LightGray, fontSize=10.sp)
                scheduleRules.forEach { rule ->
                    Column(Modifier.fillMaxWidth().padding(vertical=4.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rule.name, color=Color.White, fontSize=11.sp, fontWeight=FontWeight.Bold)
                                val daysLabel = if (rule.specificDate != null) "Ngày ${rule.specificDate}" else rule.weekdays.sorted().joinToString(", ") { listOf("","T2","T3","T4","T5","T6","T7","CN")[it] }
                                Text("%02d:%02d – %02d:%02d · %s".format(rule.startMinute/60,rule.startMinute%60,rule.endMinute/60,rule.endMinute%60,daysLabel), color=Color.LightGray, fontSize=9.sp)
                            }
                            Switch(checked=rule.enabled,onCheckedChange={ checked ->
                                runCatching { QuietScheduleStore.save(context, rule.copy(enabled=checked)) }
                                scheduleRules=QuietScheduleStore.list(context)
                            })
                        }
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick={editSchedule(rule)}) { Text("SỬA") }
                            TextButton(onClick={QuietScheduleStore.delete(context,rule.id);scheduleRules=QuietScheduleStore.list(context);if(editingScheduleId==rule.id) resetScheduleForm()}) { Text("XÓA", color=Color(0xFFFF8A80)) }
                        }
                    }
                    Divider(color=SafetyLine)
                }
                Text(if(editingScheduleId==null) "TẠO LỊCH MỚI" else "CHỈNH SỬA LỊCH", color=SafetyAccent, fontWeight=FontWeight.Bold, fontSize=10.sp)
                OutlinedTextField(value=scheduleName,onValueChange={scheduleName=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Tên lịch")})
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value=startText,onValueChange={startText=it},modifier=Modifier.weight(1f),singleLine=true,label={Text("Bắt đầu HH:mm")})
                    OutlinedTextField(value=endText,onValueChange={endText=it},modifier=Modifier.weight(1f),singleLine=true,label={Text("Kết thúc HH:mm")})
                }
                OutlinedTextField(value=scheduleDate,onValueChange={scheduleDate=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Ngày cụ thể YYYY-MM-DD (để trống = lịch tuần)")},placeholder={Text("2026-12-25")})
                if (scheduleDate.isBlank()) {
                    Text("Chọn thứ áp dụng", color=Color.LightGray, fontSize=9.sp)
                    val dayNames=listOf("T2","T3","T4","T5","T6","T7","CN")
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) { dayNames.forEachIndexed { i,d -> val day=i+1; FilterChip(selected=day in scheduleDays,onClick={scheduleDays=if(day in scheduleDays) scheduleDays-day else scheduleDays+day},label={Text(d,fontSize=9.sp)}) } }
                } else Text("Lịch ngày cụ thể chỉ chạy đúng ngày đã nhập; nếu qua đêm sẽ tiếp tục sang ngày hôm sau.", color=Color.LightGray, fontSize=9.sp)
                if (scheduleError.isNotBlank()) Text(scheduleError, color=Color(0xFFFF8A80), fontSize=10.sp)
                Button(onClick={saveSchedule()},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=SafetyAccent,contentColor=SafetyInk)) { Text(if(editingScheduleId==null) "THÊM LỊCH" else "LƯU THAY ĐỔI") }
                if(editingScheduleId!=null) OutlinedButton(onClick={resetScheduleForm()},modifier=Modifier.fillMaxWidth()) { Text("HỦY CHỈNH SỬA") }
                Text("Đặt giờ bắt đầu và kết thúc giống nhau để áp dụng cả ngày. Khi có ít nhất một lịch bật, các quy tắc theo thời gian chỉ hoạt động trong khung giờ của lịch.",color=Color.LightGray,fontSize=9.sp)
            }
            Section("HỘP THƯ SMS · TIN NHẮN THƯỜNG / RÁC") {
                Text(
                    "Kho VutaRide hiển thị SMS đã được ứng dụng nhận và lưu. Tin nhắn trong hộp thư Android có thể cần quyền/đồng bộ hệ thống; MMS chưa được hỗ trợ.",
                    color=Color.LightGray, fontSize=9.sp
                )
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    listOf("IN" to "ĐẾN", "SPAM" to "TIN RÁC", "OUT" to "ĐÃ GỬI").forEach { (key, label) ->
                        FilterChip(
                            selected = smsInboxTab == key,
                            onClick = { smsInboxTab = key; expandedSmsId = null },
                            label = { Text("$label (${store.savedSmsCount(key)})", fontSize = 9.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = smsInboxQuery,
                    onValueChange = { smsInboxQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Tìm theo số điện thoại hoặc nội dung") }
                )
                SettingSwitch("Chỉ xem tin nhắn đã đánh dấu quan trọng", smsImportantOnly) {
                    smsImportantOnly = it
                }
                val smsRows = remember(refresh, smsInboxTab, smsInboxQuery, smsImportantOnly) {
                    store.savedSms(smsInboxTab, limit = 100, query = smsInboxQuery, importantOnly = smsImportantOnly)
                }
                Text("Hiển thị ${smsRows.size} tin gần nhất · tổng phù hợp: ${store.savedSmsCount(smsInboxTab, smsInboxQuery, smsImportantOnly)}",
                    color=Color.LightGray, fontSize=9.sp)
                if (smsRows.isEmpty()) {
                    Text("Chưa có tin nhắn trong mục này.", color=Color.LightGray, fontSize=10.sp)
                }
                smsRows.forEach { row ->
                    val id = row[0]
                    Column(Modifier.fillMaxWidth().padding(vertical=4.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(row[1].ifBlank { "Người gửi không xác định" },
                                    color=Color.White, fontSize=11.sp, fontWeight=FontWeight.Bold)
                                Text(
                                    row[2].replace("\\n", " ").take(110),
                                    color=Color(0xFFCBD5DC), fontSize=10.sp
                                )
                                Text(
                                    "Rủi ro ${row[5]}/100 · ${row[6]} · ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(row[3].toLongOrNull() ?: 0L))}",
                                    color=Color.LightGray, fontSize=8.sp
                                )
                            }
                            if (row[4] == "1") Text("★", color=SafetyAccent, fontSize=16.sp)
                            TextButton(onClick={ expandedSmsId = if(expandedSmsId == id) null else id }) {
                                Text(if(expandedSmsId == id) "THU GỌN" else "MỞ", fontSize=9.sp)
                            }
                        }
                        if (expandedSmsId == id) {
                            Text(row[2], color=Color.White, fontSize=11.sp)
                            if (row[7].isNotBlank()) Text("Lý do lọc: ${row[7]}", color=Color(0xFFFFCC80), fontSize=9.sp)
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick={
                                    store.setSmsImportant(id, row[4] != "1")
                                    refresh++
                                }) { Text(if(row[4] == "1") "BỎ QUAN TRỌNG" else "ĐÁNH DẤU QUAN TRỌNG") }
                                TextButton(onClick={
                                    store.deleteSavedSms(id)
                                    expandedSmsId = null
                                    refresh++
                                }) { Text("XÓA KHỎI KHO", color=Color(0xFFFF8A80)) }
                            }
                        }
                    }
                    Divider(color=SafetyLine)
                }
            }
            Section("LỌC SMS TỰ ĐỘNG") {
                SettingSwitch("Bật bộ lọc SMS",smsFilterEnabled) { smsFilterEnabled=it; prefs.edit().putBoolean("sms_filter_enabled",it).apply() }
                SettingSwitch("Tự động lọc SMS có điểm nghi lừa đảo cao",smsAutoFilter) { smsAutoFilter=it; prefs.edit().putBoolean("sms_auto_filter_scam",it).apply() }
                SettingSwitch("Áp dụng danh sách đen cho SMS",blockListSms) { blockListSms=it; prefs.edit().putBoolean("sms_block_list",it).apply() }
                Text("Từ khóa chặn: mỗi dòng một từ hoặc cụm từ. Bộ lọc chỉ áp dụng khi VutaRide là ứng dụng SMS mặc định.",color=Color.LightGray,fontSize=9.sp)
                OutlinedTextField(value=smsKeywords,onValueChange={smsKeywords=it},modifier=Modifier.fillMaxWidth(),minLines=2,maxLines=5,label={Text("Từ khóa SMS bị chặn")})
                OutlinedButton(onClick={prefs.edit().putString("sms_block_keywords",smsKeywords).apply()}) { Text("LƯU TỪ KHÓA") }
                OutlinedTextField(value=smsText,onValueChange={smsText=it;smsResult=null},modifier=Modifier.fillMaxWidth(),minLines=3,maxLines=5,label={Text("Nội dung SMS cần kiểm tra")})
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { Button(onClick={smsResult=SmsScamAnalyzer.analyze(smsText,context)},enabled=smsText.isNotBlank(),colors=ButtonDefaults.buttonColors(containerColor=SafetyAccent,contentColor=SafetyInk)){Text("PHÂN TÍCH")}; OutlinedButton(onClick={smsText="";smsResult=null}){Text("XÓA")} }
                smsResult?.let { Text("Rủi ro ${it.score}/100 · ${it.level}\n${it.reasons.joinToString("\n")}",color=Color.White,fontSize=10.sp) }
            }
        }
    }
    pickerSource?.let { source ->
        val title = when (source) { "CONTACTS" -> "CHỌN NHIỀU SỐ TỪ DANH BẠ"; "CALLS" -> "CHỌN NHIỀU SỐ TỪ CUỘC GỌI"; else -> "CHỌN SỐ TỪ SMS" }
        AlertDialog(
            onDismissRequest = { pickerSource = null },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Đã chọn ${pickerSelected.size} số. Danh sách giới hạn 100 số gần nhất/phù hợp.", fontSize=10.sp)
                    if (pickerRows.isEmpty()) Text("Không tìm thấy số điện thoại hoặc chưa có dữ liệu.", fontSize=11.sp)
                    LazyColumn(Modifier.heightIn(max=360.dp)) {
                        items(pickerRows, key = { it.id }) { row ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                                Checkbox(checked=row.id in pickerSelected, onCheckedChange={ checked ->
                                    pickerSelected = if (checked) pickerSelected + row.id else pickerSelected - row.id
                                })
                                Column(Modifier.weight(1f)) {
                                    Text(row.label, fontSize=11.sp)
                                    Text(row.number, fontSize=10.sp, color=Color.Gray)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pickerRows.filter { it.id in pickerSelected }.forEach { row ->
                        store.addNumber(row.number, row.label, listTab)
                    }
                    refresh++
                    pickerSource = null
                    pickerSelected = emptySet()
                }) { Text("THÊM ${pickerSelected.size} SỐ") }
            },
            dismissButton = { TextButton(onClick={pickerSource=null}) { Text("HỦY") } }
        )
    }
}

@Composable private fun Section(title:String, content:@Composable ColumnScope.()->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(title,color=SafetyAccent,fontWeight=FontWeight.Bold,fontSize=11.sp)
        Surface(color=SafetyInk,shape=RoundedCornerShape(12.dp),border=androidx.compose.foundation.BorderStroke(1.dp,SafetyLine)) {
            Column(Modifier.fillMaxWidth().padding(11.dp),verticalArrangement=Arrangement.spacedBy(7.dp),content=content)
        }
    }
}
@Composable private fun SettingSwitch(title:String,checked:Boolean,onChange:(Boolean)->Unit) { Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) { Text(title,color=Color.White,fontSize=10.sp,modifier=Modifier.weight(1f)); Switch(checked=checked,onCheckedChange=onChange) } }
private fun parseClock(value:String):Int? { val m=Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(value.trim())?:return null; val h=m.groupValues[1].toIntOrNull()?:return null;val min=m.groupValues[2].toIntOrNull()?:return null;return if(h in 0..23 && min in 0..59) h*60+min else null }
private fun hasCallScreeningRole(context:Context):Boolean { if(Build.VERSION.SDK_INT<Build.VERSION_CODES.Q)return false;return runCatching { val manager=context.getSystemService(RoleManager::class.java);manager!=null&&manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)&&manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) }.getOrDefault(false) }

private fun hasSmsRole(context:Context):Boolean { return runCatching { if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.Q) { val manager=context.getSystemService(RoleManager::class.java); manager!=null && manager.isRoleAvailable(RoleManager.ROLE_SMS) && manager.isRoleHeld(RoleManager.ROLE_SMS) } else TelephonyCompat.isDefaultSmsApp(context) }.getOrDefault(false) }
private object TelephonyCompat { fun isDefaultSmsApp(context:Context):Boolean = android.provider.Telephony.Sms.getDefaultSmsPackage(context)==context.packageName }
