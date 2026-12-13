package com.dystobear.cryptobear.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.dystobear.cryptobear.BearPawIcon
import com.dystobear.cryptobear.i18n.BearStrings

@Composable
fun HelpScreen(colors: ColorScheme) {
    val context = LocalContext.current
    val repoUrl = "https://github.com/0xDystoBear/cryptobear.git"
    val bodyText = BearStrings.tr("help_body")
    val paragraphs = bodyText.split("\n\n")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                paragraphs.forEach { block ->
                    val trimmed = block.trim()
                    when {
                        trimmed == "{{GITHUB_LINK}}" -> {
                            val linkText = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = colors.primary,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline
                                    )
                                ) {
                                    append("-$repoUrl")
                                }
                            }
                            Text(
                                text = linkText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, repoUrl.toUri()))
                                    }
                                }
                            )
                        }
                        trimmed.endsWith(".") && trimmed.length < 75 && !trimmed.startsWith("•") -> {
                            Text(
                                text = trimmed,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colors.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        else -> {
                            Text(
                                text = trimmed,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = colors.outline.copy(alpha = 0.35f))
                Spacer(Modifier.height(4.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BearPawIcon(tint = colors.primary, modifier = Modifier.size(22.dp))
                        Text(
                            text = "CryptoBear",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = colors.primary
                        )
                        BearPawIcon(tint = colors.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = BearStrings.tr("app_subtitle"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        color = colors.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "by 0xDystoBear",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        color = colors.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
