package com.dystobear.cryptobear.tools

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dystobear.cryptobear.*
import com.dystobear.cryptobear.i18n.BearStrings
import java.io.File

@Composable
fun SanitizerScreen(colors: ColorScheme) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var fileName by remember { mutableStateOf("") }
    var metaReport by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var deleteOriginal by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }
    var showConfirmPurgeDelete by remember { mutableStateOf(false) }
    var showConfirmClear by remember { mutableStateOf(false) }

    fun executePurge() {
        val uri = selectedUri ?: return
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return
            val clean = ExifSanitizer.stripAllMetadata(bytes, fileName)
            saveToDownloads(context, "clean_$fileName", clean)
            if (deleteOriginal) {
                if (uri.scheme == "file" && uri.path != null) {
                    File(uri.path!!).delete()
                } else {
                    context.contentResolver.delete(uri, null, null)
                }
                selectedUri = null
                fileName = ""
                metaReport = emptyList()
                statusText = BearStrings.tr("status_purged_deleted")
            } else {
                statusText = BearStrings.tr("status_purged_saved")
            }
        } catch (e: Exception) {
            statusText = "Error: ${e.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = BearStrings.tr("desc_sanitizer_sub"),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = colors.onSurface.copy(alpha = 0.8f)
        )

        Button(
            onClick = { showPicker = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(Icons.Default.UploadFile, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = fileName.ifEmpty { BearStrings.tr("btn_select") },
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
            if (metaReport.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp).padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = BearStrings.tr("empty_sanitizer"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = colors.onSurface.copy(alpha = 0.6f)
                    )
                }
            } else {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    metaReport.forEach { (tag, value) ->
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tag,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                            Text(
                                text = value,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }
        if (metaReport.isNotEmpty()) {
            Button(
                onClick = {
                    if (deleteOriginal) showConfirmPurgeDelete = true else executePurge()
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(BearStrings.tr("btn_purge"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { deleteOriginal = !deleteOriginal },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = deleteOriginal,
                    onCheckedChange = { deleteOriginal = it }
                )
                Text(
                    text = BearStrings.tr("chk_delete_original"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = colors.onSurface
                )
            }
        }

        if (statusText.isNotEmpty()) {
            Text(statusText, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = colors.primary)
        }

        if (selectedUri != null || metaReport.isNotEmpty() || statusText.isNotEmpty()) {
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

    if (showConfirmPurgeDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmPurgeDelete = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text(BearStrings.tr("sanitizer_confirm_purge"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    showConfirmPurgeDelete = false
                    executePurge()
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPurgeDelete = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text(BearStrings.tr("sanitizer_confirm_clear"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    selectedUri = null
                    fileName = ""
                    metaReport = emptyList()
                    deleteOriginal = false
                    statusText = ""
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
            selectedUri = uri
            fileName = queryFileName(context, uri)
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            metaReport = ExifSanitizer.inspectMetadata(bytes, fileName)
            statusText = ""
        }
    }
}
