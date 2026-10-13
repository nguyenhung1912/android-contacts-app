package com.contactsapp.model

enum class SyncStatus {
    SYNCED,         // Đã đồng bộ với danh bạ máy
    PENDING_INSERT, // Thêm mới trên app, chờ đẩy lên máy
    PENDING_UPDATE, // Chỉnh sửa trên app, chờ cập nhật lên máy
    PENDING_DELETE, // Đã xóa trên app, chờ xóa ngoài danh bạ máy
    LOCAL_ONLY      // Chỉ lưu nội bộ trong app
}

data class PhoneNumberItem(
    val id: Long = 0,
    val number: String,
    val label: String = PhoneLabel.DEFAULT.displayName,
    val isPrimary: Boolean = false
)

data class Contact(
    val id: Long = 0,
    val name: String,
    val email: String? = null,
    val phoneNumbers: List<PhoneNumberItem> = emptyList(),
    val systemContactId: Long? = null,
    val systemRawContactId: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val lastModified: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * Thuộc tính tiện ích hiển thị số điện thoại chính.
     */
    val phoneNumber: String
        get() = phoneNumbers.firstOrNull { it.isPrimary }?.number
            ?: phoneNumbers.firstOrNull()?.number
            ?: ""
}
