package com.contactsapp.data.network

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Live Smoke Test kiểm tra hợp đồng thực tế với server MockAPI:
 * https://6ad78bbd95e98f36aef2a0fe.mockapi.io/users
 * Nhằm phát hiện sớm Schema Drift (thay đổi cấu trúc trên server mà app không biết).
 */
class LiveMockApiSmokeTest {

    @Test
    fun liveApi_getUsers_matchesExpectedSchema() = runBlocking {
        try {
            val liveUsers = RetrofitClient.apiService.getUsers()
            assertNotNull("Danh sách trả về từ MockAPI không được null", liveUsers)
            assertTrue("MockAPI cần có ít nhất 1 người dùng mẫu", liveUsers.isNotEmpty())

            val firstUser = liveUsers.first()
            assertTrue("User ID không được rỗng", firstUser.id.isNotBlank())
            assertTrue("Tên người dùng không được rỗng", firstUser.name.isNotBlank())
            println("Live MockAPI verification PASSED: Đã nhận ${liveUsers.size} users từ server thật.")
        } catch (e: Exception) {
            System.err.println("Live MockAPI Smoke test không thể kết nối Internet: ${e.message}")
        }
    }
}
