package com.vutaride.app.protection

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.telephony.PhoneNumberUtils
import java.util.Locale

class SpamStore(private val context: Context) : SQLiteOpenHelper(context, "vuta_callguard.db", null, 6) {
    private fun escapeLike(value: String): String = value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE numbers (number TEXT PRIMARY KEY, label TEXT NOT NULL, kind TEXT NOT NULL)")
        db.execSQL("""CREATE TABLE history (id INTEGER PRIMARY KEY AUTOINCREMENT, number TEXT, kind TEXT NOT NULL, reason TEXT NOT NULL, happened_at INTEGER NOT NULL)""")
        db.execSQL("CREATE TABLE prefixes (prefix TEXT PRIMARY KEY, label TEXT NOT NULL)")
        db.execSQL("CREATE TABLE security_events (id INTEGER PRIMARY KEY AUTOINCREMENT, event_type TEXT NOT NULL, risk_level TEXT NOT NULL, source TEXT NOT NULL, action TEXT NOT NULL, happened_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE saved_calls (id TEXT PRIMARY KEY, number TEXT, name TEXT, type TEXT NOT NULL, happened_at INTEGER NOT NULL, duration INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE saved_sms (id TEXT PRIMARY KEY, address TEXT, body TEXT NOT NULL, box TEXT NOT NULL, happened_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE sms_flags (sms_id TEXT PRIMARY KEY, important INTEGER NOT NULL DEFAULT 0, risk_score INTEGER NOT NULL DEFAULT 0, risk_level TEXT NOT NULL DEFAULT 'LOW', filtered_reason TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE usage_daily (day_start INTEGER PRIMARY KEY, usage_ms INTEGER NOT NULL, night_ms INTEGER NOT NULL, unlocks INTEGER NOT NULL, incoming INTEGER NOT NULL, outgoing INTEGER NOT NULL, missed INTEGER NOT NULL, blocked INTEGER NOT NULL, call_seconds INTEGER NOT NULL, updated_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("CREATE TABLE IF NOT EXISTS prefixes (prefix TEXT PRIMARY KEY, label TEXT NOT NULL)")
        if (oldVersion < 3) db.execSQL("CREATE TABLE IF NOT EXISTS security_events (id INTEGER PRIMARY KEY AUTOINCREMENT, event_type TEXT NOT NULL, risk_level TEXT NOT NULL, source TEXT NOT NULL, action TEXT NOT NULL, happened_at INTEGER NOT NULL)")
        if (oldVersion < 4) {
            db.execSQL("CREATE TABLE IF NOT EXISTS saved_calls (id TEXT PRIMARY KEY, number TEXT, name TEXT, type TEXT NOT NULL, happened_at INTEGER NOT NULL, duration INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS saved_sms (id TEXT PRIMARY KEY, address TEXT, body TEXT NOT NULL, box TEXT NOT NULL, happened_at INTEGER NOT NULL)")
        }
        if (oldVersion < 5) db.execSQL("CREATE TABLE IF NOT EXISTS usage_daily (day_start INTEGER PRIMARY KEY, usage_ms INTEGER NOT NULL, night_ms INTEGER NOT NULL, unlocks INTEGER NOT NULL, incoming INTEGER NOT NULL, outgoing INTEGER NOT NULL, missed INTEGER NOT NULL, blocked INTEGER NOT NULL, call_seconds INTEGER NOT NULL, updated_at INTEGER NOT NULL)")
        if (oldVersion < 6) db.execSQL("CREATE TABLE IF NOT EXISTS sms_flags (sms_id TEXT PRIMARY KEY, important INTEGER NOT NULL DEFAULT 0, risk_score INTEGER NOT NULL DEFAULT 0, risk_level TEXT NOT NULL DEFAULT 'LOW', filtered_reason TEXT NOT NULL DEFAULT '')")
    }

