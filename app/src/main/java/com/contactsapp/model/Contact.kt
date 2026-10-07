package com.contactsapp.model

data class PhoneNumberItem(
    val id: Long = 0,
    val number: String,
    val label: String = "Di động",
    val isPrimary: Boolean = false
)

data class Contact(
    val id: Long = 0,
    val name: String,
    val email: String? = null,
    val avatarColor: Long = 0xFF2563EB,
    val phoneNumbers: List<PhoneNumberItem> = emptyList()
) {
    constructor(
        id: Long = 0,
        name: String,
        phoneNumber: String,
        email: String? = null,
        avatarColor: Long = 0xFF2563EB
    ) : this(
        id = id,
        name = name,
        email = email,
        avatarColor = avatarColor,
        phoneNumbers = if (phoneNumber.isNotBlank()) listOf(
            PhoneNumberItem(number = phoneNumber, label = "Di động", isPrimary = true)
        ) else emptyList()
    )

    /**
     * Thuộc tính tiện ích tương thích ngược và hiển thị số điện thoại chính.
     */
    val phoneNumber: String
        get() = phoneNumbers.firstOrNull { it.isPrimary }?.number
            ?: phoneNumbers.firstOrNull()?.number
            ?: ""
}
