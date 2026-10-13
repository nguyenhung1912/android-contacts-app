package com.contactsapp.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.contactsapp.ui.theme.InputBorder
import com.contactsapp.ui.theme.PrimaryBlue
import com.contactsapp.ui.theme.TextPrimary

@Composable
fun appTextFieldColors(): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedBorderColor = PrimaryBlue,
        unfocusedBorderColor = InputBorder,
        cursorColor = PrimaryBlue,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary
    )
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard?.setPrimaryClip(clip)
}
