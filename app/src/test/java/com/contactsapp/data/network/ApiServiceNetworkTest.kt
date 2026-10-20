package com.contactsapp.data.network

import com.contactsapp.data.model.User
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Kiểm thử hợp đồng mạng (Network Contract & Chaos Testing) cho ApiService sử dụng MockWebServer.
 */
class ApiServiceNetworkTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var apiService: ApiService

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .writeTimeout(1, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        apiService = retrofit.create(ApiService::class.java)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun getUsers_success_sendsGetRequestAndParsesUserList() = runBlocking {
        val mockResponseBody = """
            [
                {
                    "id": "1",
                    "name": "Mr. George Paucek",
                    "email": "Alvah_Denesik@yahoo.com",
                    "phone": "1-521-351-4091",
                    "avatar": "https://example.com/avatar1.jpg"
                },
                {
                    "id": "2",
                    "name": "Owen Crooks Sr.",
                    "email": "Emelie_Kunze96@yahoo.com",
                    "phone": "(811) 735-6580",
                    "avatar": "https://example.com/avatar2.jpg"
                }
            ]
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(mockResponseBody)
                .addHeader("Content-Type", "application/json")
        )

        val users = apiService.getUsers()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("GET", recordedRequest.method)
        assertEquals("/users", recordedRequest.path)
        assertEquals(2, users.size)
        assertEquals("Mr. George Paucek", users[0].name)
        assertEquals("Owen Crooks Sr.", users[1].name)
    }

    @Test
    fun getUsers_emptyArray_returnsEmptyList() = runBlocking {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("[]")
                .addHeader("Content-Type", "application/json")
        )

        val users = apiService.getUsers()
        assertTrue(users.isEmpty())
    }

    @Test
    fun getUser_success_sendsCorrectPathAndParsesSingleUser() = runBlocking {
        val mockResponseBody = """
            {
                "id": "1",
                "name": "Mr. George Paucek",
                "email": "Alvah_Denesik@yahoo.com",
                "phone": "1-521-351-4091",
                "avatar": "https://example.com/avatar1.jpg"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(mockResponseBody)
                .addHeader("Content-Type", "application/json")
        )

        val user = apiService.getUser("1")

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("GET", recordedRequest.method)
        assertEquals("/users/1", recordedRequest.path)
        assertEquals("1", user.id)
        assertEquals("Mr. George Paucek", user.name)
    }

    @Test
    fun getUser_notFound404_throwsHttpException() = runBlocking {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setBody("Not Found")
        )

        try {
            apiService.getUser("999")
            fail("Cần phải ném HttpException cho mã 404")
        } catch (e: HttpException) {
            assertEquals(404, e.code())
        }
    }

    @Test
    fun createUser_success_sendsPostMethodAndBodyCorrectly() = runBlocking {
        val responseBody = """
            {
                "id": "11",
                "name": "Nguyen Van C",
                "email": "nguyenvanc@gmail.com",
                "phone": "0987654321",
                "avatar": "https://example.com/avatar.jpg"
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(responseBody)
                .addHeader("Content-Type", "application/json")
        )

        val newUser = User(
            name = "Nguyen Van C",
            email = "nguyenvanc@gmail.com",
            phone = "0987654321",
            avatar = "https://example.com/avatar.jpg"
        )

        val createdUser = apiService.createUser(newUser)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("POST", recordedRequest.method)
        assertEquals("/users", recordedRequest.path)
        assertTrue(recordedRequest.headers["Content-Type"]?.contains("application/json") == true)
        val requestBody = recordedRequest.body.readUtf8()
        assertTrue(requestBody.contains("Nguyen Van C"))
        assertEquals("11", createdUser.id)
        assertEquals("Nguyen Van C", createdUser.name)
    }

    @Test
    fun updateUser_success_sendsPutMethodWithIdAndUpdatedBody() = runBlocking {
        val responseBody = """
            {
                "id": "1",
                "name": "Updated Name",
                "email": "updated@example.com",
                "phone": "0999999999",
                "avatar": ""
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(responseBody)
                .addHeader("Content-Type", "application/json")
        )

        val updated = apiService.updateUser(
            id = "1",
            user = User(name = "Updated Name", email = "updated@example.com", phone = "0999999999")
        )

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("PUT", recordedRequest.method)
        assertEquals("/users/1", recordedRequest.path)
        val body = recordedRequest.body.readUtf8()
        assertTrue(body.contains("Updated Name"))
        assertEquals("Updated Name", updated.name)
    }

    @Test
    fun deleteUser_success_sendsDeleteMethodWithId() = runBlocking {
        val responseBody = """
            {
                "id": "1",
                "name": "Mr. George Paucek",
                "email": "Alvah_Denesik@yahoo.com",
                "phone": "1-521-351-4091",
                "avatar": ""
            }
        """.trimIndent()

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(responseBody)
                .addHeader("Content-Type", "application/json")
        )

        val deletedUser = apiService.deleteUser("1")

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("DELETE", recordedRequest.method)
        assertEquals("/users/1", recordedRequest.path)
        assertEquals("1", deletedUser.id)
    }

    @Test
    fun serverError500_throwsHttpException() = runBlocking {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(500)
                .setBody("Internal Server Error")
        )

        try {
            apiService.getUsers()
            fail("Cần phải ném HttpException cho mã 500")
        } catch (e: HttpException) {
            assertEquals(500, e.code())
        }
    }

    @Test
    fun malformedJson_throwsException() = runBlocking {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("{ \"name\": \"Malformed, unclosed quote... ")
                .addHeader("Content-Type", "application/json")
        )

        try {
            apiService.getUsers()
            fail("Cần phải ném ngoại lệ cú pháp JSON")
        } catch (e: Exception) {
            assertTrue(
                "Ngoại lệ ném ra phải liên quan đến phân tích JSON",
                e is IllegalStateException || e is JsonSyntaxException || e is IOException
            )
        }
    }

    @Test
    fun socketDisconnect_throwsIOException() = runBlocking {
        mockWebServer.enqueue(
            MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)
        )

        try {
            apiService.getUsers()
            fail("Cần phải ném IOException khi bị ngắt kết nối")
        } catch (e: IOException) {
            assertNotNull(e)
        }
    }
}
