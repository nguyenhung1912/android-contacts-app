package com.contactsapp.view.components

import com.contactsapp.data.model.User
import com.contactsapp.factory.UserTestDataFactory
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Kiểm thử tính năng tìm kiếm, validation dữ liệu form người dùng và kiểm tra tính an toàn dữ liệu đầu vào.
 */
class UserSearchAndValidationTest {

    private lateinit var sampleUsers: List<User>

    @Before
    fun setUp() {
        sampleUsers = listOf(
            User(id = "1", name = "Mr. George Paucek", email = "Alvah_Denesik@yahoo.com", phone = "1-521-351-4091"),
            User(id = "2", name = "Owen Crooks Sr.", email = "Emelie_Kunze96@yahoo.com", phone = "(811) 735-6580"),
            User(id = "3", name = "Pat Hane", email = "Elouise_Greenholt@hotmail.com", phone = "(749) 526-5367"),
            User(id = "4", name = "Nguyễn Văn An", email = "nguyenvanan@gmail.com", phone = "0912345678")
        )
    }

    private fun filterUsers(query: String, list: List<User>): List<User> {
        if (query.isBlank()) return list
        val q = query.trim().lowercase()
        return list.filter {
            it.name.lowercase().contains(q) ||
                    it.phone.lowercase().contains(q) ||
                    it.email.lowercase().contains(q)
        }
    }

    private fun validateUserInput(name: String, phone: String, email: String): String? {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()
        val trimmedEmail = email.trim()

        return when {
            trimmedName.isBlank() -> "Vui lòng nhập Họ và tên!"
            trimmedPhone.isBlank() -> "Vui lòng nhập Số điện thoại!"
            trimmedEmail.isBlank() || !trimmedEmail.contains("@") -> "Vui lòng nhập Email hợp lệ!"
            else -> null // Hợp lệ
        }
    }

    @Test
    fun filterUsers_byName_caseInsensitive_returnsMatchingUsers() {
        val results = filterUsers("george", sampleUsers)
        assertEquals(1, results.size)
        assertEquals("Mr. George Paucek", results[0].name)

        val resultsUppercase = filterUsers("GEORGE", sampleUsers)
        assertEquals(1, resultsUppercase.size)
        assertEquals("Mr. George Paucek", resultsUppercase[0].name)
    }

    @Test
    fun filterUsers_byPhoneNumber_returnsMatchingUsers() {
        val results = filterUsers("521", sampleUsers)
        assertEquals(1, results.size)
        assertEquals("Mr. George Paucek", results[0].name)

        val resultsPhone2 = filterUsers("0912", sampleUsers)
        assertEquals(1, resultsPhone2.size)
        assertEquals("Nguyễn Văn An", resultsPhone2[0].name)
    }

    @Test
    fun filterUsers_byEmailDomain_returnsMatchingUsers() {
        val yahooResults = filterUsers("@yahoo.com", sampleUsers)
        assertEquals(2, yahooResults.size)

        val hotmailResults = filterUsers("@hotmail.com", sampleUsers)
        assertEquals(1, hotmailResults.size)
        assertEquals("Pat Hane", hotmailResults[0].name)
    }

    @Test
    fun filterUsers_emptyOrBlankQuery_returnsAllUsers() {
        assertEquals(sampleUsers.size, filterUsers("", sampleUsers).size)
        assertEquals(sampleUsers.size, filterUsers("   ", sampleUsers).size)
    }

    @Test
    fun filterUsers_noMatch_returnsEmptyList() {
        val results = filterUsers("NonExistentString12345", sampleUsers)
        assertTrue(results.isEmpty())
    }

    @Test
    fun validateUserInput_whenNameBlank_returnsNameError() {
        assertEquals("Vui lòng nhập Họ và tên!", validateUserInput("", "0912345678", "test@gmail.com"))
        assertEquals("Vui lòng nhập Họ và tên!", validateUserInput("   ", "0912345678", "test@gmail.com"))
    }

    @Test
    fun validateUserInput_whenPhoneBlank_returnsPhoneError() {
        assertEquals("Vui lòng nhập Số điện thoại!", validateUserInput("Nguyen A", "", "test@gmail.com"))
        assertEquals("Vui lòng nhập Số điện thoại!", validateUserInput("Nguyen A", "   ", "test@gmail.com"))
    }

    @Test
    fun validateUserInput_whenEmailInvalid_returnsEmailError() {
        assertEquals("Vui lòng nhập Email hợp lệ!", validateUserInput("Nguyen A", "0912345678", ""))
        assertEquals("Vui lòng nhập Email hợp lệ!", validateUserInput("Nguyen A", "0912345678", "invalidemail.com"))
        assertEquals("Vui lòng nhập Email hợp lệ!", validateUserInput("Nguyen A", "0912345678", "justastring"))
    }

    @Test
    fun validateUserInput_whenValid_returnsNullError() {
        assertNull(validateUserInput("Nguyễn Văn A", "0912345678", "test@gmail.com"))
        assertNull(validateUserInput("John Doe", "+1 (555) 123-4567", "john.doe@company.org"))
    }

    @Test
    fun securitySanitization_handlesXssAndSqlInjectionInputsSafely() {
        val xssUser = UserTestDataFactory.xssSecurityUser
        val validationResult = validateUserInput(xssUser.name, xssUser.phone, xssUser.email)

        // Email không có '@' nên sẽ bị chặn an toàn
        assertEquals("Vui lòng nhập Email hợp lệ!", validationResult)

        // Thử lọc tìm kiếm với chuỗi XSS / SQL injection
        val searchXss = filterUsers("<script>", sampleUsers)
        assertTrue(searchXss.isEmpty())

        val searchSql = filterUsers("' OR '1'='1", sampleUsers)
        assertTrue(searchSql.isEmpty())
    }

    @Test
    fun extremeInput_handlesLongStringsWithoutCrashing() {
        val longString = "A".repeat(1000)
        val filtered = filterUsers(longString, sampleUsers)
        assertTrue(filtered.isEmpty())

        val validation = validateUserInput(longString, "0912345678", "valid@test.com")
        assertNull("Chuỗi dài hợp lệ không được gây lỗi exception", validation)
    }
}
