package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.DarkObsidian
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurfaceBright
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SilverText

private sealed interface MarkdownSegment {
    data class TextSegment(val text: String) : MarkdownSegment
    data class CodeSegment(val language: String, val code: String) : MarkdownSegment
}

@Composable
fun MarkdownMessageContent(
    rawText: String,
    fontSizeSp: Int,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val segments = remember(rawText) { parseMarkdownSegments(rawText) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.TextSegment -> {
                    val annotated = remember(segment.text, fontSizeSp) {
                        formatMarkdownText(segment.text, fontSizeSp)
                    }
                    Text(
                        text = annotated,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp + 6).sp
                        ),
                        color = SilverText
                    )
                }

                is MarkdownSegment.CodeSegment -> {
                    Surface(
                        color = DarkObsidian,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                color = DarkSurfaceBright,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = segment.language.ifBlank { "code" }.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = CyberTeal
                                    )
                                    IconButton(
                                        onClick = { onCopyCode(segment.code) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy code block",
                                            tint = NeonViolet,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = segment.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = (fontSizeSp - 2).coerceAtLeast(11).sp,
                                    lineHeight = (fontSizeSp + 3).sp
                                ),
                                color = Color(0xFFE5DCFF),
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseMarkdownSegments(input: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    val lines = input.lines()
    val textBuffer = StringBuilder()
    val codeBuffer = StringBuilder()
    var inCode = false
    var codeLang = ""

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCode) {
                if (textBuffer.isNotEmpty()) {
                    result.add(MarkdownSegment.TextSegment(textBuffer.toString().trimEnd()))
                    textBuffer.clear()
                }
                inCode = true
                codeLang = trimmed.removePrefix("```").trim()
                codeBuffer.clear()
            } else {
                result.add(MarkdownSegment.CodeSegment(codeLang, codeBuffer.toString().trimEnd()))
                codeBuffer.clear()
                codeLang = ""
                inCode = false
            }
        } else if (inCode) {
            codeBuffer.appendLine(line)
        } else {
            textBuffer.appendLine(line)
        }
    }

    if (inCode && codeBuffer.isNotEmpty()) {
        result.add(MarkdownSegment.CodeSegment(codeLang, codeBuffer.toString().trimEnd()))
    }
    if (textBuffer.isNotEmpty()) {
        result.add(MarkdownSegment.TextSegment(textBuffer.toString().trimEnd()))
    }
    if (result.isEmpty()) {
        result.add(MarkdownSegment.TextSegment(input))
    }
    return result
}

private fun formatMarkdownText(text: String, baseSp: Int): AnnotatedString = buildAnnotatedString {
    val lines = text.lines()
    lines.forEachIndexed { idx, rawLine ->
        val trimmed = rawLine.trimStart()
        when {
            trimmed.startsWith("### ") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = (baseSp + 1).sp, color = CyberTeal)) {
                    appendInlineMarkdown(trimmed.removePrefix("### "))
                }
            }
            trimmed.startsWith("## ") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = (baseSp + 2).sp, color = NeonViolet)) {
                    appendInlineMarkdown(trimmed.removePrefix("## "))
                }
            }
            trimmed.startsWith("# ") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, fontSize = (baseSp + 3).sp, color = NeonViolet)) {
                    appendInlineMarkdown(trimmed.removePrefix("# "))
                }
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                withStyle(SpanStyle(color = NeonViolet, fontWeight = FontWeight.Bold)) {
                    append("• ")
                }
                appendInlineMarkdown(trimmed.drop(2))
            }
            else -> appendInlineMarkdown(rawLine)
        }
        if (idx < lines.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(line: String) {
    var i = 0
    while (i < line.length) {
        when {
            line.startsWith("**", i) -> {
                val end = line.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                        append(line.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(line[i])
                    i++
                }
            }
            line[i] == '`' -> {
                val end = line.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = DarkOutline.copy(alpha = 0.6f),
                            color = CyberTeal
                        )
                    ) {
                        append(" ${line.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append(line[i])
                    i++
                }
            }
            line[i] == '*' && (i + 1 < line.length && line[i + 1] != ' ') -> {
                val end = line.indexOf('*', i + 1)
                if (end > i + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = MutedSilver)) {
                        append(line.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(line[i])
                    i++
                }
            }
            else -> {
                append(line[i])
                i++
            }
        }
    }
}
