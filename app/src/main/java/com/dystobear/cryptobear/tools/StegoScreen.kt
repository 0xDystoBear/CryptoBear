package com.dystobear.cryptobear.tools

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import java.nio.ByteBuffer
import java.security.SecureRandom

@Composable
fun StegoScreen(colors: ColorScheme, activeAlgorithm: BearCipherAlgo) {
    val context = LocalContext.current
    var modeTab by remember { mutableIntStateOf(0) }

    var carrierUri by remember { mutableStateOf<Uri?>(null) }
    var carrierName by remember { mutableStateOf("") }
    var addDecoy by remember { mutableStateOf(false) }

    var secretText by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedName by remember { mutableStateOf("") }

    var decoyPassword by remember { mutableStateOf("") }
    var decoyMessage by remember { mutableStateOf("") }

    var authMethod by remember { mutableStateOf(BearAuthMethod.PASSWORD) }
    var password by remember { mutableStateOf("") }
    var usbKeyBytes by remember { mutableStateOf<ByteArray?>(null) }
    var usbKeyName by remember { mutableStateOf("") }
    var selectedCbearKey by remember { mutableStateOf<CbearKeyItem?>(null) }

    var extractedText by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("") }
    var pickerTarget by remember { mutableIntStateOf(0) }
    var showConfirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = BearStrings.tr("desc_stego_sub"),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = colors.onSurface.copy(alpha = 0.8f)
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = modeTab == 0,
                onClick = { modeTab = 0; statusText = ""; extractedText = "" },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                icon = { Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text(BearStrings.tr("btn_hide"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            SegmentedButton(
                selected = modeTab == 1,
                onClick = { modeTab = 1; statusText = ""; extractedText = "" },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                icon = { Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) }
            ) {
                Text(BearStrings.tr("btn_reveal"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Button(
            onClick = { pickerTarget = 1 },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(Icons.Default.Image, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = carrierName.ifEmpty { BearStrings.tr("stego_carrier") },
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        if (modeTab == 0) {
            OutlinedTextField(
                value = secretText,
                onValueChange = { secretText = it },
                label = { Text(BearStrings.tr("stego_msg_label"), fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 95.dp)
            )

            OutlinedButton(
                onClick = { pickerTarget = 2 },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (attachedName.isEmpty()) BearStrings.tr("stego_attach_file") else "✓ $attachedName",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().clickable { addDecoy = !addDecoy },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = addDecoy, onCheckedChange = { addDecoy = it })
                Text(
                    text = BearStrings.tr("stego_decoy_check"),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = colors.onSurface
                )
            }
            if (addDecoy) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BearPasswordField(
                            value = decoyPassword,
                            onValueChange = { decoyPassword = it },
                            label = BearStrings.tr("stego_decoy_pass")
                        )
                        OutlinedTextField(
                            value = decoyMessage,
                            onValueChange = { decoyMessage = it },
                            placeholder = {
                                Text(
                                    text = BearStrings.tr("stego_decoy_hint"),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 95.dp)
                        )
                    }
                }
            }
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

        if (modeTab == 0) {
            Button(
                onClick = {
                    val cUri = carrierUri ?: run {
                        statusText = BearStrings.tr("stego_err_no_carrier")
                        return@Button
                    }
                    val carrierBytes = context.contentResolver.openInputStream(cUri)?.use { it.readBytes() } ?: return@Button
                    val fBytes = attachedUri?.let { context.contentResolver.openInputStream(it)?.use { s -> s.readBytes() } } ?: ByteArray(0)
                    if (secretText.isBlank() && fBytes.isEmpty()) {
                        statusText = BearStrings.tr("stego_err_empty_payload")
                        return@Button
                    }
                    val realPayload = packStegoPayload(
                        text = secretText,
                        hasFile = attachedUri != null && fBytes.isNotEmpty(),
                        fileName = attachedName,
                        fileData = fBytes
                    )

                    BearAuthHelper.encrypt(
                        context = context,
                        method = authMethod,
                        plainData = realPayload,
                        password = password,
                        usbKeyBytes = usbKeyBytes,
                        cbearKey = selectedCbearKey,
                        algo = activeAlgorithm,
                        onSuccess = { realCipher ->
                            val decoyCipher = if (addDecoy && decoyPassword.isNotEmpty()) {
                                val dPayload = packStegoPayload(decoyMessage, false, "", ByteArray(0))
                                CryptoEngine.encryptWithPassword(dPayload, decoyPassword, activeAlgorithm)
                            } else {
                                ByteArray(128).also { SecureRandom().nextBytes(it) }
                            }
                            val dualContainer = packDualSlots(realCipher, decoyCipher)
                            val stegoResult = StegoEngine.embedData(carrierBytes, dualContainer)
                            saveToDownloads(context, "stego_$carrierName", stegoResult)
                            statusText = BearStrings.tr("stego_status_created")
                        },
                        onError = { err -> statusText = "Error: $err" }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(BearStrings.tr("btn_hide"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }

        if (modeTab == 1) {
            Button(
                onClick = {
                    val cUri = carrierUri ?: run {
                        statusText = BearStrings.tr("stego_err_no_carrier")
                        return@Button
                    }
                    val carrierBytes = context.contentResolver.openInputStream(cUri)?.use { it.readBytes() } ?: return@Button
                    try {
                        val rawEmbedded = StegoEngine.extractData(carrierBytes)
                        val (slotA, slotB) = unpackDualSlots(rawEmbedded)

                        val handlePlain: (ByteArray) -> Unit = { decrypted ->
                            val (msg, hasFile, fName, fData) = unpackStegoPayload(decrypted)
                            val sb = StringBuilder()
                            if (msg.isNotEmpty()) sb.append(msg)
                            if (hasFile && fData.isNotEmpty()) {
                                saveToDownloads(context, fName, fData)
                                if (sb.isNotEmpty()) sb.append("\n\n")
                                sb.append("${BearStrings.tr("stego_status_extracted_file")}: $fName")
                            }
                            extractedText = sb.toString()
                            statusText = BearStrings.tr("stego_status_revealed")
                        }

                        BearAuthHelper.decrypt(
                            context = context,
                            method = authMethod,
                            cipherData = slotA,
                            password = password,
                            usbKeyBytes = usbKeyBytes,
                            cbearKey = selectedCbearKey,
                            onSuccess = handlePlain,
                            onError = {
                                BearAuthHelper.decrypt(
                                    context = context,
                                    method = authMethod,
                                    cipherData = slotB,
                                    password = password,
                                    usbKeyBytes = usbKeyBytes,
                                    cbearKey = selectedCbearKey,
                                    onSuccess = handlePlain,
                                    onError = { err -> statusText = "Error: $err" }
                                )
                            }
                        )
                    } catch (e: Exception) {
                        statusText = "Error: ${e.message}"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(BearStrings.tr("btn_reveal"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }

        if (extractedText.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.primary)
            ) {
                Text(
                    text = extractedText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = colors.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (statusText.isNotEmpty()) {
            Text(statusText, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = colors.primary)
        }

        if (carrierUri != null || secretText.isNotEmpty() || attachedUri != null || extractedText.isNotEmpty() || statusText.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                OutlinedButton(onClick = { showConfirmClear = true }, shape = RoundedCornerShape(8.dp)) {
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
            text = { Text(BearStrings.tr("stego_confirm_clear"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    carrierUri = null
                    carrierName = ""
                    secretText = ""
                    attachedUri = null
                    attachedName = ""
                    decoyPassword = ""
                    decoyMessage = ""
                    password = ""
                    extractedText = ""
                    statusText = ""
                    showConfirmClear = false
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (pickerTarget != 0) {
        BearFilePickerDialog(colors = colors, onDismiss = { pickerTarget = 0 }) { uri ->
            if (pickerTarget == 1) {
                carrierUri = uri
                carrierName = queryFileName(context, uri)
            } else {
                attachedUri = uri
                attachedName = queryFileName(context, uri)
            }
        }
    }
}

private data class UnpackedStego(val text: String, val hasFile: Boolean, val fileName: String, val fileData: ByteArray) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as UnpackedStego

        if (hasFile != other.hasFile) return false
        if (text != other.text) return false
        if (fileName != other.fileName) return false
        if (!fileData.contentEquals(other.fileData)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = hasFile.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + fileData.contentHashCode()
        return result
    }
}

private fun packDualSlots(slotA: ByteArray, slotB: ByteArray): ByteArray {
    val buf = ByteBuffer.allocate(8 + slotA.size + slotB.size)
    buf.putInt(slotA.size)
    buf.put(slotA)
    buf.putInt(slotB.size)
    buf.put(slotB)
    return buf.array()
}

private fun unpackDualSlots(raw: ByteArray): Pair<ByteArray, ByteArray> {
    val buf = ByteBuffer.wrap(raw)
    val lenA = buf.int
    val a = ByteArray(lenA).also { buf.get(it) }
    val lenB = buf.int
    val b = ByteArray(lenB).also { buf.get(it) }
    return a to b
}

private fun packStegoPayload(text: String, hasFile: Boolean, fileName: String, fileData: ByteArray): ByteArray {
    val textBytes = text.toByteArray(Charsets.UTF_8)
    val nameBytes = fileName.toByteArray(Charsets.UTF_8)
    val buf = ByteBuffer.allocate(4 + textBytes.size + 1 + 4 + nameBytes.size + fileData.size)
    buf.putInt(textBytes.size)
    buf.put(textBytes)
    buf.put(if (hasFile) 1.toByte() else 0.toByte())
    buf.putInt(nameBytes.size)
    buf.put(nameBytes)
    buf.put(fileData)
    return buf.array()
}

private fun unpackStegoPayload(raw: ByteArray): UnpackedStego {
    val buf = ByteBuffer.wrap(raw)
    val textLen = buf.int
    val text = ByteArray(textLen).also { buf.get(it) }.toString(Charsets.UTF_8)
    val hasFile = buf.get() == 1.toByte()
    val nameLen = buf.int
    val name = ByteArray(nameLen).also { buf.get(it) }.toString(Charsets.UTF_8)
    val data = ByteArray(buf.remaining()).also { buf.get(it) }
    return UnpackedStego(text, hasFile, name, data)
}
