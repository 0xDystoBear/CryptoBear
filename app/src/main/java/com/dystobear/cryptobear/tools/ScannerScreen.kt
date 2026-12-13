package com.dystobear.cryptobear.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dystobear.cryptobear.*
import com.dystobear.cryptobear.i18n.BearStrings

@Composable
fun ScannerScreen(colors: ColorScheme) {
    val context = LocalContext.current
    var fileName by remember { mutableStateOf("") }
    var scanSummary by remember { mutableStateOf("") }
    var tailBytes by remember { mutableStateOf<ByteArray?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var showConfirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = BearStrings.tr("desc_scanner_sub"),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = colors.onSurface.copy(alpha = 0.8f)
        )

        Button(
            onClick = { showPicker = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(Icons.Default.Radar, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = fileName.ifEmpty { BearStrings.tr("btn_analyze_media") },
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f))
        ) {
            if (scanSummary.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = BearStrings.tr("empty_scanner"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = colors.onSurface.copy(alpha = 0.6f)
                    )
                }
            } else {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = scanSummary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = colors.onSurface
                    )
                    if (tailBytes != null && tailBytes!!.isNotEmpty()) {
                        Button(
                            onClick = {
                                saveToDownloads(context, "extracted_eof_${fileName}.bin", tailBytes!!)
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(BearStrings.tr("btn_extract"), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (fileName.isNotEmpty() || scanSummary.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OutlinedButton(
                    onClick = { showConfirmClear = true },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(BearStrings.tr("btn_clear"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text(BearStrings.tr("scanner_confirm_clear"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    fileName = ""
                    scanSummary = ""
                    tailBytes = null
                    showConfirmClear = false
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (showPicker) {
        BearFilePickerDialog(colors = colors, onDismiss = { showPicker = false }) { uri ->
            fileName = queryFileName(context, uri)
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            val result = BinaryScanner.scanEofPayload(bytes, fileName)
            scanSummary = result.first
            tailBytes = result.second
        }
    }
}
