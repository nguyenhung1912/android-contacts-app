package com.contactsapp.model

import android.provider.ContactsContract

enum class PhoneLabel(val displayName: String, val systemType: Int) {
    MOBILE("Di động", ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE),
    WORK("Công việc", ContactsContract.CommonDataKinds.Phone.TYPE_WORK),
    HOME("Nhà riêng", ContactsContract.CommonDataKinds.Phone.TYPE_HOME),
    OTHER("Khác", ContactsContract.CommonDataKinds.Phone.TYPE_OTHER);

    companion object {
        val ALL_LABELS: List<String> = entries.map { it.displayName }
        val DEFAULT: PhoneLabel = MOBILE

        fun fromDisplayName(name: String?): PhoneLabel {
            if (name.isNullOrBlank()) return DEFAULT
            return entries.find { it.displayName.equals(name.trim(), ignoreCase = true) } ?: OTHER
        }

        fun fromSystemType(type: Int): PhoneLabel {
            return entries.find { it.systemType == type } ?: OTHER
        }
    }
}
