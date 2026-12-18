package io.github.prateekthakur272.xenora.presentation.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvatarPlaceholderTest {
    private val rocket = String(Character.toChars(0x1F680))

    @Test fun initialsUseTheFirstAndLastWord() {
        assertEquals("PT", avatarInitials("Prateek Thakur"))
        assertEquals("AD", avatarInitials("Abhishek Dinkar"))
        assertEquals("MI", avatarInitials("Meera Kumari Iyer"))
        assertEquals("A", avatarInitials("Aarav"))
        assertEquals("A", avatarInitials("  aarav  "))
    }

    @Test fun oddNamesStillGiveSomethingSensible() {
        assertEquals("?", avatarInitials(""))
        assertEquals("?", avatarInitials("   "))
        assertEquals("J", avatarInitials("@john"))            // leading punctuation is skipped
        assertEquals(rocket + "L", avatarInitials("$rocket Launch")) // an emoji counts as a letter and is kept whole
        assertEquals("1T", avatarInitials("1st Team"))        // so do digits
    }

    @Test fun theSameNameAlwaysGetsTheSameColour() {
        assertEquals(avatarColorIndex("Aarav Sharma", 7), avatarColorIndex("  aarav sharma ", 7))
        assertTrue(avatarColorIndex("Anyone", 7) in 0 until 7)
    }

    @Test fun differentNamesSpreadAcrossTheColours() {
        val used = listOf("Aarav", "Meera", "Rohan", "Ishaan", "Victoria", "Eliza", "Albert", "Kristin", "Harshita", "Anchal", "Ajay", "Abhishek")
            .map { avatarColorIndex(it, 7) }.toSet()
        assertTrue("expected several colours, got $used", used.size >= 4)
        assertNotEquals(1, used.size)
    }
}
