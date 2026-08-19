package com.trove.journal

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.trove.journal.ui.composer.JournalBlock
import com.trove.journal.ui.composer.RichTextHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextHelperTest {

    @Test
    fun testMarkdownToAnnotatedStringBold() {
        val markdown = "Hello **world**"
        val annotated = RichTextHelper.markdownToAnnotatedString(markdown)

        assertEquals("Hello world", annotated.text)
        assertEquals(1, annotated.spanStyles.size)
        val span = annotated.spanStyles[0]
        assertEquals(6, span.start)
        assertEquals(11, span.end)
        assertEquals(FontWeight.Bold, span.item.fontWeight)
    }

    @Test
    fun testMarkdownToAnnotatedStringItalic() {
        val markdown = "Hello *world*"
        val annotated = RichTextHelper.markdownToAnnotatedString(markdown)

        assertEquals("Hello world", annotated.text)
        assertEquals(1, annotated.spanStyles.size)
        val span = annotated.spanStyles[0]
        assertEquals(6, span.start)
        assertEquals(11, span.end)
        assertEquals(FontStyle.Italic, span.item.fontStyle)
    }

    @Test
    fun testMarkdownToAnnotatedStringBoldItalic() {
        val markdown = "Hello ***world***"
        val annotated = RichTextHelper.markdownToAnnotatedString(markdown)

        assertEquals("Hello world", annotated.text)
        assertTrue(annotated.spanStyles.any { it.start == 6 && it.end == 11 && it.item.fontWeight == FontWeight.Bold })
        assertTrue(annotated.spanStyles.any { it.start == 6 && it.end == 11 && it.item.fontStyle == FontStyle.Italic })
    }

    @Test
    fun testMarkdownToAnnotatedStringUnderline() {
        val markdown = "Hello <u>world</u>"
        val annotated = RichTextHelper.markdownToAnnotatedString(markdown)

        assertEquals("Hello world", annotated.text)
        assertEquals(1, annotated.spanStyles.size)
        val span = annotated.spanStyles[0]
        assertEquals(6, span.start)
        assertEquals(11, span.end)
        assertEquals(TextDecoration.Underline, span.item.textDecoration)
    }

    @Test
    fun testAnnotatedStringToMarkdownWithBulletAndBold() {
        // Text is: "•   ghhghiigjj"
        // "ghii" is at indices 7..11 in annotated.text
        val text = "•   ghhghiigjj"
        val spans = listOf(
            AnnotatedString.Range(SpanStyle(fontWeight = FontWeight.Bold), 7, 11)
        )
        val annotated = AnnotatedString(text, spans)

        val markdown = RichTextHelper.annotatedStringToMarkdown(annotated)
        assertEquals("- ghh**ghii**gjj", markdown)
    }

    @Test
    fun testAnnotatedStringToMarkdownWithCheckboxAndBold() {
        // Text is: "☐   Buy groceries today"
        // "groceries" is at indices 8..17
        val text = "☐   Buy groceries today"
        val spans = listOf(
            AnnotatedString.Range(SpanStyle(fontWeight = FontWeight.Bold), 8, 17)
        )
        val annotated = AnnotatedString(text, spans)

        val markdown = RichTextHelper.annotatedStringToMarkdown(annotated)
        assertEquals("- [ ] Buy **groceries** today", markdown)
    }

    @Test
    fun testAnnotatedStringToMarkdownWithQuoteAndItalic() {
        // Text is: "“Stay hungry, stay foolish”"
        // "foolish" is at indices 19..26
        val text = "“Stay hungry, stay foolish”"
        val spans = listOf(
            AnnotatedString.Range(SpanStyle(fontStyle = FontStyle.Italic), 19, 26)
        )
        val annotated = AnnotatedString(text, spans)

        val markdown = RichTextHelper.annotatedStringToMarkdown(annotated)
        assertEquals("> Stay hungry, stay *foolish*", markdown)
    }

    @Test
    fun testRoundtripMarkdownFormatting() {
        val originalMarkdown = "- Start with **bold** and *italic* and <u>underlined</u>"
        val annotated = RichTextHelper.markdownToAnnotatedString(originalMarkdown)
        val convertedMarkdown = RichTextHelper.annotatedStringToMarkdown(annotated)

        assertEquals(originalMarkdown, convertedMarkdown)
    }

    @Test
    fun testParseMarkdownToBlocks() {
        val md = """
            First text block

            ![Photo](media/uuid/image.jpg)

            Second text block with **bold**

            🎙️ [Voice Note (1:23)](audio/uuid/rec.m4a)
        """.trimIndent()

        val blocks = RichTextHelper.parseMarkdownToBlocks(md)
        assertEquals(4, blocks.size)
        assertTrue(blocks[0] is JournalBlock.Text)
        assertTrue(blocks[1] is JournalBlock.Image)
        assertEquals("media/uuid/image.jpg", (blocks[1] as JournalBlock.Image).relativePath)
        assertTrue(blocks[2] is JournalBlock.Text)
        assertTrue(blocks[3] is JournalBlock.Audio)
        assertEquals("audio/uuid/rec.m4a", (blocks[3] as JournalBlock.Audio).relativePath)
        assertEquals("1:23", (blocks[3] as JournalBlock.Audio).durationText)
    }
}
