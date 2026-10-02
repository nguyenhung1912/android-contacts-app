package com.contactsapp.util

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import android.widget.Toast

fun makePhoneCall(context: Context, phoneNumber: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = "tel:${phoneNumber.trim()}".toUri()
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Không thể mở ứng dụng gọi điện", Toast.LENGTH_SHORT).show()
    }
}
