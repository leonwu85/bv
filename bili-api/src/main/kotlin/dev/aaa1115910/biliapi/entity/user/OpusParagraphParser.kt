package dev.aaa1115910.biliapi.entity.user

import dev.aaa1115910.biliapi.entity.BiliContentLink
import dev.aaa1115910.biliapi.http.entity.dynamic.OpusParagraph
import dev.aaa1115910.biliapi.http.entity.dynamic.OpusTextNode

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object OpusParagraphParser {
    fun parse(paragraphs: List<OpusParagraph>, depth: Int = 0): List<ArticleParagraph> {
        if (depth >= 16) return emptyList()
        return paragraphs.mapNotNull { para ->
            when (para.paraType) {
                1 -> { // TEXT
                    val nodes = para.text?.nodes?.mapNotNull { node ->
                        parseOpusTextNode(node)
                    } ?: emptyList()
                    if (nodes.isNotEmpty()) {
                        ArticleParagraph.TextParagraph(nodes = nodes)
                    } else null
                }
                4 -> {
                    val children = if (para.blockquote != null) parse(para.blockquote.children, depth + 1)
                        else para.text?.nodes?.mapNotNull(::parseOpusTextNode)?.takeIf { it.isNotEmpty() }
                            ?.let { listOf(ArticleParagraph.TextParagraph(nodes = it)) }.orEmpty()
                    children.takeIf { it.isNotEmpty() }?.let { ArticleParagraph.QuoteParagraph(it) }
                }
                2 -> { // PICTURES
                    val pictures = para.pic?.pics?.map { pic ->
                        ArticlePicture(
                            url = pic.url ?: "",
                            width = pic.width ?: 0,
                            height = pic.height ?: 0,
                            caption = pic.comment?.trim()?.takeIf { it.isNotEmpty() }
                        )
                    }?.filter { it.url.isNotBlank() } ?: emptyList()
                    if (pictures.isNotEmpty()) {
                        ArticleParagraph.PicturesParagraph(pictures = pictures)
                    } else null
                }
                3 -> { // LINE
                    val picture = para.line?.pic?.let { pic ->
                        ArticlePicture(
                            url = pic.url ?: "",
                            width = pic.width ?: 0,
                            height = pic.height ?: 0
                        )
                    }
                    ArticleParagraph.LineParagraph(picture = picture)
                }
                6 -> parseLinkCard(para.linkCard as? JsonObject)
                else -> null
            }
        }
    }

    private fun parseLinkCard(wrapper: JsonObject?): ArticleParagraph.LinkCard? {
        val card = wrapper?.get("card") as? JsonObject ?: return null
        fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val kind = card.text("type")?.removePrefix("LINK_CARD_TYPE_")?.lowercase()
        val body = kind?.let { card[it] as? JsonObject }
        val title = body?.text("title") ?: body?.text("text") ?: card.text("title") ?: return null
        return ArticleParagraph.LinkCard(title, body?.text("jump_url")?.let { if (it.startsWith("//")) "https:$it" else it })
    }

    private val colorPattern = Regex("""#([a-fA-F0-9]{6})""")
    private val variableColor = Regex("""var\(\s*--[\w-]+\s*,\s*(#[a-fA-F0-9]{6})\s*\)""")

    private fun parseColor(raw: JsonElement?): Int? {
        val value = (raw as? JsonPrimitive)?.contentOrNull?.trim() ?: return null
        val hex = variableColor.matchEntire(value)?.groupValues?.get(1) ?: value
        val rgb = colorPattern.matchEntire(hex)?.groupValues?.get(1) ?: return null
        return rgb.toInt(16) or 0xff000000.toInt()
    }

    private fun parseOpusTextNode(node: OpusTextNode): ArticleTextNode? {
        node.emote?.let {
            return ArticleTextNode(it.text ?: node.rawText, TextNodeType.Emoji, emojiUrl = it.iconUrl)
        }
        val link = node.link
        val rich = node.rich
        val word = node.word
        val rawUrl = (link?.link ?: rich?.jumpUrl)?.trim().orEmpty()
        val url = rawUrl.takeIf { it.isNotEmpty() && BiliContentLink.extractLink(it) == it }
            ?.let { if (it.startsWith("//")) "https:$it" else it }
            ?.takeIf { BiliContentLink.parse(it) != null || BiliContentLink.isShortLink(it) }
        val text = link?.showText?.takeIf { it.isNotBlank() }
            ?: rich?.text?.takeIf { it.isNotBlank() }
            ?: word?.words?.takeIf { it.isNotEmpty() }
            ?: node.rawText.ifBlank { rawUrl }
        if (text.isEmpty()) return null
        val style = link?.style ?: word?.style
        return ArticleTextNode(
            text = text,
            type = if (url != null) TextNodeType.Link else TextNodeType.Plain,
            linkUrl = url,
            isBold = style?.bold == true,
            isItalic = style?.italic == true,
            isStrikethrough = style?.strikethrough == true,
            fontSize = word?.fontSize?.coerceIn(10, 48) ?: when (style?.fontLevel ?: word?.fontLevel) {
                "small" -> 13
                "xxLarge" -> 24
                "regular" -> 16
                else -> null
            },
            color = parseColor(word?.color),
            darkColor = parseColor(word?.darkColor)
        )
    }
}
