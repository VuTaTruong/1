package com.vutaride.app.protection

import android.app.Activity
import android.os.Bundle
import android.telephony.SmsManager
import android.net.Uri
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.view.ViewGroup

/** Minimal SMS compose target required for Android's default SMS role eligibility. */
class SmsComposeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val recipient = intent.data?.schemeSpecificPart.orEmpty()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24,24,24,24) }
        root.addView(TextView(this).apply { text = "Soạn tin nhắn · VutaRide"; textSize = 20f })
        val to = EditText(this).apply { hint = "Số điện thoại"; setText(recipient) }
        val body = EditText(this).apply { hint = "Nội dung tin nhắn"; minLines = 4; gravity = android.view.Gravity.TOP }
        val send = Button(this).apply { text = "GỬI SMS"; setOnClickListener {
            val number = to.text.toString().trim(); val text = body.text.toString()
            if (number.isNotBlank() && text.isNotBlank()) runCatching {
                SmsManager.getDefault().sendTextMessage(number, null, text, null, null)
                SpamStore(this@SmsComposeActivity).saveSms("out_${System.currentTimeMillis()}", number, text, "OUT", System.currentTimeMillis())
                finish()
            }.onFailure { body.error = "Không gửi được SMS: ${it.message}" }
            else if (number.isBlank()) to.error = "Nhập số nhận" else body.error = "Nhập nội dung"
        } }
        root.addView(to, ViewGroup.LayoutParams(-1, -2)); root.addView(body, ViewGroup.LayoutParams(-1, -2)); root.addView(send, ViewGroup.LayoutParams(-1, -2))
        setContentView(root)
    }
}
