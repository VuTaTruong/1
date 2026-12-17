package com.vutaride.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val FuelVehicles = listOf("Xe máy", "Ô tô con", "Xe tải", "Xe đạp")
private val FuelKinds = listOf("Xăng", "Dầu diesel", "Điện", "Không dùng nhiên liệu")

private data class FuelEntry(
    val id: String,
    val time: Long,
    val odometerKm: Double,
    val liters: Double,
    val pricePerLiter: Double,
    val totalCost: Double,
    val fullTank: Boolean,
    val note: String
)

private data class FuelProfile(
    val vehicle: String,
    val fuel: String,
    val tankCapacity: Double,
    val entries: List<FuelEntry>
)

private class FuelStore(context: Context) {
    private val prefs = context.getSharedPreferences("vutaride_fuel_v1", Context.MODE_PRIVATE)

    fun load(vehicle: String): FuelProfile {
        val raw = prefs.getString("profile_$vehicle", null) ?: return FuelProfile(vehicle, if (vehicle == "Xe tải") "Dầu diesel" else if (vehicle == "Xe đạp") "Không dùng nhiên liệu" else "Xăng", 0.0, emptyList())
        return try {
            val obj = JSONObject(raw)
            val rows = obj.optJSONArray("entries") ?: JSONArray()
            val entries = buildList {
                for (i in 0 until rows.length()) {
                    val e = rows.optJSONObject(i) ?: continue
                    add(FuelEntry(e.optString("id"), e.optLong("time"), e.optDouble("odometerKm"), e.optDouble("liters"), e.optDouble("pricePerLiter"), e.optDouble("totalCost"), e.optBoolean("fullTank"), e.optString("note")))
                }
            }.sortedByDescending { it.time }
            FuelProfile(vehicle, obj.optString("fuel", "Xăng"), obj.optDouble("tankCapacity", 0.0), entries)
        } catch (_: Exception) { FuelProfile(vehicle, "Xăng", 0.0, emptyList()) }
    }

    fun save(profile: FuelProfile) {
        val obj = JSONObject().put("fuel", profile.fuel).put("tankCapacity", profile.tankCapacity)
        val rows = JSONArray()
        profile.entries.sortedBy { it.time }.forEach { e ->
            rows.put(JSONObject().put("id", e.id).put("time", e.time).put("odometerKm", e.odometerKm)
                .put("liters", e.liters).put("pricePerLiter", e.pricePerLiter).put("totalCost", e.totalCost)
                .put("fullTank", e.fullTank).put("note", e.note))
        }
        obj.put("entries", rows)
        prefs.edit().putString("profile_${profile.vehicle}", obj.toString()).apply()
    }
}

