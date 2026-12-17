package com.vutaride.app.protection

import android.content.Context
import java.text.Normalizer
import java.util.Locale

/** Local, heuristic SMS category routing. A match is a routing hint, not sender authentication. */
object SmsCategoryPolicy {
    data class Category(val key: String, val label: String, val reason: String)

    private fun normalize(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .uppercase(Locale.ROOT)
        .replace("Đ", "D")

    fun classify(sender: String?, body: String?): Category? {
        val s = normalize(sender.orEmpty())
        val b = normalize(body.orEmpty())
        val all = "$s $b"
        fun hasAny(vararg terms: String) = terms.any { all.contains(normalize(it)) }

        // Specific categories must be checked before the generic Brandname fallback.
        if (hasAny("VIETTEL", "VINAPHONE", "VINA PHONE", "MOBIFONE", "MOBILEFONE", "VIETNAMOBILE", "ITEL", "G-MOBILE", "GMOBILE", "VNPT", "FPT TELECOM", "CMC TELECOM"))
            return Category("network", "Nhà mạng", "SMS thuộc nhóm nhà mạng")
        if (hasAny("CONG AN", "CONGAN", "BO CONG AN", "BOCONGAN", "POLICE", "CAND", "CSGT", "GIAO THONG", "TOA AN", "VIEN KIEM SAT", "CO QUAN THUE", "TONG CUC THUE", "THUE DIEN TU", "HAI QUAN", "KHO BAC", "UBND", "UY BAN NHAN DAN", "DICH VU CONG", "VNEID", "BHXH", "BAO HIEM XA HOI", "CHINH PHU", "BO TU PHAP"))
            return Category("government", "Cơ quan nhà nước", "SMS thuộc nhóm cơ quan nhà nước")
        if (hasAny("NGAN HANG", "BANK", "VI DIEN TU", "MOMO", "ZALOPAY", "VNPAY", "SHOPEEPAY", "PAYOO", "TIN DUNG", "THE TIN DUNG", "CHUYEN KHOAN", "TAI KHOAN THANH TOAN"))
            return Category("finance", "Ngân hàng và ví điện tử", "SMS thuộc nhóm ngân hàng/tài chính")
        if (hasAny("BAO HIEM", "INSURANCE", "Y TE", "BENH VIEN", "PHONG KHAM", "SO Y TE", "TIEM CHUNG", "VACCINE", "MEDICAL"))
            return Category("health", "Bảo hiểm và y tế", "SMS thuộc nhóm bảo hiểm/y tế")
        if (hasAny("GIAO HANG", "VAN CHUYEN", "SHIPPER", "DELIVERY", "GHTK", "GHN", "VIETTEL POST", "VNPOST", "J&T", "JNT", "SPX", "SHOPEE EXPRESS", "GRAB EXPRESS"))
            return Category("delivery", "Giao hàng và vận chuyển", "SMS thuộc nhóm giao hàng/vận chuyển")
        if (hasAny("KHUYEN MAI", "QUANG CAO", "UU DAI", "FLASH SALE", "GIA SUC", "TRUNG THUONG", "NHAN QUA", "VOUCHER", "SALE OFF", "MARKETING", "TUYEN DUNG", "MUA NGAY", "DANG KY NGAY"))
            return Category("marketing", "Quảng cáo và tiếp thị", "SMS thuộc nhóm quảng cáo/tiếp thị")

        // Alphanumeric sender IDs (e.g. brand labels) are optionally controlled separately.
        val compactSender = s.replace("[^A-Z0-9]".toRegex(), "")
        if (compactSender.length in 3..15 && compactSender.any { it.isLetter() } && !compactSender.all { it.isDigit() })
            return Category("brand", "SMS Brandname", "SMS từ tên định danh/Brandname")
        return null
    }

    /** Returns null for uncategorized messages; true means allow, false means filter. */
    fun categoryAllowed(context: Context, category: Category): Boolean =
        context.getSharedPreferences(SpamPolicy.PREFS, Context.MODE_PRIVATE)
            .getBoolean("sms_category_${category.key}", true)
}
