package cn.konghaomin.neorss.util

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlBlocksTest {
    private val plain: (String) -> AnnotatedString = { raw ->
        AnnotatedString(raw.replace(Regex("<[^>]+>"), "").trim())
    }

    @Test
    fun parsesTextAndAbsoluteImage() {
        val blocks = HtmlBlocks.parse(
            "<p>Hello <b>world</b></p><img src=\"https://example.com/a.png\" alt=\"x\">",
            "https://example.com/feed.xml",
            plain,
        )
        assertEquals(2, blocks.size)
        assertTrue(blocks[0] is ContentBlock.Text)
        assertEquals("Hello world", (blocks[0] as ContentBlock.Text).content.text.trim())
        assertEquals(ContentBlock.Image("https://example.com/a.png"), blocks[1])
    }

    @Test
    fun resolvesRelativeImageAgainstBase() {
        val blocks = HtmlBlocks.parse("<img src=\"/img/pic.png\">", "https://blog.example.com/posts/1", plain)
        assertEquals(ContentBlock.Image("https://blog.example.com/img/pic.png"), blocks.single())
    }

    @Test
    fun stripsScriptsAndStyles() {
        val blocks = HtmlBlocks.parse(
            "<style>body{color:red}</style><script>alert(1)</script><p>safe text</p>",
            null,
            plain,
        )
        assertEquals(1, blocks.size)
        assertEquals("safe text", (blocks[0] as ContentBlock.Text).content.text.trim())
    }
}
