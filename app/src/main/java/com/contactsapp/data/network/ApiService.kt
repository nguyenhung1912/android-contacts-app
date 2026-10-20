package com.contactsapp.data.network

import com.contactsapp.data.model.User
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Interface định nghĩa các API endpoints tương tác với MockAPI thông qua Retrofit.
 * Tất cả các hàm đều là suspend functions hỗ trợ Kotlin Coroutines.
 */
interface ApiService {

    /**
     * Lấy toàn bộ danh sách người dùng.
     */
    @GET("users")
    suspend fun getUsers(): List<User>

    /**
     * Lấy thông tin chi tiết người dùng theo ID (chuỗi hoặc số).
     */
    @GET("users/{id}")
    suspend fun getUser(@Path("id") id: String): User

    /**
     * Thêm một người dùng mới vào hệ thống.
     */
    @POST("users")
    suspend fun createUser(@Body user: User): User

    /**
     * Cập nhật thông tin người dùng theo ID.
     */
    @PUT("users/{id}")
    suspend fun updateUser(
        @Path("id") id: String,
        @Body user: User
    ): User

    /**
     * Xóa người dùng theo ID khỏi hệ thống.
     */
    @DELETE("users/{id}")
    suspend fun deleteUser(@Path("id") id: String): User
}
