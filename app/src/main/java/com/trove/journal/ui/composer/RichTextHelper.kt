package com.trove.journal.ui.composer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.trove.journal.ui.theme.ExtendedTroveColors

import java.util.UUID

sealed class JournalBlock(open val id: String) {
    data class Text(
        override val id: String = UUID.randomUUID().toString(),
        var content: TextFieldValue = TextFieldValue("")
    ) : JournalBlock(id)

    data class Image(
        override val id: String = UUID.randomUUID().toString(),
        val relativePath: String,
        var widthFraction: Float = 1.0f
    ) : JournalBlock(id)

    data class Audio(
        override val id: String = UUID.randomUUID().toString(),
        val relativePath: String,
        val durationText: String = "0:00"
    ) : JournalBlock(id)
}

enum class RichFormatType {
    BOLD,
    ITALIC,
    UNDERLINE,
    QUOTE,
    BULLET,
    NUMBERED,
    CHECKBOX
}

object RichTextHelper {

    data class CheckboxLine(val checked: Boolean, val content: String)

    val BOLD_STYLE = SpanStyle(fontWeight = FontWeight.Bold)
    val ITALIC_STYLE = SpanStyle(fontStyle = FontStyle.Italic)
    val UNDERLINE_STYLE = SpanStyle(textDecoration = TextDecoration.Underline)
    val QUOTE_STYLE = SpanStyle(fontStyle = FontStyle.Italic)

    const val CHECKBOX_UNCHECKED = "☐   "
    const val CHECKBOX_CHECKED = "☑   "
    const val BULLET_PREFIX = "•   "