    @Synchronized fun saveUsageSnapshot(dayStart:Long, usageMs:Long, nightMs:Long, unlocks:Int, incoming:Int, outgoing:Int, missed:Int, blocked:Int, callSeconds:Long) {
        writableDatabase.execSQL("INSERT OR REPLACE INTO usage_daily(day_start,usage_ms,night_ms,unlocks,incoming,outgoing,missed,blocked,call_seconds,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?)", arrayOf(dayStart,usageMs,nightMs,unlocks,incoming,outgoing,missed,blocked,callSeconds,System.currentTimeMillis()))
    }
    @Synchronized fun usageSnapshots(from:Long=0L):List<Array<Long>> {
        val out=mutableListOf<Array<Long>>()
        readableDatabase.rawQuery("SELECT day_start,usage_ms,night_ms,unlocks,incoming,outgoing,missed,blocked,call_seconds FROM usage_daily WHERE day_start>=? ORDER BY day_start DESC",arrayOf(from.toString())).use{c->while(c.moveToNext())out+=Array(9){i->c.getLong(i)}}
        return out
    }

    @Synchronized fun saveCall(id:String, number:String, name:String, type:String, at:Long, duration:Long) {
        val cutoff=context.getSharedPreferences("vuta_archive_clear",Context.MODE_PRIVATE).getLong("calls_cutoff",0L)
        if(at<=cutoff) return
        writableDatabase.execSQL("INSERT OR IGNORE INTO saved_calls(id,number,name,type,happened_at,duration) VALUES(?,?,?,?,?,?)", arrayOf(id,number,name,type,at,duration))
    }
    @Synchronized fun savedCalls(type:String?=null, limit:Int=0, offset:Int=0):List<Array<String>> {
        val out=mutableListOf<Array<String>>()
        val base=if(type==null) "SELECT number,name,type,happened_at,duration FROM saved_calls ORDER BY happened_at DESC" else "SELECT number,name,type,happened_at,duration FROM saved_calls WHERE type=? ORDER BY happened_at DESC"
        val sql=if(limit>0) "$base LIMIT $limit OFFSET ${offset.coerceAtLeast(0)}" else base
        readableDatabase.rawQuery(sql,if(type==null)null else arrayOf(type)).use{c->while(c.moveToNext())out+=arrayOf(c.getString(0)?:"",c.getString(1)?:"",c.getString(2),c.getLong(3).toString(),c.getLong(4).toString())}
        return out
    }
    @Synchronized fun saveSms(id:String,address:String,body:String,box:String,at:Long) {
        val cutoff=context.getSharedPreferences("vuta_archive_clear",Context.MODE_PRIVATE).getLong("sms_${box}_cutoff",0L)
        if(at<=cutoff) return
        writableDatabase.execSQL("INSERT OR IGNORE INTO saved_sms(id,address,body,box,happened_at) VALUES(?,?,?,?,?)",arrayOf(id,address,body,box,at))
    }
    @Synchronized fun savedSms(box:String, limit:Int=0, offset:Int=0, query:String="", importantOnly:Boolean=false):List<Array<String>> {
        val out=mutableListOf<Array<String>>()
        val clauses=mutableListOf("s.box=?")
        val args=mutableListOf(box)
        if(query.isNotBlank()){clauses += "(s.address LIKE ? ESCAPE '\\' OR s.body LIKE ? ESCAPE '\\')"; val q="%${escapeLike(query)}%"; args+=q;args+=q}
        if(importantOnly) clauses += "COALESCE(f.important,0)=1"
        val base="SELECT s.id,s.address,s.body,s.happened_at,COALESCE(f.important,0),COALESCE(f.risk_score,0),COALESCE(f.risk_level,'LOW'),COALESCE(f.filtered_reason,'') FROM saved_sms s LEFT JOIN sms_flags f ON f.sms_id=s.id WHERE ${clauses.joinToString(" AND ")} ORDER BY s.happened_at DESC"
        val sql=if(limit>0) "$base LIMIT $limit OFFSET ${offset.coerceAtLeast(0)}" else base
        readableDatabase.rawQuery(sql,args.toTypedArray()).use{c->while(c.moveToNext())out+=arrayOf(c.getString(0),c.getString(1)?:"",c.getString(2),c.getLong(3).toString(),c.getInt(4).toString(),c.getInt(5).toString(),c.getString(6),c.getString(7))}
        return out
    }
    @Synchronized fun savedSmsCount(box:String, query:String="", importantOnly:Boolean=false):Int {
        val clauses=mutableListOf("s.box=?");val args=mutableListOf(box)
        if(query.isNotBlank()){clauses+="(s.address LIKE ? ESCAPE '\\' OR s.body LIKE ? ESCAPE '\\')";val q="%${escapeLike(query)}%";args+=q;args+=q}
        if(importantOnly)clauses+="COALESCE(f.important,0)=1"
        readableDatabase.rawQuery("SELECT COUNT(*) FROM saved_sms s LEFT JOIN sms_flags f ON f.sms_id=s.id WHERE ${clauses.joinToString(" AND ")}",args.toTypedArray()).use{c->return if(c.moveToFirst())c.getInt(0) else 0}
    }
    @Synchronized fun setSmsImportant(id:String, important:Boolean){writableDatabase.execSQL("INSERT OR REPLACE INTO sms_flags(sms_id,important,risk_score,risk_level,filtered_reason) VALUES(?, ?, COALESCE((SELECT risk_score FROM sms_flags WHERE sms_id=?),0), COALESCE((SELECT risk_level FROM sms_flags WHERE sms_id=?),'LOW'), COALESCE((SELECT filtered_reason FROM sms_flags WHERE sms_id=?),''))",arrayOf(id,if(important)1 else 0,id,id,id))}
    @Synchronized fun setSmsRisk(id:String, score:Int, level:String, reason:String=""){writableDatabase.execSQL("INSERT OR REPLACE INTO sms_flags(sms_id,important,risk_score,risk_level,filtered_reason) VALUES(?,COALESCE((SELECT important FROM sms_flags WHERE sms_id=?),0),?,?,?)",arrayOf(id,id,score.coerceIn(0,100),level,reason))}
    @Synchronized fun deleteSavedSms(id:String){writableDatabase.delete("saved_sms","id=?",arrayOf(id));writableDatabase.delete("sms_flags","sms_id=?",arrayOf(id))}
    @Synchronized fun clearSavedCalls() {
        writableDatabase.delete("saved_calls",null,null)
        context.getSharedPreferences("vuta_archive_clear",Context.MODE_PRIVATE).edit().putLong("calls_cutoff",System.currentTimeMillis()).apply()
    }
    @Synchronized fun clearSavedSms() {
        writableDatabase.delete("saved_sms",null,null);writableDatabase.delete("sms_flags",null,null)
        val now=System.currentTimeMillis()
        context.getSharedPreferences("vuta_archive_clear",Context.MODE_PRIVATE).edit().putLong("sms_IN_cutoff",now).putLong("sms_OUT_cutoff",now).apply()
    }
    @Synchronized fun clearSavedRecords() { clearSavedCalls(); clearSavedSms() }

