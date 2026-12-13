package com.dystobear.cryptobear.tools

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.*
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val CBEAR_FOLDER_MAGIC = "CBEAR_DIR_V1:"

@Composable
fun LockerScreen(colors: ColorScheme, activeAlgorithm: BearCipherAlgo) {
    val context = LocalContext.current
    var targetIsFolder by remember { mutableStateOf(false) }
    var isDecryptMode by remember { mutableStateOf(false) }

    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf<File?>(null) }

    var authMethod by remember { mutableStateOf(BearAuthMethod.PASSWORD) }
    var password by remember { mutableStateOf("") }
    var usbKeyBytes by remember { mutableStateOf<ByteArray?>(null) }
    var usbKeyName by remember { mutableStateOf("") }
    var selectedCbearKey by remember { mutableStateOf<CbearKeyItem?>(null) }

    var deleteOriginal by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }
    var showConfirmRun by remember { mutableStateOf(false) }
    var showConfirmClear by remember { mutableStateOf(false) }

    fun deleteOriginalTarget() {
        if (!targetIsFolder || isDecryptMode) {
            val uri = selectedFileUri ?: return
            runCatching {
                if (uri.scheme == "file" && uri.path != null) File(uri.path!!).delete()
                else context.contentResolver.delete(uri, null, null)
            }
            selectedFileUri = null
            selectedFileName = ""
        } else {
            val dir = selectedFolder ?: return
            runCatching { dir.deleteRecursively() }
            selectedFolder = null
        }
    }
    fun executeAction() {
        try {
            if (!isDecryptMode) {
                val plainBytes: ByteArray
                val outName: String
                if (!targetIsFolder) {
                    val uri = selectedFileUri ?: return
                    plainBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return
                    outName = "$selectedFileName.cbear"
                } else {
                    val dir = selectedFolder ?: return
                    val folderName = dir.name.ifEmpty { "folder" }
                    val storageRoot = Environment.getExternalStorageDirectory()
                    val relDirPath = runCatching { dir.relativeTo(storageRoot).path.replace('\\', '/') }.getOrDefault("")
                    val zipBytes = zipLocalDirectory(dir)
                    val header = "$CBEAR_FOLDER_MAGIC$relDirPath\n".toByteArray(Charsets.UTF_8)
                    plainBytes = header + zipBytes
                    outName = "$folderName.cbear"
                }

                BearAuthHelper.encrypt(
                    context = context,
                    method = authMethod,
                    plainData = plainBytes,
                    password = password,
                    usbKeyBytes = usbKeyBytes,
                    cbearKey = selectedCbearKey,
                    algo = activeAlgorithm,
                    onSuccess = { cipher ->
                        saveToDownloads(context, outName, cipher)
                        if (deleteOriginal) deleteOriginalTarget()
                        statusText = "${BearStrings.tr("locker_status_encrypted")}: Downloads/CryptoBear/$outName"
                    },
                    onError = { err -> statusText = "Error: $err" }
                )
            } else {
                val uri = selectedFileUri ?: return
                val cipherBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return

                BearAuthHelper.decrypt(
                    context = context,
                    method = authMethod,
                    cipherData = cipherBytes,
                    password = password,
                    usbKeyBytes = usbKeyBytes,
                    cbearKey = selectedCbearKey,
                    onSuccess = { plain ->
                        val magicBytes = CBEAR_FOLDER_MAGIC.toByteArray(Charsets.UTF_8)
                        val isPackedFolder = plain.size > magicBytes.size &&
                                plain.copyOfRange(0, magicBytes.size).contentEquals(magicBytes)

                        if (isPackedFolder) {
                            val newlineIdx = plain.indexOf('\n'.code.toByte())
                            val headerEnd = if (newlineIdx > magicBytes.size) newlineIdx else magicBytes.size
                            val savedRelPath = if (newlineIdx > magicBytes.size) {
                                plain.copyOfRange(magicBytes.size, newlineIdx).toString(Charsets.UTF_8).trim()
                            } else ""
                            val zipStart = if (newlineIdx >= 0) headerEnd + 1 else magicBytes.size
                            val zipPayload = plain.copyOfRange(zipStart, plain.size)

                            val baseFolderName = selectedFileName
                                .removeSuffix(".cbear")
                                .removeSuffix(".zip")
                                .ifEmpty { "restored_folder" }

                            val (extractedCount, restoredDisplayPath) = extractZipToOriginalLocation(
                                context = context,
                                savedRelPath = savedRelPath,
                                fallbackFolderName = baseFolderName,
                                zipBytes = zipPayload
                            )
                            if (deleteOriginal) deleteOriginalTarget()
                            statusText = "${BearStrings.tr("locker_status_decrypted")}: $restoredDisplayPath ($extractedCount)"
                        } else {
                            val restoredName = selectedFileName.removeSuffix(".cbear").ifEmpty { "decrypted_file" }
                            saveToDownloads(context, restoredName, plain)
                            if (deleteOriginal) deleteOriginalTarget()
                            statusText = "${BearStrings.tr("locker_status_decrypted")}: Downloads/CryptoBear/$restoredName"
                        }
                    },
                    onError = { err -> statusText = "Error: $err" }
                )
            }
        } catch (e: Exception) {
            statusText = "Error: ${e.message}"
        }
    }
    val isFolderSelectionMode = targetIsFolder && !isDecryptMode
    val hasSelection = if (isFolderSelectionMode) selectedFolder != null else selectedFileUri != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = BearStrings.tr("desc_locker_sub"),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = colors.onSurface.copy(alpha = 0.8f)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { targetIsFolder = false; statusText = "" },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (!targetIsFolder) colors.primary else colors.outline.copy(alpha = 0.4f))
            ) {
                Icon(Icons.AutoMirrored.Filled.InsertDriveFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(BearStrings.tr("locker_mode_file"), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { targetIsFolder = true; statusText = "" },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (targetIsFolder) colors.primary else colors.outline.copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(BearStrings.tr("locker_mode_folder"), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { isDecryptMode = false; statusText = "" },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (!isDecryptMode) colors.primary else colors.outline.copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(BearStrings.tr("btn_encrypt"), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { isDecryptMode = true; statusText = "" },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (isDecryptMode) colors.primary else colors.outline.copy(alpha = 0.4f))
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(BearStrings.tr("btn_decrypt"), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }

        Button(
            onClick = { showPicker = true },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(if (isFolderSelectionMode) Icons.Default.CreateNewFolder else Icons.Default.UploadFile, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            val label = when {
                isFolderSelectionMode -> selectedFolder?.name ?: BearStrings.tr("locker_select_folder")
                isDecryptMode -> selectedFileName.ifEmpty { BearStrings.tr("locker_select_cbear") }
                else -> selectedFileName.ifEmpty { BearStrings.tr("btn_select") }
            }
            Text(text = label, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        BearAuthBox(
            colors = colors,
            authMethod = authMethod,
            onMethodChange = { authMethod = it },
            password = password,
            onPasswordChange = { password = it },
            usbKeyBytes = usbKeyBytes,
            usbKeyName = usbKeyName,
            onUsbKeySelected = { b, n -> usbKeyBytes = b; usbKeyName = n },
            selectedCbearKey = selectedCbearKey,
            onCbearKeySelected = { selectedCbearKey = it }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { deleteOriginal = !deleteOriginal },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = deleteOriginal, onCheckedChange = { deleteOriginal = it })
            Text(
                text = if (isFolderSelectionMode) BearStrings.tr("locker_chk_delete_folder") else BearStrings.tr("chk_delete_original"),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = colors.onSurface
            )
        }

        Button(
            onClick = {
                if (!hasSelection) {
                    statusText = BearStrings.tr("locker_err_no_selection")
                    return@Button
                }
                if (deleteOriginal) showConfirmRun = true else executeAction()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(if (!isDecryptMode) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (!isDecryptMode) BearStrings.tr("btn_encrypt") else BearStrings.tr("btn_decrypt"),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
        if (statusText.isNotEmpty()) {
            Text(statusText, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = colors.primary)
        }

        if (hasSelection || statusText.isNotEmpty() || password.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OutlinedButton(onClick = { showConfirmClear = true }, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(BearStrings.tr("btn_clear"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }

    if (showConfirmRun) {
        AlertDialog(
            onDismissRequest = { showConfirmRun = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                Text(
                    text = if (isFolderSelectionMode) BearStrings.tr("locker_confirm_delete_folder") else BearStrings.tr("locker_confirm_delete_file"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(onClick = {
                    showConfirmRun = false
                    executeAction()
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmRun = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text(BearStrings.tr("locker_confirm_clear"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    selectedFileUri = null
                    selectedFileName = ""
                    selectedFolder = null
                    password = ""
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
        BearFilePickerDialog(
            colors = colors,
            selectFolder = isFolderSelectionMode,
            onDismiss = { showPicker = false }
        ) { uri ->
            if (isFolderSelectionMode) {
                uri.path?.let { selectedFolder = File(it) }
            } else {
                selectedFileUri = uri
                selectedFileName = queryFileName(context, uri)
            }
            statusText = ""
        }
    }
}

private fun zipLocalDirectory(root: File): ByteArray {
    val baos = ByteArrayOutputStream()
    ZipOutputStream(baos).use { zos ->
        root.walkTopDown().forEach { file ->
            if (file != root) {
                val rel = file.relativeTo(root).path.replace('\\', '/')
                if (file.isDirectory) {
                    zos.putNextEntry(ZipEntry("$rel/"))
                    zos.closeEntry()
                } else {
                    zos.putNextEntry(ZipEntry(rel))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
    }
    return baos.toByteArray()
}

private fun extractZipToOriginalLocation(
    context: Context,
    savedRelPath: String,
    fallbackFolderName: String,
    zipBytes: ByteArray
): Pair<Int, String> {
    var count = 0
    val storageRoot = Environment.getExternalStorageDirectory()
    val safeFallback = fallbackFolderName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifEmpty { "restored_folder" }
    val cleanRel = savedRelPath.trim('/').takeIf { it.isNotEmpty() && !it.contains("..") }

    val targetRootDir = if (cleanRel != null) {
        File(storageRoot, cleanRel)
    } else {
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "CryptoBear/$safeFallback")
    }
    targetRootDir.mkdirs()

    val displayPath = cleanRel?.let { "$it/" } ?: "Downloads/CryptoBear/$safeFallback/"

    ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
            val rawName = entry.name.trimStart('/')
            if (rawName.isNotEmpty() && !rawName.contains("..")) {
                if (entry.isDirectory || rawName.endsWith("/")) {
                    File(targetRootDir, rawName.trimEnd('/')).mkdirs()
                } else {
                    val lastSlash = rawName.lastIndexOf('/')
                    val subDir = if (lastSlash > 0) rawName.substring(0, lastSlash) else ""
                    val fileName = if (lastSlash >= 0) rawName.substring(lastSlash + 1) else rawName
                    if (fileName.isNotEmpty()) {
                        val data = zis.readBytes()
                        val writtenDirect = runCatching {
                            val subTarget = if (subDir.isEmpty()) targetRootDir else File(targetRootDir, subDir).apply { mkdirs() }
                            File(subTarget, fileName).writeBytes(data)
                            true
                        }.getOrDefault(false)

                        if (!writtenDirect) {
                            saveToDownloadsSubfolder(
                                context = context,
                                subFolder = if (subDir.isEmpty()) "CryptoBear/$safeFallback" else "CryptoBear/$safeFallback/$subDir",
                                fileName = fileName,
                                bytes = data
                            )
                        }
                        count++
                    }
                }
            }
            zis.closeEntry()
            entry = zis.nextEntry
        }
    }
    return count to displayPath
}

private fun saveToDownloadsSubfolder(context: Context, subFolder: String, fileName: String, bytes: ByteArray) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$subFolder")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        }
    } else {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), subFolder).apply { mkdirs() }
        File(dir, fileName).writeBytes(bytes)
    }
}
