package com.contactsapp.fake

import com.contactsapp.data.model.User
import com.contactsapp.data.network.ApiService
import java.io.IOException

/**
 * Test double của ApiService phục vụ cho Android Instrumented & Compose UI tests.
 */
class TestApiService(
    initialUsers: List<User> = emptyList()
) : ApiService {

    private val usersMap = LinkedHashMap<String, User>().apply {
        initialUsers.forEach { put(it.id, it) }
    }

    var shouldThrowError = false
    var errorToThrow: Exception = IOException("Lỗi kết nối giả lập")

    override suspend fun getUsers(): List<User> {
        if (shouldThrowError) throw errorToThrow
        return usersMap.values.toList()
    }

    override suspend fun getUser(id: String): User {
        if (shouldThrowError) throw errorToThrow
        return usersMap[id] ?: throw IOException("Không tìm thấy user với id: $id")
    }

    override suspend fun createUser(user: User): User {
        if (shouldThrowError) throw errorToThrow
        val newId = if (user.id.isNotBlank()) user.id else (usersMap.size + 1).toString()
        val created = user.copy(id = newId)
        usersMap[newId] = created
        return created
    }

    override suspend fun updateUser(id: String, user: User): User {
        if (shouldThrowError) throw errorToThrow
        val updated = user.copy(id = id)
        usersMap[id] = updated
        return updated
    }

    override suspend fun deleteUser(id: String): User {
        if (shouldThrowError) throw errorToThrow
        return usersMap.remove(id) ?: throw IOException("Không tìm thấy user")
    }
}
