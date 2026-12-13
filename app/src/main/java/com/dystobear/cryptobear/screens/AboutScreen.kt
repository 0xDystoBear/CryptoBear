package com.dystobear.cryptobear.screens

import android.content.Intent
import android.graphics.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.core.net.toUri
import com.dystobear.cryptobear.i18n.BearStrings

@Composable
fun AboutScreen(colors: ColorScheme) {
    val context = LocalContext.current
    val appIconBitmap = remember {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 192
            val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 192
            val bmp = createBitmap(width, height)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (appIconBitmap != null) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = appIconBitmap,
                    contentDescription = "CryptoBear",
                    modifier = Modifier.size(84.dp)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = BearStrings.tr("about_author_lbl"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = colors.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "0xDystoBear",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = colors.primary
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = BearStrings.tr("about_version_lbl"),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = colors.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "1.0",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = colors.primary
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = BearStrings.tr("about_license_lbl"),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = colors.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "GNU GPLv3",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = colors.primary
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = BearStrings.tr("about_web_lbl"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = colors.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "https://github.com/0xDystoBear/CryptoBear.git",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = colors.primary,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable {
                            context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/0xDystoBear/CryptoBear.git".toUri()))
                        }
                    )
                }

                HorizontalDivider(color = colors.outline.copy(alpha = 0.3f))

                Text(
                    text = BearStrings.tr("about_manifesto_p1"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Justify,
                    color = colors.onSurface
                )

                Text(
                    text = BearStrings.tr("about_manifesto_p2"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Justify,
                    color = colors.onSurface
                )
            }
        }
    }
}
