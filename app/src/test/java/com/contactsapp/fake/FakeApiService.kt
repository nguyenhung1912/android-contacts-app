package com.contactsapp.fake

import com.contactsapp.data.model.User
import com.contactsapp.data.network.ApiService
import kotlinx.coroutines.delay
import java.io.IOException

/**
 * Test double mô phỏng ApiService cho việc kiểm thử Unit Test.
 * Không thay đổi bất kỳ code nào trong production.
 */
class FakeApiService(
    initialUsers: List<User> = emptyList()
) : ApiService {

    private val usersMap = LinkedHashMap<String, User>().apply {
        initialUsers.forEach { put(it.id, it) }
    }

    var shouldThrowError = false
    var errorToThrow: Exception = IOException("Lỗi kết nối mạng giả lập")
    var networkDelayMs = 0L

    override suspend fun getUsers(): List<User> {
        simulateNetwork()
        return usersMap.values.toList()
    }

    override suspend fun getUser(id: String): User {
        simulateNetwork()
        return usersMap[id] ?: throw IOException("Không tìm thấy user với id: $id")
    }

    override suspend fun createUser(user: User): User {
        simulateNetwork()
        val newId = if (user.id.isNotBlank()) user.id else (usersMap.size + 1).toString()
        val created = user.copy(id = newId)
        usersMap[newId] = created
        return created
    }

    override suspend fun updateUser(id: String, user: User): User {
        simulateNetwork()
        if (!usersMap.containsKey(id)) {
            throw IOException("Không tìm thấy user với id: $id để cập nhật")
        }
        val updated = user.copy(id = id)
        usersMap[id] = updated
        return updated
    }

    override suspend fun deleteUser(id: String): User {
        simulateNetwork()
        return usersMap.remove(id) ?: throw IOException("Không tìm thấy user với id: $id để xóa")
    }

    private suspend fun simulateNetwork() {
        if (networkDelayMs > 0) {
            delay(networkDelayMs)
        }
        if (shouldThrowError) {
            throw errorToThrow
        }
    }

    fun setUsers(users: List<User>) {
        usersMap.clear()
        users.forEach { usersMap[it.id] = it }
    }

    fun getCurrentUsers(): List<User> = usersMap.values.toList()
}
