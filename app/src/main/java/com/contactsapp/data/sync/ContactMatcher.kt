package com.contactsapp.data.sync

import com.contactsapp.model.Contact

object ContactMatcher {

    fun cleanPhone(number: String): String {
        return number.replace("[^0-9+]".toRegex(), "")
    }

    /**
     * So khớp liên hệ theo số điện thoại (ưu tiên) hoặc theo cả tên và email.
     */
    fun isMatchByPhoneOrName(room: Contact, sys: Contact): Boolean {
        val sysPhones = sys.phoneNumbers.map { cleanPhone(it.number) }.filter { it.isNotBlank() }
        val roomPhones = room.phoneNumbers.map { cleanPhone(it.number) }.filter { it.isNotBlank() }

        if (sysPhones.isNotEmpty() && roomPhones.any { it in sysPhones }) {
            return true
        }

        val nameMatches = room.name.trim().equals(sys.name.trim(), ignoreCase = true)
        val emailMatches = !room.email.isNullOrBlank() && room.email.trim().equals(sys.email?.trim(), ignoreCase = true)
        return nameMatches && emailMatches
    }

    /**
     * Kiểm tra nội dung giữa hai liên hệ có sự khác biệt (tên, email, danh sách số điện thoại/nhãn).
     */
    fun isContentDifferent(c1: Contact, c2: Contact): Boolean {
        if (c1.name.trim() != c2.name.trim()) return true
        val e1 = c1.email?.trim() ?: ""
        val e2 = c2.email?.trim() ?: ""
        if (e1 != e2) return true
        if (c1.phoneNumbers.size != c2.phoneNumbers.size) return true

        val p1 = c1.phoneNumbers.map { Triple(cleanPhone(it.number), it.label.trim(), it.isPrimary) }.toSet()
        val p2 = c2.phoneNumbers.map { Triple(cleanPhone(it.number), it.label.trim(), it.isPrimary) }.toSet()
        return p1 != p2
    }
}
