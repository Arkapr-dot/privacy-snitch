package com.privacysnitch.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyPolicyTest {
    @Test
    fun parsesHeadingsBulletsAndParagraphs() {
        assertEquals(
            listOf(
                PolicyBlock(PolicyBlockKind.TITLE, "Název"),
                PolicyBlock(PolicyBlockKind.HEADING, "Část"),
                PolicyBlock(PolicyBlockKind.BULLET, "Bod"),
                PolicyBlock(PolicyBlockKind.PARAGRAPH, "Text")
            ),
            parsePolicy("# Název\r\n\r\n## Část\n- Bod\n\nText\n")
        )
    }

    @Test
    fun shippedPolicyUsesOnlySupportedMarkdown() {
        val blocks = parsePolicy(File("src/main/res/raw/privacy_policy.md").readText())
        assertEquals(PolicyBlockKind.TITLE, blocks.first().kind)
        assertEquals(1, blocks.count { it.kind == PolicyBlockKind.TITLE })
        assertTrue(blocks.any { it.text.contains("https://github.com/Arkapr-dot/privacy-snitch/issues") })
        assertPlainPolicy("src/main/res/raw/privacy_policy.md")
    }
}

/** Links, emphasis, code and deeper headings would show up as raw characters in the app. */
internal fun assertPlainPolicy(path: String) = assertFalse(
    parsePolicy(File(path).readText()).any { Regex("""[*`\[\]]|^#|^\d+\. [^\d]""").containsMatchIn(it.text) }
)
