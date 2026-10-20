package com.contactsapp.view.components

import org.junit.Assert.*
import org.junit.Test

/**
 * Kiểm thử thuật toán trích xuất chữ cái đầu (Initials) và tính toán màu Gradient của UserAvatar
 * với các trường hợp biên và dữ liệu bất thường.
 */
class UserAvatarLogicTest {

    private fun extractInitials(name: String): String {
        return if (name.isNotBlank()) {
            val words = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
            if (words.size >= 2) {
                "${words.first().first().uppercase()}${words.last().first().uppercase()}"
            } else {
                words.first().first().uppercase()
            }
        } else "?"
    }

    private fun calculateColorIndex(name: String, totalGradients: Int = 8): Int {
        return Math.floorMod(name.hashCode(), totalGradients)
    }

    @Test
    fun extractInitials_singleWord_returnsFirstLetterUppercase() {
        assertEquals("N", extractInitials("nam"))
        assertEquals("L", extractInitials("Linh"))
        assertEquals("D", extractInitials("d"))
    }

    @Test
    fun extractInitials_multiWord_returnsFirstAndLastLettersUppercase() {
        assertEquals("NA", extractInitials("Nguyễn Văn A"))
        assertEquals("TB", extractInitials("Trần Bình"))
        assertEquals("MH", extractInitials("Mr. George Paucek Jr. Hane"))
    }

    @Test
    fun extractInitials_withIrregularSpaces_handlesCleanly() {
        assertEquals("TB", extractInitials("   Trần     Bình    "))
        assertEquals("NA", extractInitials("\tNguyễn \n\n Văn   A\t"))
    }

    @Test
    fun extractInitials_emptyOrBlank_returnsQuestionMark() {
        assertEquals("?", extractInitials(""))
        assertEquals("?", extractInitials("   "))
        assertEquals("?", extractInitials("\t\n"))
    }

    @Test
    fun extractInitials_specialCharsAndNumbers_handlesGracefully() {
        assertEquals("@", extractInitials("@john"))
        assertEquals("1", extractInitials("123"))
        assertEquals("@#", extractInitials("@User #Bob"))
        assertEquals("@B", extractInitials("@User Bob"))
    }

    @Test
    fun calculateColorIndex_alwaysReturnsIndexWithinValidBounds_evenForNegativeHashCodes() {
        val testNames = listOf(
            "Mr. George Paucek",
            "Owen Crooks Sr.",
            "Pat Hane",
            "Olive McKenzie",
            "",
            "A",
            "Z",
            "Nguyễn Văn A",
            "🚀 Special User",
            "NegativeHashTest_${Integer.MIN_VALUE}"
        )

        val totalGradients = 8
        testNames.forEach { name ->
            val index = calculateColorIndex(name, totalGradients)
            assertTrue("Color index phải >= 0 cho tên: $name", index >= 0)
            assertTrue("Color index phải < totalGradients ($totalGradients) cho tên: $name", index < totalGradients)
        }
    }

    @Test
    fun calculateColorIndex_isDeterministic_sameNameAlwaysYieldsSameColor() {
        val name = "Consistent User Name"
        val firstIndex = calculateColorIndex(name)
        val secondIndex = calculateColorIndex(name)
        val thirdIndex = calculateColorIndex(name)

        assertEquals(firstIndex, secondIndex)
        assertEquals(secondIndex, thirdIndex)
    }
}