@Composable
internal fun FuelManagementScreen() {
    val context = LocalContext.current
    val store = remember { FuelStore(context) }
    var vehicle by remember { mutableStateOf(FuelVehicles.first()) }
    var profile by remember { mutableStateOf(store.load(vehicle)) }
    var showAdd by remember { mutableStateOf(false) }
    var capacityText by remember(profile.vehicle, profile.tankCapacity) { mutableStateOf(if (profile.tankCapacity > 0) profile.tankCapacity.toString() else "") }
    var showCapacityEditor by remember { mutableStateOf(false) }

    fun persist(next: FuelProfile) { profile = next; store.save(next) }
    val sorted = profile.entries.sortedBy { it.time }
    val latestFull = sorted.indexOfLast { it.fullTank }
    val previousFull = if (latestFull > 0) sorted.subList(0, latestFull).indexOfLast { it.fullTank } else -1
    val consumption = if (latestFull >= 0 && previousFull >= 0) {
        val distance = sorted[latestFull].odometerKm - sorted[previousFull].odometerKm
        val used = sorted.subList(previousFull + 1, latestFull + 1).sumOf { it.liters }
        if (distance > 0 && used > 0) used * 100.0 / distance else null
    } else null
    val latestOdo = sorted.lastOrNull()?.odometerKm
    val additionalLitersSinceFull = if (latestFull >= 0) sorted.drop(latestFull + 1).sumOf { it.liters } else 0.0
    val estimatedRemaining = if (latestFull >= 0 && consumption != null && profile.tankCapacity > 0 && latestOdo != null) {
        (profile.tankCapacity + additionalLitersSinceFull - ((latestOdo - sorted[latestFull].odometerKm).coerceAtLeast(0.0) * consumption / 100.0)).coerceIn(0.0, profile.tankCapacity)
    } else null
    val estimatedRange = if (estimatedRemaining != null && consumption != null && consumption > 0) estimatedRemaining * 100.0 / consumption else null
    val totalSpend = profile.entries.sumOf { it.totalCost }
    val totalLiters = profile.entries.sumOf { it.liters }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("QUẢN LÝ NHIÊN LIỆU", color = Color(0xFFC6FF4D), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState())) {
            FuelVehicles.forEach { item ->
                FilterChip(selected = vehicle == item, onClick = { vehicle = item; profile = store.load(item); capacityText = store.load(item).tankCapacity.takeIf { it > 0 }?.toString() ?: "" }, label = { Text(item, fontSize = 11.sp) })
            }
        }
        Surface(color = Color(0xFF1B2933), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Thiết lập phương tiện", color = Color.White, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())) {
                    FuelKinds.forEach { kind ->
                        FilterChip(selected = profile.fuel == kind, onClick = { persist(profile.copy(fuel = kind)) }, label = { Text(kind, fontSize = 10.sp) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("Dung tích bình", color = Color(0xFF9EADB5), fontSize = 11.sp)
                        Text(if (profile.tankCapacity > 0) "%.1f L".format(profile.tankCapacity) else "Chưa thiết lập", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { showCapacityEditor = true }) { Text("CẬP NHẬT") }
                }
            }
        }
        if (profile.fuel == "Điện" || profile.fuel == "Không dùng nhiên liệu" || vehicle == "Xe đạp") {
            Surface(color = Color(0xFF263640), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Phương tiện này không dùng thống kê xăng/dầu. Hồ sơ xe vẫn được lưu riêng.", color = Color.White, modifier = Modifier.padding(14.dp), fontSize = 12.sp)
            }
        } else {
            if (estimatedRange != null && estimatedRange <= 5.0) {
                Surface(color = Color(0xFF5A2925), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("⚠ NHIÊN LIỆU SẮP HẾT · Tầm hoạt động ước tính còn %.1f km. Hãy tìm trạm phù hợp an toàn.".format(estimatedRange), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FuelMetric("HIỆU SUẤT", consumption?.let { if (it > 0) "%.2f km/L".format(100.0 / it) else "Chưa đủ dữ liệu" } ?: "Chưa đủ dữ liệu", Modifier.weight(1f))
                FuelMetric("TIÊU HAO", consumption?.let { "%.2f L/100km".format(it) } ?: "Chưa đủ dữ liệu", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FuelMetric("CÒN LẠI", estimatedRemaining?.let { "%.1f L".format(it) } ?: "Chưa ước tính", Modifier.weight(1f))
                FuelMetric("TẦM HOẠT ĐỘNG", estimatedRange?.let { "%.0f km".format(it) } ?: "Chưa ước tính", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FuelMetric("CHI PHÍ ĐÃ GHI", String.format(Locale("vi", "VN"), "%,.0f đ", totalSpend), Modifier.weight(1f))
                FuelMetric("TỔNG NHIÊN LIỆU", "%.1f L".format(totalLiters), Modifier.weight(1f))
            }
            Text("Mốc đồng hồ gần nhất: %.0f km".format(latestOdo ?: 0.0), color = Color(0xFF9EADB5), fontSize = 11.sp)
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC6FF4D), contentColor = Color(0xFF101820))) {
                Text("＋ GHI NHẬN ĐỔ NHIÊN LIỆU", fontWeight = FontWeight.ExtraBold)
            }
            Text("LỊCH SỬ ĐỔ NHIÊN LIỆU", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            if (profile.entries.isEmpty()) Text("Chưa có dữ liệu. Hãy nhập lần đổ đầu tiên để bắt đầu theo dõi.", color = Color(0xFF9EADB5), fontSize = 12.sp)
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
                items(profile.entries, key = { it.id }) { entry ->
                    Surface(color = Color(0xFF1B2933), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(entry.time)), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text("Odo %.1f km · %.2f L%s".format(entry.odometerKm, entry.liters, if (entry.fullTank) " · Đầy bình" else ""), color = Color(0xFF9EADB5), fontSize = 11.sp)
                                if (entry.note.isNotBlank()) Text(entry.note, color = Color(0xFF9EADB5), fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(String.format(Locale("vi", "VN"), "%,.0f đ", entry.totalCost), color = Color(0xFFC6FF4D), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(String.format(Locale("vi", "VN"), "%.0f đ/L", entry.pricePerLiter), color = Color(0xFF9EADB5), fontSize = 10.sp)
                            }
                            IconButton(onClick = { persist(profile.copy(entries = profile.entries.filterNot { it.id == entry.id })) }) { Text("×", color = Color(0xFFFF8A70), fontSize = 20.sp) }
                        }
                    }
                }
            }
        }
    }

    if (showCapacityEditor) {
        AlertDialog(onDismissRequest = { showCapacityEditor = false }, title = { Text("Dung tích bình nhiên liệu") },
            text = { OutlinedTextField(value = capacityText, onValueChange = { capacityText = it }, label = { Text("Dung tích (lít)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true) },
            confirmButton = { TextButton(onClick = { val cap = capacityText.replace(',', '.').toDoubleOrNull(); if (cap != null && cap > 0) persist(profile.copy(tankCapacity = cap)); showCapacityEditor = false }) { Text("LƯU") } },
            dismissButton = { TextButton(onClick = { showCapacityEditor = false }) { Text("HỦY") } })
    }
    if (showAdd) {
        FuelEntryDialog(onDismiss = { showAdd = false }, onSave = { odo, liters, unitPrice, full, note ->
            val safeTotal = liters * unitPrice
            persist(profile.copy(entries = profile.entries + FuelEntry(UUID.randomUUID().toString(), System.currentTimeMillis(), odo, liters, unitPrice, safeTotal, full, note)))
            showAdd = false
        })
    }
}

@Composable
private fun FuelMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Color(0xFF1B2933), shape = RoundedCornerShape(14.dp), modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = Color(0xFF9EADB5), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
            Text(value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun FuelEntryDialog(onDismiss: () -> Unit, onSave: (Double, Double, Double, Boolean, String) -> Unit) {
    var odo by remember { mutableStateOf("") }
    var liters by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var full by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }
    val odoValue = odo.replace(',', '.').toDoubleOrNull()
    val litersValue = liters.replace(',', '.').toDoubleOrNull()
    val priceValue = price.replace(',', '.').toDoubleOrNull()
    val valid = odoValue != null && odoValue >= 0 && litersValue != null && litersValue > 0 && priceValue != null && priceValue >= 0
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Ghi nhận lần đổ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(odo, { odo = it }, label = { Text("Số km trên đồng hồ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(liters, { liters = it }, label = { Text("Số lít đã đổ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(price, { price = it }, label = { Text("Đơn giá (đồng/lít)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = full, onCheckedChange = { full = it })
                    Text("Đổ đầy bình", fontSize = 13.sp)
                }
                OutlinedTextField(note, { note = it }, label = { Text("Ghi chú (tùy chọn)") }, singleLine = true)
                if (litersValue != null && priceValue != null && litersValue > 0 && priceValue >= 0) Text(String.format(Locale("vi", "VN"), "Thành tiền: %,.0f đ", litersValue * priceValue), color = Color(0xFF537B20), fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(odoValue!!, litersValue!!, priceValue!!, full, note.trim()) }) { Text("LƯU") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("HỦY") } })
}
