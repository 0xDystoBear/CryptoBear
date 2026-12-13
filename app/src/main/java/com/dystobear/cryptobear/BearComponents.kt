package com.dystobear.cryptobear

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.dystobear.cryptobear.i18n.BearStrings
import com.dystobear.cryptobear.tools.BearKeyManager
import com.dystobear.cryptobear.tools.CbearKeyItem
import java.io.File
import java.security.SecureRandom
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

enum class BearAuthMethod { PASSWORD, BIOMETRIC, USB_KEY, MY_KEYS }

@Composable
fun BearPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf(false) }
    var showLastChar by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (value.isNotEmpty() && !revealed) {
            showLastChar = true
            delay(1500.milliseconds)
            showLastChar = false
        } else {
            showLastChar = false
        }
    }

    val transformation = remember(revealed, showLastChar) {
        VisualTransformation { text ->
            val raw = text.text
            val displayed = when {
                revealed || raw.isEmpty() -> raw
                showLastChar -> "*".repeat((raw.length - 1).coerceAtLeast(0)) + raw.last()
                else -> "*".repeat(raw.length)
            }
            TransformedText(AnnotatedString(displayed), OffsetMapping.Identity)
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = { newVal ->
            showLastChar = newVal.length > value.length
            onValueChange(newVal)
        },
        label = { Text(label, fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
        visualTransformation = transformation,
        trailingIcon = {
            IconButton(onClick = { revealed = !revealed }) {
                Icon(
                    imageVector = if (revealed) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = null
                )
            }
        },
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}
@Composable
fun BearAuthBox(
    colors: ColorScheme,
    authMethod: BearAuthMethod,
    onMethodChange: (BearAuthMethod) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    usbKeyBytes: ByteArray?,
    usbKeyName: String,
    onUsbKeySelected: (ByteArray, String) -> Unit,
    selectedCbearKey: CbearKeyItem? = null,
    onCbearKeySelected: (CbearKeyItem) -> Unit = {}
) {
    val context = LocalContext.current
    var showUsbPicker by remember { mutableStateOf(false) }
    var showUsbFolderPicker by remember { mutableStateOf(false) }
    var targetUsbFolder by remember { mutableStateOf<File?>(null) }
    var showCreateUsbDialog by remember { mutableStateOf(false) }
    var newUsbKeyName by remember { mutableStateOf("") }
    var showThirdPartyKeys by remember { mutableStateOf(false) }
    val allSavedKeys = remember(authMethod, showThirdPartyKeys) { BearKeyManager.loadKeys(context) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = authMethod == BearAuthMethod.PASSWORD,
                    onClick = { onMethodChange(BearAuthMethod.PASSWORD) },
                    modifier = Modifier.weight(1f),
                    label = { Text(BearStrings.tr("auth_password"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Password, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                FilterChip(
                    selected = authMethod == BearAuthMethod.BIOMETRIC,
                    onClick = { onMethodChange(BearAuthMethod.BIOMETRIC) },
                    modifier = Modifier.weight(1f),
                    label = { Text(BearStrings.tr("auth_biometric"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = authMethod == BearAuthMethod.USB_KEY,
                    onClick = { onMethodChange(BearAuthMethod.USB_KEY) },
                    modifier = Modifier.weight(1f),
                    label = { Text(BearStrings.tr("auth_usb"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Usb, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
                FilterChip(
                    selected = authMethod == BearAuthMethod.MY_KEYS,
                    onClick = { onMethodChange(BearAuthMethod.MY_KEYS) },
                    modifier = Modifier.weight(1f),
                    label = { Text(BearStrings.tr("auth_mykeys"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(15.dp)) }
                )
            }

            when (authMethod) {
                BearAuthMethod.PASSWORD -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BearPasswordField(value = password, onValueChange = onPasswordChange, label = BearStrings.tr("auth_pass_label"))
                        Text(BearStrings.tr("auth_pass_warning"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = colors.secondary)
                    }
                }
                BearAuthMethod.BIOMETRIC -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(BearStrings.tr("auth_bio_desc"), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = colors.primary)
                        Text(BearStrings.tr("auth_bio_warning"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = colors.secondary)
                    }
                }
                BearAuthMethod.USB_KEY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showUsbPicker = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (usbKeyBytes == null) BearStrings.tr("auth_usb_load") else "✓ $usbKeyName", fontFamily = FontFamily.Monospace, fontSize = 10.sp, maxLines = 1)
                            }
                            Button(
                                onClick = { showUsbFolderPicker = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(BearStrings.tr("auth_usb_create"), fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Text(BearStrings.tr("auth_usb_warning"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = colors.secondary)
                    }
                }
                BearAuthMethod.MY_KEYS -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showThirdPartyKeys = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (!showThirdPartyKeys) colors.primary else colors.outline.copy(alpha = 0.4f))
                        ) {
                            Text(BearStrings.tr("auth_mykeys_mine"), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { showThirdPartyKeys = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, if (showThirdPartyKeys) colors.primary else colors.outline.copy(alpha = 0.4f))
                        ) {
                            Text(BearStrings.tr("auth_mykeys_third"), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }

                    val filtered = allSavedKeys.filter { it.isMine == !showThirdPartyKeys }
                    if (filtered.isEmpty()) {
                        Text(BearStrings.tr("auth_mykeys_empty"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = colors.onSurface.copy(alpha = 0.6f))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            filtered.forEach { item ->
                                val isSel = selectedCbearKey?.id == item.id
                                Surface(
                                    modifier = Modifier.fillMaxWidth().clickable { onCbearKeySelected(item) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSel) colors.primary.copy(alpha = 0.16f) else colors.surfaceVariant,
                                    border = BorderStroke(1.dp, if (isSel) colors.primary else colors.outline.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(item.name, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colors.onSurface)
                                        if (isSel) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUsbPicker) {
        BearFilePickerDialog(colors = colors, onDismiss = { showUsbPicker = false }) { uri ->
            val pickedName = queryFileName(context, uri)
            if (!pickedName.lowercase().endsWith(".cbkey")) {
                Toast.makeText(context, BearStrings.tr("usb_err_not_cbkey"), Toast.LENGTH_LONG).show()
            } else {
                val bytes = context.contentResolver.openInputStream(uri)?.use { s -> s.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    onUsbKeySelected(bytes, pickedName)
                }
            }
        }
    }

    if (showUsbFolderPicker) {
        BearFilePickerDialog(
            colors = colors,
            selectFolder = true,
            onDismiss = { showUsbFolderPicker = false }
        ) { uri ->
            targetUsbFolder = uri.path?.let { File(it) }?.let { if (it.isDirectory) it else it.parentFile }
            newUsbKeyName = ""
            showCreateUsbDialog = true
        }
    }
    if (showCreateUsbDialog) {
        AlertDialog(
            onDismissRequest = { showCreateUsbDialog = false },
            title = { Text(BearStrings.tr("auth_usb_create"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                OutlinedTextField(
                    value = newUsbKeyName,
                    onValueChange = { newUsbKeyName = it },
                    label = { Text(BearStrings.tr("usb_key_name_label"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val base = newUsbKeyName.trim().replace("/", "_").ifEmpty { "cryptobear_key" }
                        val fileName = if (base.endsWith(".cbkey")) base else "$base.cbkey"
                        val keyBytes = ByteArray(512).also { SecureRandom().nextBytes(it) }
                        val destDir = targetUsbFolder
                        if (destDir != null && destDir.exists() && destDir.isDirectory) {
                            try {
                                File(destDir, fileName).writeBytes(keyBytes)
                                Toast.makeText(context, "${BearStrings.tr("usb_saved_at")}: ${destDir.name}/$fileName", Toast.LENGTH_LONG).show()
                            } catch (_: Exception) {
                                saveToDownloads(context, fileName, keyBytes)
                            }
                        } else {
                            saveToDownloads(context, fileName, keyBytes)
                        }
                        onUsbKeySelected(keyBytes, fileName)
                        showCreateUsbDialog = false
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(BearStrings.tr("btn_create_key"), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateUsbDialog = false }) {
                    Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            }
        )
    }
}

fun queryFileName(context: Context, uri: Uri): String {
    if (uri.scheme == "file" && uri.path != null) return File(uri.path!!).name
    var name = "archivo_${System.currentTimeMillis()}"
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx != -1 && cursor.moveToFirst()) name = cursor.getString(idx)
        }
    } catch (_: Exception) {}
    return name
}

fun saveToDownloads(context: Context, fileName: String, data: ByteArray) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/CryptoBear")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "CryptoBear")
            dir.mkdirs()
            File(dir, fileName).writeBytes(data)
        }
        Toast.makeText(context, "${BearStrings.tr("saved_downloads")}: $fileName", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

fun openDecryptedTempFile(context: Context, originalName: String, plainBytes: ByteArray) {
    try {
        val tempDir = File(context.cacheDir, "vault_temp").apply { mkdirs() }
        val tempFile = File(tempDir, originalName)
        tempFile.writeBytes(plainBytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
        val ext = originalName.substringAfterLast('.', "").lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, BearStrings.tr("open_with")))
    } catch (e: Exception) {
        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}
