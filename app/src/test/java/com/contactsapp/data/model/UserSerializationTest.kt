package com.contactsapp.data.model

import com.contactsapp.factory.UserTestDataFactory
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit Test kiểm tra tính toàn vẹn của việc serialize và deserialize đối tượng User với Gson.
 */
class UserSerializationTest {

    private lateinit var gson: Gson

    @Before
    fun setUp() {
        gson = Gson()
    }

    @Test
    fun user_serialization_containsAllExpectedJsonKeys() {
        val user = User(
            id = "101",
            name = "Trần Văn B",
            email = "tranvanb@gmail.com",
            phone = "0901234567",
            avatar = "https://example.com/avatar.jpg"
        )

        val json = gson.toJson(user)

        assertTrue(json.contains("\"id\":\"101\""))
        assertTrue(json.contains("\"name\":\"Trần Văn B\""))
        assertTrue(json.contains("\"email\":\"tranvanb@gmail.com\""))
        assertTrue(json.contains("\"phone\":\"0901234567\""))
        assertTrue(json.contains("\"avatar\":\"https://example.com/avatar.jpg\""))
    }

    @Test
    fun user_deserialization_parsesCompleteJsonCorrectly() {
        val json = """
            {
                "id": "1",
                "name": "Mr. George Paucek",
                "email": "Alvah_Denesik@yahoo.com",
                "avatar": "https://cdn.jsdelivr.net/gh/faker-js/assets-person-portrait/female/512/76.jpg",
                "phone": "1-521-351-4091"
            }
        """.trimIndent()

        val user = gson.fromJson(json, User::class.java)

        assertEquals("1", user.id)
        assertEquals("Mr. George Paucek", user.name)
        assertEquals("Alvah_Denesik@yahoo.com", user.email)
        assertEquals("1-521-351-4091", user.phone)
        assertEquals("https://cdn.jsdelivr.net/gh/faker-js/assets-person-portrait/female/512/76.jpg", user.avatar)
    }

    @Test
    fun user_deserialization_handlesMissingOptionalKeysWithDefaultValues() {
        val json = """
            {
                "name": "Anonymous"
            }
        """.trimIndent()

        val user = gson.fromJson(json, User::class.java)

        assertEquals("Anonymous", user.name)
        assertEquals("", user.id)
        assertEquals("", user.email)
        assertEquals("", user.phone)
        assertEquals("", user.avatar)
    }

    @Test
    fun user_roundTrip_preservesExtremeAndUnicodeCharacters() {
        val original = UserTestDataFactory.edgeCaseUserWithExtremeName
        val json = gson.toJson(original)
        val deserialized = gson.fromJson(json, User::class.java)

        assertEquals(original.id, deserialized.id)
        assertEquals(original.name, deserialized.name)
        assertEquals(original.email, deserialized.email)
        assertEquals(original.phone, deserialized.phone)
        assertEquals(original.avatar, deserialized.avatar)
    }

    @Test
    fun userList_deserialization_parsesArrayCorrectly() {
        val json = """
            [
                {"id":"1","name":"User 1","email":"u1@test.com","phone":"111","avatar":""},
                {"id":"2","name":"User 2","email":"u2@test.com","phone":"222","avatar":""}
            ]
        """.trimIndent()

        val listType = object : TypeToken<List<User>>() {}.type
        val userList: List<User> = gson.fromJson(json, listType)

        assertEquals(2, userList.size)
        assertEquals("User 1", userList[0].name)
        assertEquals("User 2", userList[1].name)
    }
}
