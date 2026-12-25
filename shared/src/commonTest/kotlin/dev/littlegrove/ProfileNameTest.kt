package dev.littlegrove

import kotlin.test.*

class ProfileNameTest {
    @Test fun nicknameLimitPreservesTheLastWholeCharacter() {
        val prefix = "AlexandriaGrove"
        for (last in listOf("😀", "e\u0301", "É", "א", "林")) {
            val name = nicknameInput(prefix + last + "x")
            assertEquals(prefix + last, name)
            assertEquals(name, name.encodeToByteArray().decodeToString())
            assertEquals(name, nicknameInput(name))
        }
        assertEquals("Mia", nicknameInput("Miaa" + "\u0301".repeat(500)))
    }

    @Test fun namesKeepSpacesAndRejectBrokenTextBeforeItEntersTheProfile() {
        assertEquals("Ana María", nicknameInput("Ana \nMaría\t"))
        assertEquals("Jo", nicknameInput("\uD83DJ\uDE00\u0000\u2028o\u2029\uFFFE\uFFFF"))
        assertEquals("Max 🦊", nicknameInput("Max 🦊"))
        assertTrue(nicknameInput("\r\n\u0000").isBlank())
    }
}