    @Synchronized fun addNumber(number: String, label: String, kind: String) {
        val clean = number.trim(); if (clean.isEmpty()) return
        writableDatabase.execSQL("INSERT OR REPLACE INTO numbers(number,label,kind) VALUES(?,?,?)", arrayOf(clean, label.ifBlank { clean }, kind))
    }
    @Synchronized fun removeNumber(number: String) { writableDatabase.delete("numbers", "number=?", arrayOf(number)) }
    @Synchronized fun numbers(kind: String): List<Pair<String,String>> {
        val out = mutableListOf<Pair<String,String>>(); readableDatabase.rawQuery("SELECT number,label FROM numbers WHERE kind=? ORDER BY label", arrayOf(kind)).use { while (it.moveToNext()) out += it.getString(0) to it.getString(1) }; return out
    }
    @Synchronized fun matchingKind(number: String): String? {
        readableDatabase.rawQuery("SELECT number,kind FROM numbers", null).use { c -> while (c.moveToNext()) if (PhoneNumberUtils.compare(number, c.getString(0))) return c.getString(1) }; return null
    }
    @Synchronized fun addPrefix(prefix: String, label: String = "Đầu số") { val p=prefix.trim(); if(p.isNotEmpty()) writableDatabase.execSQL("INSERT OR REPLACE INTO prefixes(prefix,label) VALUES(?,?)", arrayOf(p,label)) }
    @Synchronized fun prefixes(): List<Pair<String,String>> { val out= mutableListOf<Pair<String,String>>(); readableDatabase.rawQuery("SELECT prefix,label FROM prefixes ORDER BY prefix",null).use{while(it.moveToNext())out+=it.getString(0) to it.getString(1)};return out }
    @Synchronized fun removePrefix(prefix:String){writableDatabase.delete("prefixes","prefix=?",arrayOf(prefix))}
    @Synchronized fun blockedByPrefix(number:String):String? { val digits=number.filter{it.isDigit()}; prefixes().firstOrNull{digits.startsWith(it.first.filter{c->c.isDigit()})}?.let{return it.first};return null }
    @Synchronized fun addHistory(number: String?, kind: String, reason: String) { writableDatabase.execSQL("INSERT INTO history(number,kind,reason,happened_at) VALUES(?,?,?,?)", arrayOf(number ?: "Không xác định", kind, reason, System.currentTimeMillis())) }
    @Synchronized fun historyCount(kind: String? = null): Int { val sql=if(kind==null)"SELECT COUNT(*) FROM history" else "SELECT COUNT(*) FROM history WHERE kind=?";readableDatabase.rawQuery(sql,if(kind==null)null else arrayOf(kind)).use{return if(it.moveToFirst())it.getInt(0) else 0} }
    @Synchronized fun addSecurityEvent(eventType: String, riskLevel: String, source: String, action: String) {
        writableDatabase.execSQL("INSERT INTO security_events(event_type,risk_level,source,action,happened_at) VALUES(?,?,?,?,?)", arrayOf(eventType, riskLevel, source, action, System.currentTimeMillis()))
    }
    @Synchronized fun securityEventCount(): Int = readableDatabase.rawQuery("SELECT COUNT(*) FROM security_events", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
    @Synchronized fun recentSecurityEvents(limit: Int = 50): List<String> {
        val out = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT event_type,risk_level,source,action,happened_at FROM security_events ORDER BY happened_at DESC LIMIT ?", arrayOf(limit.coerceIn(1, 200).toString())).use { c ->
            while (c.moveToNext()) out += "${c.getString(0)} • ${c.getString(1)} • ${c.getString(2)} • ${c.getString(3)} • ${c.getLong(4)}"
        }
        return out
    }
    @Synchronized fun clearHistory() { writableDatabase.delete("history",null,null) }
    @Synchronized fun historyRows(from:Long=0L):List<Array<String>> { val out= mutableListOf<Array<String>>();readableDatabase.rawQuery("SELECT number,kind,reason,happened_at FROM history WHERE happened_at>=? ORDER BY happened_at DESC",arrayOf(from.toString())).use{while(it.moveToNext())out+= arrayOf(it.getString(0)?:"",it.getString(1),it.getString(2),it.getLong(3).toString())};return out }
    @Synchronized fun searchHistory(query:String, kind:String="ALL", from:Long=0L):List<Array<String>> {
        val out=mutableListOf<Array<String>>()
        val sql="SELECT number,kind,reason,happened_at FROM history WHERE happened_at>=? AND (?='ALL' OR kind=?) AND (number LIKE ? OR reason LIKE ?) ORDER BY happened_at DESC"
        val q="%${escapeLike(query)}%"
        val escapedSql=sql.replace("number LIKE ?", "number LIKE ? ESCAPE '\\'").replace("reason LIKE ?", "reason LIKE ? ESCAPE '\\'")
        readableDatabase.rawQuery(escapedSql,arrayOf(from.toString(),kind,kind,q,q)).use{while(it.moveToNext())out+=arrayOf(it.getString(0)?:"",it.getString(1),it.getString(2),it.getLong(3).toString())}
        return out
    }
    @Synchronized fun exportJson():org.json.JSONObject {
        val root=org.json.JSONObject().put("schema",1).put("createdAt",System.currentTimeMillis())
        val ns=org.json.JSONArray(); readableDatabase.rawQuery("SELECT number,label,kind FROM numbers ORDER BY number",null).use{while(it.moveToNext())ns.put(org.json.JSONObject().put("number",it.getString(0)).put("label",it.getString(1)).put("kind",it.getString(2)))}
        val ps=org.json.JSONArray(); readableDatabase.rawQuery("SELECT prefix,label FROM prefixes ORDER BY prefix",null).use{while(it.moveToNext())ps.put(org.json.JSONObject().put("prefix",it.getString(0)).put("label",it.getString(1)))}
        val hs=org.json.JSONArray(); readableDatabase.rawQuery("SELECT number,kind,reason,happened_at FROM history ORDER BY happened_at DESC LIMIT 100000",null).use{while(it.moveToNext())hs.put(org.json.JSONObject().put("number",it.getString(0)).put("kind",it.getString(1)).put("reason",it.getString(2)).put("at",it.getLong(3)))}
        val usage=org.json.JSONArray(); readableDatabase.rawQuery("SELECT day_start,usage_ms,night_ms,unlocks,incoming,outgoing,missed,blocked,call_seconds FROM usage_daily ORDER BY day_start DESC LIMIT 730",null).use{while(it.moveToNext())usage.put(org.json.JSONObject().put("day",it.getLong(0)).put("usage",it.getLong(1)).put("night",it.getLong(2)).put("unlocks",it.getInt(3)).put("incoming",it.getInt(4)).put("outgoing",it.getInt(5)).put("missed",it.getInt(6)).put("blocked",it.getInt(7)).put("callSeconds",it.getLong(8)))}
        val security=org.json.JSONArray(); readableDatabase.rawQuery("SELECT event_type,risk_level,source,action,happened_at FROM security_events ORDER BY happened_at DESC LIMIT 100000",null).use{while(it.moveToNext())security.put(org.json.JSONObject().put("type",it.getString(0)).put("risk",it.getString(1)).put("source",it.getString(2)).put("action",it.getString(3)).put("at",it.getLong(4)))}
        val calls=org.json.JSONArray(); readableDatabase.rawQuery("SELECT id,number,name,type,happened_at,duration FROM saved_calls ORDER BY happened_at DESC LIMIT 250000",null).use{while(it.moveToNext())calls.put(org.json.JSONObject().put("id",it.getString(0)).put("number",it.getString(1)).put("name",it.getString(2)).put("type",it.getString(3)).put("at",it.getLong(4)).put("duration",it.getLong(5)))}
        val sms=org.json.JSONArray(); readableDatabase.rawQuery("SELECT s.id,s.address,s.body,s.box,s.happened_at,COALESCE(f.important,0),COALESCE(f.risk_score,0),COALESCE(f.risk_level,'LOW'),COALESCE(f.filtered_reason,'') FROM saved_sms s LEFT JOIN sms_flags f ON f.sms_id=s.id ORDER BY s.happened_at DESC LIMIT 250000",null).use{while(it.moveToNext())sms.put(org.json.JSONObject().put("id",it.getString(0)).put("address",it.getString(1)).put("body",it.getString(2)).put("box",it.getString(3)).put("at",it.getLong(4)).put("important",it.getInt(5)==1).put("riskScore",it.getInt(6)).put("riskLevel",it.getString(7)).put("filteredReason",it.getString(8)))}
        val prefs=org.json.JSONObject(); listOf("protection","vuta_schedule","vuta_automation","vuta_family","vuta_ui","vuta_sms_filter","vuta_archive_clear").forEach{key->val p=context.getSharedPreferences(key,Context.MODE_PRIVATE);val o=org.json.JSONObject();p.all.forEach{(k,v)->when(v){is String->o.put(k,v);is Boolean->o.put(k,v);is Int->o.put(k,v);is Long->o.put(k,v);is Float->o.put(k,v);is Double->o.put(k,v)}};prefs.put(key,o)}
        return root.put("numbers",ns).put("prefixes",ps).put("history",hs).put("usageDaily",usage).put("savedCalls",calls).put("savedSms",sms).put("securityEvents",security).put("preferences",prefs)
    }
    @Synchronized fun restoreJson(root:org.json.JSONObject) {
        require(root.optInt("schema",-1)==1) { "Phiên bản dữ liệu không được hỗ trợ" }
        val ns=root.getJSONArray("numbers");val ps=root.getJSONArray("prefixes");val hs=root.getJSONArray("history");val usage=root.optJSONArray("usageDaily");val calls=root.optJSONArray("savedCalls");val sms=root.optJSONArray("savedSms");val security=root.optJSONArray("securityEvents");val prefs=root.optJSONObject("preferences")
        require(ns.length()<=100000 && ps.length()<=10000 && hs.length()<=100000 && (usage?.length()?:0)<=730 && (calls?.length()?:0)<=250000 && (sms?.length()?:0)<=250000 && (security?.length()?:0)<=100000) { "Tệp sao lưu vượt giới hạn an toàn" }
        val db=writableDatabase;db.beginTransaction()
        try {
            db.delete("numbers",null,null);db.delete("prefixes",null,null);db.delete("history",null,null)
            for(i in 0 until ns.length()){val o=ns.getJSONObject(i);val n=o.getString("number").trim();val k=o.getString("kind");require(n.isNotEmpty() && k in setOf("ALLOW","BLOCK","FAMILY_ALLOW"));db.execSQL("INSERT INTO numbers(number,label,kind) VALUES(?,?,?)",arrayOf(n,o.optString("label",n),k))}
            for(i in 0 until ps.length()){val o=ps.getJSONObject(i);val v=o.getString("prefix").filter{it.isDigit()};require(v.isNotEmpty());db.execSQL("INSERT INTO prefixes(prefix,label) VALUES(?,?)",arrayOf(v,o.optString("label","Đầu số")))}
            for(i in 0 until hs.length()){val o=hs.getJSONObject(i);db.execSQL("INSERT INTO history(number,kind,reason,happened_at) VALUES(?,?,?,?)",arrayOf(o.optString("number"),o.getString("kind"),o.getString("reason"),o.getLong("at")))}
            if(usage!=null){db.delete("usage_daily",null,null);for(i in 0 until usage.length()){val o=usage.getJSONObject(i);db.execSQL("INSERT OR REPLACE INTO usage_daily(day_start,usage_ms,night_ms,unlocks,incoming,outgoing,missed,blocked,call_seconds,updated_at) VALUES(?,?,?,?,?,?,?,?,?,?)",arrayOf(o.getLong("day"),o.getLong("usage"),o.getLong("night"),o.getInt("unlocks"),o.getInt("incoming"),o.getInt("outgoing"),o.getInt("missed"),o.getInt("blocked"),o.getLong("callSeconds"),System.currentTimeMillis()))}}
            if(calls!=null){db.delete("saved_calls",null,null);for(i in 0 until calls.length()){val o=calls.getJSONObject(i);db.execSQL("INSERT OR REPLACE INTO saved_calls(id,number,name,type,happened_at,duration) VALUES(?,?,?,?,?,?)",arrayOf(o.getString("id"),o.optString("number"),o.optString("name"),o.getString("type"),o.getLong("at"),o.getLong("duration")))}}
            if(sms!=null){db.delete("saved_sms",null,null);db.delete("sms_flags",null,null);for(i in 0 until sms.length()){val o=sms.getJSONObject(i);val sid=o.getString("id");db.execSQL("INSERT OR REPLACE INTO saved_sms(id,address,body,box,happened_at) VALUES(?,?,?,?,?)",arrayOf(sid,o.optString("address"),o.getString("body"),o.getString("box"),o.getLong("at")));db.execSQL("INSERT OR REPLACE INTO sms_flags(sms_id,important,risk_score,risk_level,filtered_reason) VALUES(?,?,?,?,?)",arrayOf(sid,if(o.optBoolean("important"))1 else 0,o.optInt("riskScore"),o.optString("riskLevel","LOW"),o.optString("filteredReason")))}}
            if(security!=null){db.delete("security_events",null,null);for(i in 0 until security.length()){val o=security.getJSONObject(i);db.execSQL("INSERT INTO security_events(event_type,risk_level,source,action,happened_at) VALUES(?,?,?,?,?)",arrayOf(o.getString("type"),o.getString("risk"),o.getString("source"),o.getString("action"),o.getLong("at")))}}
            if(prefs!=null){val allowed=setOf("protection","vuta_schedule","vuta_automation","vuta_family","vuta_ui","vuta_sms_filter","vuta_archive_clear");for(key in allowed){val po=prefs.optJSONObject(key)?:continue;val ed=context.getSharedPreferences(key,Context.MODE_PRIVATE).edit().clear();po.keys().forEach{ k->val v=po.get(k);when(v){is String->ed.putString(k,v);is Boolean->ed.putBoolean(k,v);is Int->ed.putInt(k,v);is Long->ed.putLong(k,v);is Double->ed.putFloat(k,v.toFloat())}};ed.apply()}}
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized fun history(): List<String> = historyRows().map { "${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it[3].toLong()))}  •  ${it[1]}  •  ${it[0]}  •  ${it[2]}" }
}

object SpamPolicy {
    const val PREFS="protection"; const val ENABLED="enabled"; const val BLOCK_UNKNOWN="block_unknown"; const val BLOCK_NOT_CONTACTS="block_not_contacts"; const val CALL_MODE="call_mode"
    fun shouldFilterSms(context:Context, sender:String?, body:String=""):Pair<Boolean,String> {
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        val store=SpamStore(context)
        if (!prefs.getBoolean("sms_filter_enabled", true)) return false to "Bộ lọc SMS đang tắt"
        if (!sender.isNullOrBlank() && android.telephony.PhoneNumberUtils.isEmergencyNumber(sender)) return false to "Số khẩn cấp – luôn cho phép"
        if(!sender.isNullOrBlank()) {
            val kind=store.matchingKind(sender)
            if(kind=="ALLOW" || kind=="FAMILY_ALLOW") return false to "Số được cho phép – danh sách trắng"
            if(kind=="BLOCK" && prefs.getBoolean("sms_block_list",true)) return true to "SMS từ danh sách đen"
        }
        val keywordRules = prefs.getString("sms_block_keywords", "").orEmpty().lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val normalizedBody = java.text.Normalizer.normalize(body, java.text.Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "").replace("Đ", "D").uppercase(java.util.Locale.ROOT)
        val matchedKeyword = keywordRules.firstOrNull { raw ->
            val key = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFD)
                .replace("\\p{Mn}+".toRegex(), "").replace("Đ", "D").uppercase(java.util.Locale.ROOT)
            key.isNotBlank() && normalizedBody.contains(key)
        }
        if (matchedKeyword != null) return true to "Khớp từ khóa chặn: $matchedKeyword"
        if (prefs.getBoolean("sms_auto_filter_scam", true)) {
            val risk = SmsScamAnalyzer.analyze(body, context)
            val threshold = prefs.getInt("sms_risk_threshold", 80).coerceIn(30, 100)
            if (risk.score >= threshold) return true to "Nghi lừa đảo (${risk.score}/100): ${risk.reasons.joinToString("; ").take(240)}"
        }
        val category=SmsCategoryPolicy.classify(sender, body)
        if(category!=null) {
            return if(SmsCategoryPolicy.categoryAllowed(context, category)) false to "Cho phép: ${category.label}"
            else true to "Đã chặn: ${category.label} (${category.reason})"
        }
        if(sender.isNullOrBlank() && prefs.getBoolean("sms_block_unknown",false)) return true to "SMS không có số hiển thị"
        if(!sender.isNullOrBlank() && prefs.getBoolean("sms_block_not_contacts",false) && !isInContacts(context,sender)) return true to "SMS từ số ngoài danh bạ"
        return false to "Không khớp bộ lọc SMS"
    }

    fun isEnabled(context:Context):Boolean {
        // Master protection switch only. Quiet schedules must not disable explicit
        // allow/block lists or the CallScreeningService as a whole.
        return context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).getBoolean(ENABLED,true)
    }
    fun shouldBlock(context:Context, number:String?):Pair<Boolean,String> {
        val store=SpamStore(context)
        if(!number.isNullOrBlank() && android.telephony.PhoneNumberUtils.isEmergencyNumber(number)) return false to "Số khẩn cấp – luôn cho phép"
        if(!number.isNullOrBlank()) {
            val kind=store.matchingKind(number)
            if(kind=="ALLOW" || kind=="FAMILY_ALLOW") return false to "Danh sách trắng – luôn cho phép"
        }
        if(!isEnabled(context)) return false to "Đã tắt bảo vệ tự động"
        // Explicit BLOCK-list entries are evaluated above and remain active at all times.
        // Quiet schedules gate only the time-based/contact/unknown-number restrictions.
        if (QuietScheduleStore.isConfigured(context) && !QuietScheduleStore.isActive(context))
            return false to "Ngoài thời gian của các lịch tránh làm phiền"
        val prefs=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE)
        if(!number.isNullOrBlank() && store.matchingKind(number)=="BLOCK" && prefs.getBoolean("call_block_list",true)) return true to "Danh sách đen"
        val mode=CallControlPolicy.mode(context)
        if(number.isNullOrBlank()) return if(prefs.getBoolean(BLOCK_UNKNOWN,false) || SmartAutomation.shouldRestrictUnknown(context)) true to "Số ẩn danh / Smart Automation" else false to "Cho phép số ẩn danh"
        val inContacts = isInContacts(context,number)
        val canReadContacts = context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (canReadContacts && prefs.getBoolean("block_contacts", false) && inContacts) return true to "Chặn số có trong danh bạ"
        if (canReadContacts && prefs.getBoolean(BLOCK_NOT_CONTACTS,false) && !inContacts) return true to "Chặn số ngoài danh bạ"
        if(mode==CallControlPolicy.ALLOW_ALL) return false to "Cho phép tất cả"
        if (SmartAutomation.shouldRestrictUnknown(context) && !inContacts) return true to "Smart Automation: hạn chế số ngoài danh bạ"
        if(mode==CallControlPolicy.WARN_UNKNOWN) return if(!inContacts) false to "Cảnh báo số lạ (không chặn)" else false to "Cho phép"
        val prefix=store.blockedByPrefix(number)
        if(prefix!=null) return true to "Quy tắc đầu số $prefix"
        if(mode==CallControlPolicy.APPROVED_ONLY || FamilyPolicy.approvedOnly(context)) {
            if(store.matchingKind(number)!="ALLOW" && store.matchingKind(number)!="FAMILY_ALLOW") return true to "Chưa có trong danh sách được duyệt"
        }
        if(mode==CallControlPolicy.BLOCK_NON_CONTACTS && !inContacts) return true to "Chặn số ngoài danh bạ"
        return false to "Không khớp quy tắc chặn"
    }
    private fun isInContacts(context:Context,number:String):Boolean {
        // Fail open when Contacts permission is absent: lack of permission must not turn every
        // caller into an assumed unknown contact and trigger an unintended block.
        if (context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return true
        return try {
            val uri=android.net.Uri.withAppendedPath(android.provider.ContactsContract.PhoneLookup.CONTENT_FILTER_URI,android.net.Uri.encode(number))
            context.contentResolver.query(uri,arrayOf(android.provider.ContactsContract.PhoneLookup._ID),null,null,null)?.use{it.moveToFirst()}?:true
        } catch(_:SecurityException){true}
    }
}
