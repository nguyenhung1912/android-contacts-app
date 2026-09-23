package com.example.contacts_app

data class Contact(
    val id: Int,
    val name: String,
    val phoneNumber: String
)

fun getSampleContacts(): List<Contact> {
    return listOf(
        Contact(
            id = 1,
            name = "Nguyễn Văn An",
            phoneNumber = "0901234567"
        ),
        Contact(
            id = 2,
            name = "Trần Thị Bích",
            phoneNumber = "0912345678"
        ),
        Contact(
            id = 3,
            name = "Lê Hoàng Nam",
            phoneNumber = "0987654321"
        ),
        Contact(
            id = 4,
            name = "Phạm Minh Đức",
            phoneNumber = "0978112233"
        ),
        Contact(
            id = 5,
            name = "Hoàng Thu Thảo",
            phoneNumber = "0934567890"
        ),
        Contact(
            id = 6,
            name = "Đỗ Quang Hùng",
            phoneNumber = "0945678901"
        )
    )
}
