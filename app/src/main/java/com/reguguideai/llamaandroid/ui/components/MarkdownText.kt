package com.reguchatai.llamaandroid.ui.components

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun MarkdownText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
) {
    val annotatedText = parseMarkdownToAnnotatedString(text)
    
    SelectionContainer {
        Text(
            text = annotatedText,
            modifier = modifier,
            style = style,
            color = color
        )
    }
}

fun parseMarkdownToAnnotatedString(text: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = text.split("\n")
        
        lines.forEachIndexed { index, line ->
            // Handle headers
            when {
                line.startsWith("# ") -> {
                    val content = line.substring(2)
                    append(content)
                    addStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        length - content.length,
                        length
                    )
                }
                line.startsWith("## ") -> {
                    val content = line.substring(3)
                    append(content)
                    addStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        length - content.length,
                        length
                    )
                }
                line.startsWith("### ") -> {
                    val content = line.substring(4)
                    append(content)
                    addStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        length - content.length,
                        length
                    )
                }
                else -> {
                    // Process line with bold text
                    processLineWithBoldText(line)
                }
            }
            
            // Add newline between lines (except for the last line)
            if (index < lines.size - 1) {
                append("\n")
            }
        }
    }
}

private fun AnnotatedString.Builder.processTextWithMarkdown(text: String) {
    // Block-level elements
    if (text.startsWith("> ")) {
        val quoteContent = text.substring(2)
        append(quoteContent)
        addStyle(
            SpanStyle(
                fontStyle = FontStyle.Italic,
                color = Color.Gray
            ),
            length - quoteContent.length,
            length
        )
        return
    }
    
    if (text.startsWith("- ")) {
        append("• " + text.substring(2))
        return
    }
    
    if (text.matches(Regex("\\d+\\. .*"))) {
        append(text)
        return
    }
    
    // Inline formatting
    var i = 0
    val length = text.length
    
    // Track formatting states
    var boldStart = -1
    var italicStart = -1
    var codeStart = -1
    
    while (i < length) {
        when {
            // Bold: **text**
            i + 1 < length && text.substring(i, i + 2) == "**" && boldStart == -1 -> {
                boldStart = this.length
                i += 2
            }
            i + 1 < length && text.substring(i, i + 2) == "**" && boldStart != -1 -> {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), boldStart, this.length)
                boldStart = -1
                i += 2
            }
            
            // Italic: *text* (only if not already processing bold)
            text[i] == '*' && i + 1 < length && text[i + 1] != '*' && italicStart == -1 -> {
                italicStart = this.length
                i += 1
            }
            text[i] == '*' && italicStart != -1 -> {
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), italicStart, this.length)
                italicStart = -1
                i += 1
            }
            
            // Code: `text`
            text[i] == '`' && codeStart == -1 -> {
                codeStart = this.length
                i += 1
            }
            text[i] == '`' && codeStart != -1 -> {
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = Color.LightGray.copy(alpha = 0.3f)
                    ),
                    codeStart,
                    this.length
                )
                codeStart = -1
                i += 1
            }
            
            // Lists
            i == 0 && text.startsWith("- ") -> {
                append("• " + text.substring(2))
                i = length // Process entire line
            }
            i == 0 && text.matches(Regex("\\d+\\. .*")) -> {
                // Keep the numbered list as is
                append(text)
                i = length // Process entire line
            }
            
            // If no special format is being processed, just append the character
            else -> {
                append(text[i])
                i++
            }
        }
    }
    
                // Handle any unclosed markdown
    if (boldStart != -1) {
        append("**")
    }
    if (italicStart != -1) {
        append("*")
    }
    if (codeStart != -1) {
        append("`")
    }
    
    // Handle block quote
    if (i == 0 && text.startsWith("> ")) {
        val quoteContent = text.substring(2)
        append(quoteContent)
        addStyle(
            SpanStyle(
                fontStyle = FontStyle.Italic,
                color = Color.Gray
            ),
            length - quoteContent.length,
            length
        )
    }
}

private fun AnnotatedString.Builder.processLineWithBoldText(text: String) {
    // Handle block-level markdown first
    if (text.startsWith("> ")) {
        val quoteContent = text.substring(2)
        append(quoteContent)
        addStyle(
            SpanStyle(
                fontStyle = FontStyle.Italic,
                color = Color.Gray
            ),
            length - quoteContent.length,
            length
        )
        return
    }
    
    if (text.startsWith("- ")) {
        append("• " + text.substring(2))
        return
    }
    
    if (text.matches(Regex("\\d+\\. .*"))) {
        append(text)
        return
    }
    
    // Process bold text using regex
    val boldPattern = Regex("\\*\\*(.*?)\\*\\*")
    val matches = boldPattern.findAll(text)
    
    if (matches.count() > 0) {
        var lastEnd = 0
        matches.forEach { match ->
            // Add text before the match
            append(text.substring(lastEnd, match.range.first))
            
            // Add the bold text without the ** markers
            val boldText = match.groupValues[1]
            val boldStart = length
            append(boldText)
            
            // Apply bold style
            addStyle(
                SpanStyle(fontWeight = FontWeight.Bold),
                boldStart,
                length
            )
            
            lastEnd = match.range.last + 1
        }
        
        // Add any remaining text
        if (lastEnd < text.length) {
            append(text.substring(lastEnd))
        }
    } else {
        // No formatting, just append the text
        append(text)
    }
}