    /**
     * Converts raw markdown string (from storage/disk) into a clean WYSIWYG AnnotatedString.
     */
    fun markdownToAnnotatedString(markdown: String): AnnotatedString {
        if (markdown.isEmpty()) return AnnotatedString("")

        val lines = markdown.split("\n")
        return buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                val trimmed = line.trimStart()
                when {
                    trimmed.startsWith("> ") -> {
                        val content = trimmed.removePrefix("> ")
                        val start = length
                        append("“")
                        parseInlineMarkdown(content, this)
                        append("”")
                        addStyle(QUOTE_STYLE, start, length)
                    }
                    trimmed.startsWith("- [ ] ") -> {
                        append(CHECKBOX_UNCHECKED)
                        parseInlineMarkdown(trimmed.removePrefix("- [ ] "), this)
                    }
                    trimmed.startsWith("☐   ") || trimmed.startsWith("☐ ") -> {
                        append(CHECKBOX_UNCHECKED)
                        val content = if (trimmed.startsWith("☐   ")) trimmed.removePrefix("☐   ") else trimmed.removePrefix("☐ ")
                        parseInlineMarkdown(content, this)
                    }
                    trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") -> {
                        append(CHECKBOX_CHECKED)
                        val content = trimmed.removePrefix("- [x] ").removePrefix("- [X] ")
                        parseInlineMarkdown(content, this)
                    }
                    trimmed.startsWith("☑   ") || trimmed.startsWith("☑ ") -> {
                        append(CHECKBOX_CHECKED)
                        val content = if (trimmed.startsWith("☑   ")) trimmed.removePrefix("☑   ") else trimmed.removePrefix("☑ ")
                        parseInlineMarkdown(content, this)
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ") -> {
                        append(BULLET_PREFIX)
                        parseInlineMarkdown(trimmed.substring(2), this)
                    }
                    trimmed.startsWith(BULLET_PREFIX) -> {
                        append(BULLET_PREFIX)
                        parseInlineMarkdown(trimmed.removePrefix(BULLET_PREFIX), this)
                    }
                    trimmed.startsWith("• ") -> {
                        append(BULLET_PREFIX)
                        parseInlineMarkdown(trimmed.removePrefix("• "), this)
                    }
                    else -> {
                        parseInlineMarkdown(line, this)
                    }
                }
                if (index < lines.size - 1) {
                    append("\n")
                }
            }
        }
    }

    fun parseInlineMarkdown(text: String, builder: AnnotatedString.Builder) {
        var cursor = 0
        while (cursor < text.length) {
            when {
                // Bold + Italic: ***text***
                text.startsWith("***", cursor) -> {
                    val end = text.indexOf("***", cursor + 3)
                    if (end != -1) {
                        val start = builder.length
                        val inner = text.substring(cursor + 3, end)
                        parseInlineMarkdown(inner, builder)
                        builder.addStyle(BOLD_STYLE, start, builder.length)
                        builder.addStyle(ITALIC_STYLE, start, builder.length)
                        cursor = end + 3
                    } else {
                        builder.append(text[cursor])
                        cursor++
                    }
                }
                // Bold + Italic: ___text___
                text.startsWith("___", cursor) -> {
                    val end = text.indexOf("___", cursor + 3)
                    if (end != -1) {
                        val start = builder.length
                        val inner = text.substring(cursor + 3, end)
                        parseInlineMarkdown(inner, builder)
                        builder.addStyle(BOLD_STYLE, start, builder.length)
                        builder.addStyle(ITALIC_STYLE, start, builder.length)
                        cursor = end + 3
                    } else {
                        builder.append(text[cursor])
                        cursor++
                    }
                }
                // Bold: **text**
                text.startsWith("**", cursor) -> {
                    val end = text.indexOf("**", cursor + 2)
                    if (end != -1) {
                        val start = builder.length
                        val inner = text.substring(cursor + 2, end)
                        parseInlineMarkdown(inner, builder)
                        builder.addStyle(BOLD_STYLE, start, builder.length)
                        cursor = end + 2
                    } else {
                        builder.append(text[cursor])
                        cursor++
                    }
                }
                // Bold: __text__
                text.startsWith("__", cursor) -> {
                    val end = text.indexOf("__", cursor + 2)
                    if (end != -1) {
                        val start = builder.length
                        val inner = text.substring(cursor + 2, end)
                        parseInlineMarkdown(inner, builder)
                        builder.addStyle(BOLD_STYLE, start, builder.length)
                        cursor = end + 2
                    } else {
                        builder.append(text[cursor])
                        cursor++
                    }
                }
                // Underline: <u>text</u>
                text.startsWith("<u>", cursor, ignoreCase = true) -> {
                    val end = text.indexOf("</u>", cursor + 3, ignoreCase = true)
                    if (end != -1) {
                        val start = builder.length
                        val inner = text.substring(cursor + 3, end)
                        parseInlineMarkdown(inner, builder)
                        builder.addStyle(UNDERLINE_STYLE, start, builder.length)
                        cursor = end + 4
                    } else {
                        builder.append(text[cursor])
                        cursor++
                    }
                }
                // Italic: *text* (single asterisk, not followed by *)
                text.startsWith("*", cursor) && (cursor + 1 < text.length && text[cursor + 1] != '*') -> {
                    val end = text.indexOf("*", cursor + 1)
                    if (end != -1 && (end + 1 >= text.length || text[end + 1] != '*')) {
                        val start = builder.length
                        val inner = text.substring(cursor + 1, end)
                        parseInlineMarkdown(inner, builder)
                        builder.addStyle(ITALIC_STYLE, start, builder.length)
                        cursor = end + 1
                    } else {
                        builder.append(text[cursor])
                        cursor++
                    }
                }
                // Italic: _text_ (single underscore, not followed by _)
                text.startsWith("_", cursor) && (cursor + 1 < text.length && text[cursor + 1] != '_') -> {
                    val end = text.indexOf("_", cursor + 1)
                    if (end != -1 && (end + 1 >= text.length || text[end + 1] != '_')) {
                        val start = builder.length
                        val inner = text.substring(cursor + 1, end)
                        parseInlineMarkdown(inner, builder)
                        builder.addStyle(ITALIC_STYLE, start, builder.length)
                        cursor = end + 1
                    } else {
                        builder.append(text[cursor])
                        cursor++
                    }
                }
                else -> {
                    builder.append(text[cursor])
                    cursor++
                }
            }
        }
    }

    /**
     * Converts a WYSIWYG AnnotatedString back into standard portable Markdown for storage and export.
     */
    fun annotatedStringToMarkdown(annotated: AnnotatedString): String {
        val rawText = annotated.text
        if (rawText.isEmpty()) return ""

        val lines = rawText.split("\n")
        val resultLines = mutableListOf<String>()
        var lineStartOffset = 0

        for (line in lines) {
            var processedLine = line
            var prefix = ""
            var prefixOffsetInLine = 0

            when {
                processedLine.startsWith(CHECKBOX_UNCHECKED) -> {
                    prefix = "- [ ] "
                    prefixOffsetInLine = CHECKBOX_UNCHECKED.length
                    processedLine = processedLine.removePrefix(CHECKBOX_UNCHECKED)
                }
                processedLine.startsWith("☐ ") -> {
                    prefix = "- [ ] "
                    prefixOffsetInLine = "☐ ".length
                    processedLine = processedLine.removePrefix("☐ ")
                }
                processedLine.startsWith(CHECKBOX_CHECKED) -> {
                    prefix = "- [x] "
                    prefixOffsetInLine = CHECKBOX_CHECKED.length
                    processedLine = processedLine.removePrefix(CHECKBOX_CHECKED)
                }
                processedLine.startsWith("☑ ") -> {
                    prefix = "- [x] "
                    prefixOffsetInLine = "☑ ".length
                    processedLine = processedLine.removePrefix("☑ ")
                }
                processedLine.startsWith(BULLET_PREFIX) -> {
                    prefix = "- "
                    prefixOffsetInLine = BULLET_PREFIX.length
                    processedLine = processedLine.removePrefix(BULLET_PREFIX)
                }
                processedLine.startsWith("• ") -> {
                    prefix = "- "
                    prefixOffsetInLine = "• ".length
                    processedLine = processedLine.removePrefix("• ")
                }
                processedLine.startsWith("“") && processedLine.endsWith("”") && processedLine.length >= 2 -> {
                    prefix = "> "
                    prefixOffsetInLine = 1
                    processedLine = processedLine.substring(1, processedLine.length - 1)
                }
            }

            val formattedLine = buildInlineMarkdown(processedLine, lineStartOffset + prefixOffsetInLine, annotated.spanStyles)
            resultLines.add(prefix + formattedLine)

            lineStartOffset += line.length + 1
        }

        return resultLines.joinToString("\n")
    }

    private fun buildInlineMarkdown(
        line: String,
        lineStartOffset: Int,
        allSpans: List<AnnotatedString.Range<SpanStyle>>
    ): String {
        if (line.isEmpty()) return ""

        val lineLen = line.length
        val isBold = BooleanArray(lineLen)
        val isItalic = BooleanArray(lineLen)
        val isUnderline = BooleanArray(lineLen)

        for (span in allSpans) {
            val s = maxOf(0, span.start - lineStartOffset)
            val e = minOf(lineLen, span.end - lineStartOffset)
            if (s < e) {
                for (i in s until e) {
                    val weight = span.item.fontWeight
                    if (weight == FontWeight.Bold || weight == FontWeight.W700 || weight == FontWeight.SemiBold || (weight != null && weight.weight >= FontWeight.SemiBold.weight)) {
                        isBold[i] = true
                    }
                    if (span.item.fontStyle == FontStyle.Italic) isItalic[i] = true
                    if (span.item.textDecoration == TextDecoration.Underline) isUnderline[i] = true
                }
            }
        }

        val sb = StringBuilder()
        var i = 0
        while (i < lineLen) {
            val b = isBold[i]
            val it = isItalic[i]
            val u = isUnderline[i]

            var j = i + 1
            while (j < lineLen && isBold[j] == b && isItalic[j] == it && isUnderline[j] == u) {
                j++
            }

            val segment = line.substring(i, j)
            var formatted = segment

            if (segment.isNotBlank() && (b || it || u)) {
                val leadingSpaces = segment.takeWhile { it.isWhitespace() }
                val trailingSpaces = segment.takeLastWhile { it.isWhitespace() }
                var core = segment.substring(leadingSpaces.length, segment.length - trailingSpaces.length)

                if (u && core.isNotEmpty()) core = "<u>$core</u>"
                if (it && core.isNotEmpty()) core = "*$core*"
                if (b && core.isNotEmpty()) core = "**$core**"

                formatted = "$leadingSpaces$core$trailingSpaces"
            }

            sb.append(formatted)
            i = j
        }

        return sb.toString()
    }

    /**
     * Toggles a rich format (BOLD, ITALIC, UNDERLINE, QUOTE, BULLET, NUMBERED, CHECKBOX) on current selection.
     */
    fun toggleFormat(
        current: TextFieldValue,
        format: RichFormatType,
        colors: ExtendedTroveColors
    ): TextFieldValue {
        val text = current.text
        val selection = current.selection

        when (format) {
            RichFormatType.BULLET -> {
                val lineStart = text.lastIndexOf('\n', (selection.start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
                val currentLine = text.substring(lineStart)
                val newText: String
                val delta: Int

                when {
                    currentLine.startsWith(BULLET_PREFIX) -> {
                        newText = text.substring(0, lineStart) + currentLine.removePrefix(BULLET_PREFIX)
                        delta = -BULLET_PREFIX.length
                    }
                    currentLine.startsWith("• ") -> {
                        newText = text.substring(0, lineStart) + currentLine.removePrefix("• ")
                        delta = -2
                    }
                    currentLine.startsWith(CHECKBOX_UNCHECKED) -> {
                        newText = text.substring(0, lineStart) + BULLET_PREFIX + currentLine.removePrefix(CHECKBOX_UNCHECKED)
                        delta = 0
                    }
                    currentLine.startsWith(CHECKBOX_CHECKED) -> {
                        newText = text.substring(0, lineStart) + BULLET_PREFIX + currentLine.removePrefix(CHECKBOX_CHECKED)
                        delta = 0
                    }
                    Regex("^\\d+\\.\\s+").containsMatchIn(currentLine) -> {
                        val match = Regex("^\\d+\\.\\s+").find(currentLine)!!
                        newText = text.substring(0, lineStart) + BULLET_PREFIX + currentLine.substring(match.range.last + 1)
                        delta = BULLET_PREFIX.length - match.value.length
                    }
                    else -> {
                        newText = text.substring(0, lineStart) + BULLET_PREFIX + currentLine
                        delta = BULLET_PREFIX.length
                    }
                }

                return current.copy(
                    annotatedString = AnnotatedString(newText, current.annotatedString.spanStyles),
                    selection = TextRange((selection.start + delta).coerceIn(0, newText.length))
                )
            }

            RichFormatType.NUMBERED -> {
                val lineStart = text.lastIndexOf('\n', (selection.start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
                val currentLine = text.substring(lineStart)

                var itemNum = 1
                if (lineStart > 0) {
                    val prevText = text.substring(0, lineStart - 1)
                    val prevLineStart = prevText.lastIndexOf('\n').let { if (it == -1) 0 else it + 1 }
                    val prevLine = prevText.substring(prevLineStart)
                    val match = Regex("^(\\d+)\\.\\s+").find(prevLine)
                    if (match != null) {
                        itemNum = (match.groupValues[1].toIntOrNull() ?: 0) + 1
                    }
                }

                val numPrefix = "$itemNum. "
                val newText: String
                val delta: Int

                when {
                    Regex("^\\d+\\.\\s+").containsMatchIn(currentLine) -> {
                        val match = Regex("^\\d+\\.\\s+").find(currentLine)!!
                        newText = text.substring(0, lineStart) + currentLine.substring(match.range.last + 1)
                        delta = -match.value.length
                    }
                    currentLine.startsWith(BULLET_PREFIX) -> {
                        newText = text.substring(0, lineStart) + numPrefix + currentLine.removePrefix(BULLET_PREFIX)
                        delta = numPrefix.length - BULLET_PREFIX.length
                    }
                    currentLine.startsWith(CHECKBOX_UNCHECKED) -> {
                        newText = text.substring(0, lineStart) + numPrefix + currentLine.removePrefix(CHECKBOX_UNCHECKED)
                        delta = numPrefix.length - CHECKBOX_UNCHECKED.length
                    }
                    else -> {
                        newText = text.substring(0, lineStart) + numPrefix + currentLine
                        delta = numPrefix.length
                    }
                }

                return current.copy(
                    annotatedString = AnnotatedString(newText, current.annotatedString.spanStyles),
                    selection = TextRange((selection.start + delta).coerceIn(0, newText.length))
                )
            }

            RichFormatType.CHECKBOX -> {
                val lineStart = text.lastIndexOf('\n', (selection.start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
                val currentLine = text.substring(lineStart)
                val newText: String
                val delta: Int

                when {
                    currentLine.startsWith(CHECKBOX_UNCHECKED) -> {
                        // Toggle to checked
                        newText = text.substring(0, lineStart) + CHECKBOX_CHECKED + currentLine.removePrefix(CHECKBOX_UNCHECKED)
                        delta = 0
                    }
                    currentLine.startsWith(CHECKBOX_CHECKED) -> {
                        // Remove checkbox
                        newText = text.substring(0, lineStart) + currentLine.removePrefix(CHECKBOX_CHECKED)
                        delta = -CHECKBOX_CHECKED.length
                    }
                    currentLine.startsWith(BULLET_PREFIX) -> {
                        newText = text.substring(0, lineStart) + CHECKBOX_UNCHECKED + currentLine.removePrefix(BULLET_PREFIX)
                        delta = CHECKBOX_UNCHECKED.length - BULLET_PREFIX.length
                    }
                    Regex("^\\d+\\.\\s+").containsMatchIn(currentLine) -> {
                        val match = Regex("^\\d+\\.\\s+").find(currentLine)!!
                        newText = text.substring(0, lineStart) + CHECKBOX_UNCHECKED + currentLine.substring(match.range.last + 1)
                        delta = CHECKBOX_UNCHECKED.length - match.value.length
                    }
                    else -> {
                        newText = text.substring(0, lineStart) + CHECKBOX_UNCHECKED + currentLine
                        delta = CHECKBOX_UNCHECKED.length
                    }
                }

                return current.copy(
                    annotatedString = AnnotatedString(newText, current.annotatedString.spanStyles),
                    selection = TextRange((selection.start + delta).coerceIn(0, newText.length))
                )
            }

            RichFormatType.QUOTE -> {
                val lineStart = text.lastIndexOf('\n', (selection.start - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
                val lineEnd = text.indexOf('\n', selection.end).let { if (it == -1) text.length else it }
                val currentLine = text.substring(lineStart, lineEnd)

                val newText: String
                val newSpans = current.annotatedString.spanStyles.toMutableList()

                if (currentLine.startsWith("“") && currentLine.endsWith("”") && currentLine.length >= 2) {
                    val unquoted = currentLine.substring(1, currentLine.length - 1)
                    newText = text.substring(0, lineStart) + unquoted + text.substring(lineEnd)
                    newSpans.removeAll { it.start >= lineStart && it.end <= lineEnd && it.item == QUOTE_STYLE }
                } else {
                    val quoted = "“$currentLine”"
                    newText = text.substring(0, lineStart) + quoted + text.substring(lineEnd)
                    newSpans.add(AnnotatedString.Range(QUOTE_STYLE, lineStart, lineStart + quoted.length))
                }

                return current.copy(
                    annotatedString = AnnotatedString(newText, newSpans),
                    selection = TextRange((selection.start + 1).coerceIn(0, newText.length))
                )
            }

            RichFormatType.BOLD, RichFormatType.ITALIC, RichFormatType.UNDERLINE -> {
                val targetStyle = when (format) {
                    RichFormatType.BOLD -> BOLD_STYLE
                    RichFormatType.ITALIC -> ITALIC_STYLE
                    RichFormatType.UNDERLINE -> UNDERLINE_STYLE
                    else -> BOLD_STYLE
                }

                val start = selection.min
                val end = selection.max
                val existingSpans = current.annotatedString.spanStyles.toMutableList()

                if (start < end) {
                    val alreadyApplied = existingSpans.any {
                        it.start <= start && it.end >= end && (
                                (format == RichFormatType.BOLD && it.item.fontWeight == FontWeight.Bold) ||
                                (format == RichFormatType.ITALIC && it.item.fontStyle == FontStyle.Italic) ||
                                (format == RichFormatType.UNDERLINE && it.item.textDecoration == TextDecoration.Underline)
                        )
                    }

                    if (alreadyApplied) {
                        existingSpans.removeAll {
                            it.start >= start && it.end <= end && (
                                    (format == RichFormatType.BOLD && it.item.fontWeight == FontWeight.Bold) ||
                                    (format == RichFormatType.ITALIC && it.item.fontStyle == FontStyle.Italic) ||
                                    (format == RichFormatType.UNDERLINE && it.item.textDecoration == TextDecoration.Underline)
                            )
                        }
                    } else {
                        existingSpans.add(AnnotatedString.Range(targetStyle, start, end))
                    }
                }
                return current.copy(annotatedString = AnnotatedString(text, existingSpans))
            }
        }
    }

    /**
     * Detects a checkbox line and returns its checked state and content, or null if the line is not a checkbox.
     */
    fun parseCheckboxLine(line: String): CheckboxLine? {
        val trimmed = line.trimStart()
        return when {
            trimmed.startsWith("- [ ] ") -> CheckboxLine(false, trimmed.removePrefix("- [ ] "))
            trimmed.startsWith("☐   ") -> CheckboxLine(false, trimmed.removePrefix("☐   "))
            trimmed.startsWith("☐ ") -> CheckboxLine(false, trimmed.removePrefix("☐ "))
            trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") ->
                CheckboxLine(true, trimmed.removePrefix("- [x] ").removePrefix("- [X] "))
            trimmed.startsWith("☑   ") -> CheckboxLine(true, trimmed.removePrefix("☑   "))
            trimmed.startsWith("☑ ") -> CheckboxLine(true, trimmed.removePrefix("☑ "))
            else -> null
        }
    }

    /**
     * Toggles checkbox on/off for the line at the specified character offset.
     */
    fun toggleCheckboxAt(current: TextFieldValue, charOffset: Int): TextFieldValue? {
        val text = current.text
        if (text.isEmpty()) return null

        val clamped = charOffset.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (clamped - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
        val currentLine = text.substring(lineStart)

        return when {
            currentLine.startsWith(CHECKBOX_UNCHECKED) -> {
                val newText = text.substring(0, lineStart) + CHECKBOX_CHECKED + currentLine.removePrefix(CHECKBOX_UNCHECKED)
                current.copy(annotatedString = AnnotatedString(newText, current.annotatedString.spanStyles))
            }
            currentLine.startsWith("☐ ") -> {
                val newText = text.substring(0, lineStart) + CHECKBOX_CHECKED + currentLine.removePrefix("☐ ")
                current.copy(annotatedString = AnnotatedString(newText, current.annotatedString.spanStyles))
            }
            currentLine.startsWith(CHECKBOX_CHECKED) -> {
                val newText = text.substring(0, lineStart) + CHECKBOX_UNCHECKED + currentLine.removePrefix(CHECKBOX_CHECKED)
                current.copy(annotatedString = AnnotatedString(newText, current.annotatedString.spanStyles))
            }
            currentLine.startsWith("☑ ") -> {
                val newText = text.substring(0, lineStart) + CHECKBOX_UNCHECKED + currentLine.removePrefix("☑ ")
                current.copy(annotatedString = AnnotatedString(newText, current.annotatedString.spanStyles))
            }
            else -> null
        }
    }

    /**
     * Preserves spans cleanly across keystroke edits and automatically continues numbered points, bullets, and checkboxes on Enter.
     */
    fun onKeystrokeChange(
        oldValue: TextFieldValue,
        newValue: TextFieldValue,
        activeBold: Boolean,
        activeItalic: Boolean,
        activeUnderline: Boolean
    ): TextFieldValue {
        val oldText = oldValue.text
        val newText = newValue.text
        val editStart = oldValue.selection.min
        val editEnd = oldValue.selection.max

        // Check if user pressed Enter / Return
        if (newText.length > oldText.length) {
            val insertedLen = newText.length - (oldText.length - (editEnd - editStart))
            if (insertedLen > 0 && editStart + insertedLen <= newText.length) {
                val insertedSub = newText.substring(editStart, editStart + insertedLen)
                if (insertedSub.contains("\n")) {
                    val lineStart = oldText.lastIndexOf('\n', (editStart - 1).coerceAtLeast(0)).let { if (it == -1) 0 else it + 1 }
                    val lineBeforeCursor = oldText.substring(lineStart, editStart)

                    // 1. Check for empty items to exit list mode on Enter
                    val trimmed = lineBeforeCursor.trim()
                    if (trimmed == "•" || trimmed == "☐" || trimmed == "☑") {
                        val updatedText = oldText.substring(0, lineStart) + oldText.substring(editEnd)
                        return TextFieldValue(
                            annotatedString = AnnotatedString(updatedText, oldValue.annotatedString.spanStyles),
                            selection = TextRange(lineStart)
                        )
                    }
                    if (Regex("^(\\d+)\\.\\s*$").matches(lineBeforeCursor)) {
                        val updatedText = oldText.substring(0, lineStart) + oldText.substring(editEnd)
                        return TextFieldValue(
                            annotatedString = AnnotatedString(updatedText, oldValue.annotatedString.spanStyles),
                            selection = TextRange(lineStart)
                        )
                    }

                    // 2. Numbered List Auto-Continuation (1. -> 2. -> 3.)
                    val numMatch = Regex("^(\\d+)\\.\\s+").find(lineBeforeCursor)
                    if (numMatch != null) {
                        val currentNum = numMatch.groupValues[1].toIntOrNull() ?: 1
                        val nextPrefix = "${currentNum + 1}. "
                        val updatedText = oldText.substring(0, editStart) + "\n" + nextPrefix + oldText.substring(editEnd)
                        return TextFieldValue(
                            annotatedString = AnnotatedString(updatedText, oldValue.annotatedString.spanStyles),
                            selection = TextRange(editStart + 1 + nextPrefix.length)
                        )
                    }

                    // 3. Bullet List Auto-Continuation (•)
                    if (lineBeforeCursor.startsWith(BULLET_PREFIX) || lineBeforeCursor.startsWith("• ")) {
                        val prefix = BULLET_PREFIX
                        val updatedText = oldText.substring(0, editStart) + "\n" + prefix + oldText.substring(editEnd)
                        return TextFieldValue(
                            annotatedString = AnnotatedString(updatedText, oldValue.annotatedString.spanStyles),
                            selection = TextRange(editStart + 1 + prefix.length)
                        )
                    }

                    // 4. Checkbox Auto-Continuation (☐)
                    if (lineBeforeCursor.startsWith(CHECKBOX_UNCHECKED) || lineBeforeCursor.startsWith("☐ ") ||
                        lineBeforeCursor.startsWith(CHECKBOX_CHECKED) || lineBeforeCursor.startsWith("☑ ")) {
                        val prefix = CHECKBOX_UNCHECKED
                        val updatedText = oldText.substring(0, editStart) + "\n" + prefix + oldText.substring(editEnd)
                        return TextFieldValue(
                            annotatedString = AnnotatedString(updatedText, oldValue.annotatedString.spanStyles),
                            selection = TextRange(editStart + 1 + prefix.length)
                        )
                    }
                }
            }
        }

        // If no text change (cursor navigation only)
        if (oldText == newText) {
            return newValue.copy(annotatedString = AnnotatedString(newText, oldValue.annotatedString.spanStyles))
        }

        val delta = newText.length - oldText.length
        val editPoint = oldValue.selection.min
        val oldSpans = oldValue.annotatedString.spanStyles
        val newSpans = mutableListOf<AnnotatedString.Range<SpanStyle>>()

        for (span in oldSpans) {
            if (span.end <= editPoint) {
                newSpans.add(span)
            } else if (span.start >= editPoint) {
                val newStart = (span.start + delta).coerceIn(0, newText.length)
                val newEnd = (span.end + delta).coerceIn(newStart, newText.length)
                if (newStart < newEnd) {
                    newSpans.add(AnnotatedString.Range(span.item, newStart, newEnd))
                }
            } else {
                val newEnd = (span.end + delta).coerceIn(span.start, newText.length)
                if (span.start < newEnd) {
                    newSpans.add(AnnotatedString.Range(span.item, span.start, newEnd))
                }
            }
        }

        // Apply active typing style to newly inserted characters
        if (delta > 0 && editPoint < newText.length) {
            val insertEnd = (editPoint + delta).coerceAtMost(newText.length)
            if (activeBold) newSpans.add(AnnotatedString.Range(BOLD_STYLE, editPoint, insertEnd))
            if (activeItalic) newSpans.add(AnnotatedString.Range(ITALIC_STYLE, editPoint, insertEnd))
            if (activeUnderline) newSpans.add(AnnotatedString.Range(UNDERLINE_STYLE, editPoint, insertEnd))
        }

        return TextFieldValue(
            annotatedString = AnnotatedString(newText, newSpans),
            selection = newValue.selection
        )
    }

    /**
     * Finds the word range around a given character index for double-tap selection.
     */
    fun getWordRangeAt(text: String, index: Int): TextRange {
        if (text.isEmpty()) return TextRange.Zero
        val clamped = index.coerceIn(0, text.length - 1)

        var start = clamped
        while (start > 0 && !text[start - 1].isWhitespace() && !isWordSeparator(text[start - 1])) {
            start--
        }

        var end = clamped
        while (end < text.length && !text[end].isWhitespace() && !isWordSeparator(text[end])) {
            end++
        }

        return if (start < end) TextRange(start, end) else TextRange(clamped)
    }

    private fun isWordSeparator(c: Char): Boolean {
        return c == ',' || c == '.' || c == ';' || c == ':' || c == '!' || c == '?' ||
                c == '"' || c == '“' || c == '”' || c == '(' || c == ')' || c == '[' || c == ']'
    }

    /**
     * Parses a Markdown document into a sequential list of Text, Image, and Audio blocks.
     */
    fun parseMarkdownToBlocks(markdown: String): List<JournalBlock> {
        if (markdown.isBlank()) return listOf(JournalBlock.Text())

        val lines = markdown.split("\n")
        val blocks = mutableListOf<JournalBlock>()
        val currentTextLines = mutableListOf<String>()

        fun flushText() {
            if (currentTextLines.isNotEmpty()) {
                val textStr = currentTextLines.joinToString("\n")
                val annotated = markdownToAnnotatedString(textStr)
                blocks.add(JournalBlock.Text(content = TextFieldValue(annotated, TextRange(annotated.text.length))))
                currentTextLines.clear()
            }
        }

        for (line in lines) {
            val trimmed = line.trim()
            when {
                trimmed.startsWith("![") && trimmed.contains("](") && trimmed.endsWith(")") -> {
                    flushText()
                    val path = trimmed.substringAfter("](").substringBefore(")")
                    blocks.add(JournalBlock.Image(relativePath = path))
                }
                (trimmed.startsWith("🎙️") || trimmed.contains("(audio/")) && trimmed.contains("](") -> {
                    flushText()
                    val dur = if (trimmed.contains("(") && trimmed.indexOf('(') < trimmed.indexOf("](")) {
                        trimmed.substringAfter("(").substringBefore(")")
                    } else "0:00"
                    val path = trimmed.substringAfter("](").substringBefore(")")
                    blocks.add(JournalBlock.Audio(relativePath = path, durationText = dur))
                }
                else -> {
                    currentTextLines.add(line)
                }
            }
        }
        flushText()

        if (blocks.isEmpty()) {
            blocks.add(JournalBlock.Text())
        }
        return blocks
    }

    /**
     * Serializes a list of Text, Image, and Audio blocks back into clean Markdown.
     */
    fun blocksToMarkdown(blocks: List<JournalBlock>): String {
        val result = mutableListOf<String>()
        for (block in blocks) {
            when (block) {
                is JournalBlock.Text -> {
                    val md = annotatedStringToMarkdown(block.content.annotatedString)
                    if (md.isNotEmpty()) {
                        result.add(md)
                    }
                }
                is JournalBlock.Image -> {
                    result.add("![Photo](${block.relativePath})")
                }
                is JournalBlock.Audio -> {
                    result.add("🎙️ [Voice Note (${block.durationText})](${block.relativePath})")
                }
            }
        }
        return result.joinToString("\n\n")
    }
}
