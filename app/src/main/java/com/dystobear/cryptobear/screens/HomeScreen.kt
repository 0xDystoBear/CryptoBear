package com.dystobear.cryptobear.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dystobear.cryptobear.BearSection
import com.dystobear.cryptobear.i18n.BearStrings

private data class HomeToolItem(
    val section: BearSection,
    val titleKey: String,
    val descKey: String,
    val icon: ImageVector
)

@Composable
fun HomeScreen(colors: ColorScheme, onSelectSection: (BearSection) -> Unit) {
    val tools = listOf(
        HomeToolItem(BearSection.SANITIZER, "sec_sanitizer", "desc_sanitizer", Icons.Default.PhotoCamera),
        HomeToolItem(BearSection.SCANNER, "sec_scanner", "desc_scanner", Icons.Default.ImageSearch),
        HomeToolItem(BearSection.STEGO, "sec_stego", "desc_stego", Icons.Default.VisibilityOff),
        HomeToolItem(BearSection.VAULT, "sec_vault", "desc_vault", Icons.Default.DoorSliding),
        HomeToolItem(BearSection.LOCKER, "sec_locker", "desc_locker", Icons.Default.EnhancedEncryption),
        HomeToolItem(BearSection.KEYS, "sec_keys", "desc_keys", Icons.Default.Key)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = BearStrings.tr("home_header").uppercase(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            color = colors.primary,
            modifier = Modifier.fillMaxWidth()
        )
        tools.forEach { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSection(item.section) },
                shape = RoundedCornerShape(8.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = BearStrings.tr(item.titleKey),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.onSurface
                        )
                        Text(
                            text = BearStrings.tr(item.descKey),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = colors.onSurface.copy(alpha = 0.75f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = colors.primary.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
