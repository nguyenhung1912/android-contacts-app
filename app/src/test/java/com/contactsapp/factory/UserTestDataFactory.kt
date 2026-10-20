package com.contactsapp.factory

import com.contactsapp.data.model.User

/**
 * Factory cung cấp các bộ dữ liệu User chuẩn hóa cho kiểm thử.
 */
object UserTestDataFactory {

    fun createSampleUser(
        id: String = "1",
        name: String = "Nguyen Van A",
        email: String = "nguyenvana@gmail.com",
        phone: String = "0912345678",
        avatar: String = "https://example.com/avatar1.jpg"
    ): User = User(id = id, name = name, email = email, phone = phone, avatar = avatar)

    fun createSampleUserList(count: Int = 5): List<User> {
        return (1..count).map { i ->
            User(
                id = i.toString(),
                name = "User #$i",
                email = "user$i@example.com",
                phone = "090000000$i",
                avatar = "https://example.com/avatar$i.jpg"
            )
        }
    }

    val edgeCaseUserWithExtremeName = User(
        id = "999",
        name = "A".repeat(500),
        email = "extreme.user@subdomain.example.com",
        phone = "+84 (028) 38.222.999 ext 123",
        avatar = "https://example.com/very_long_url_path/".repeat(5) + "avatar.png"
    )

    val xssSecurityUser = User(
        id = "888",
        name = "<script>alert('xss')</script>",
        email = "' OR '1'='1",
        phone = "0987654321; DROP TABLE users;",
        avatar = "javascript:alert(1)"
    )
}
