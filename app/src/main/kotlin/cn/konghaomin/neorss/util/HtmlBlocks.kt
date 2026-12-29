package cn.konghaomin.neorss.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import java.net.URI

sealed interface ContentBlock {
    data class Text(val content: AnnotatedString) : ContentBlock
    data class Image(val url: String) : ContentBlock
}

object HtmlBlocks {
    private val scriptStyle = Regex("(?is)<(script|style)[^>]*>.*?</\\1>")
    private val imgTag = Regex("(?is)<img\\b[^>]*>")
    private val srcAttr = Regex("(?is)src\\s*=\\s*([\"'])(.*?)\\1")

    fun parse(
        html: String,
        baseUrl: String?,
        toAnnotated: (String) -> AnnotatedString? = { runCatching { AnnotatedString.fromHtml(it) }.getOrNull() },
    ): List<ContentBlock> {
        val cleaned = scriptStyle.replace(html, "")
        val blocks = mutableListOf<ContentBlock>()
        var last = 0
        for (match in imgTag.findAll(cleaned)) {
            if (match.range.first > last) {
                appendText(blocks, cleaned.substring(last, match.range.first), toAnnotated)
            }
            val src = srcAttr.find(match.value)?.groupValues?.get(2)?.trim()
            if (!src.isNullOrBlank()) {
                blocks += ContentBlock.Image(resolveUrl(baseUrl, src))
            }
            last = match.range.last + 1
        }
        if (last < cleaned.length) {
            appendText(blocks, cleaned.substring(last), toAnnotated)
        }
        return blocks
    }

    private fun appendText(
        blocks: MutableList<ContentBlock>,
        fragment: String,
        toAnnotated: (String) -> AnnotatedString?,
    ) {
        if (fragment.isBlank()) return
        val annotated = toAnnotated(fragment) ?: return
        if (annotated.text.isBlank()) return
        blocks += ContentBlock.Text(annotated)
    }

    private fun resolveUrl(baseUrl: String?, raw: String): String {
        if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("data:")) return raw
        if (raw.startsWith("//")) return "https:$raw"
        if (baseUrl.isNullOrBlank()) return raw
        return runCatching { URI(baseUrl).resolve(raw).toString() }.getOrDefault(raw)
    }
}
