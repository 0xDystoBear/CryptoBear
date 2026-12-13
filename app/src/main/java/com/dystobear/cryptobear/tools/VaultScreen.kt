package com.dystobear.cryptobear.tools

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.Base64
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
import androidx.core.content.edit
import androidx.core.net.toUri
import com.dystobear.cryptobear.*
import com.dystobear.cryptobear.i18n.BearStrings
import java.io.File
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.UUID

object VaultStateManager {
    private const val PREFS = "cryptobear_vault_v2"
    private const val KEY_NAME = "vault_name"
    private const val KEY_QUOTA_GB = "vault_quota_gb"
    private const val KEY_LOCKED = "vault_is_locked"
    private const val KEY_AUTO_RELOCK = "vault_auto_relock"
    private const val KEY_KEY_ENVELOPE = "vault_key_envelope"
    private const val KEY_PUBLIC_MASTER = "vault_public_master_b64"

    private val SYSTEM_RESERVED = setOf(
        "android", "dcim", "download", "downloads", "documents", "pictures",
        "music", "movies", "alarms", "notifications", "ringtones", "podcasts",
        "audiobooks", "recordings", "data", "obb", "media", "system"
    )

    fun isReservedSystemName(name: String): Boolean =
        name.trim().lowercase() in SYSTEM_RESERVED

    fun hasVault(context: Context): Boolean =
        getVaultName(context).isNotEmpty()

    fun getVaultName(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_NAME, "") ?: ""

    fun getQuotaGb(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_QUOTA_GB, 1)

    fun isVaultLocked(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOCKED, true)

    fun isAutoRelockEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AUTO_RELOCK, true)

    fun setAutoRelock(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_AUTO_RELOCK, enabled)
        }
    }

    fun getPublicDir(context: Context): File =
        File(Environment.getExternalStorageDirectory(), getVaultName(context))

    fun getPrivateStoreDir(context: Context): File =
        File(context.filesDir, "cryptobear_vault_store").apply { mkdirs() }
    fun createVault(
        context: Context,
        name: String,
        quotaGb: Int,
        keyEnvelope: ByteArray,
        masterKeyBytes: ByteArray
    ) {
        val cleanName = name.trim()
        val masterB64 = Base64.encodeToString(masterKeyBytes, Base64.NO_WRAP)
        val envB64 = Base64.encodeToString(keyEnvelope, Base64.NO_WRAP)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString(KEY_NAME, cleanName)
            putInt(KEY_QUOTA_GB, quotaGb)
            putBoolean(KEY_LOCKED, true)
            putBoolean(KEY_AUTO_RELOCK, true)
            putString(KEY_KEY_ENVELOPE, envB64)
            putString(KEY_PUBLIC_MASTER, masterB64)
        }
        getPrivateStoreDir(context).deleteRecursively()
        getPrivateStoreDir(context).mkdirs()
    }

    fun getKeyEnvelope(context: Context): ByteArray? {
        val b64 = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_KEY_ENVELOPE, null) ?: return null
        return Base64.decode(b64, Base64.NO_WRAP)
    }

    private fun getMasterPassword(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PUBLIC_MASTER, null)

    fun lockAndHideVault(context: Context): Int {
        if (!hasVault(context)) return 0
        val masterPass = getMasterPassword(context) ?: return 0
        val pubDir = getPublicDir(context)
        val storeDir = getPrivateStoreDir(context)
        var count = 0

        if (pubDir.exists() && pubDir.isDirectory) {
            pubDir.walkTopDown().filter { it.isFile }.forEach { file ->
                val relPath = file.relativeTo(pubDir).path
                val plain = file.readBytes()
                val packed = packVaultEntry(relPath, plain)
                val encrypted = CryptoEngine.encryptWithPassword(packed, masterPass)
                File(storeDir, "${UUID.randomUUID()}.cbv").writeBytes(encrypted)
                file.delete()
                count++
            }
            pubDir.deleteRecursively()
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_LOCKED, true)
        }
        return count
    }

    fun unlockAndShowVault(context: Context): Int {
        if (!hasVault(context)) return 0
        val masterPass = getMasterPassword(context) ?: return 0
        val pubDir = getPublicDir(context).apply { mkdirs() }
        val storeDir = getPrivateStoreDir(context)
        var count = 0

        storeDir.listFiles()?.filter { it.isFile && it.name.endsWith(".cbv") }?.forEach { encFile ->
            val decrypted = CryptoEngine.decryptWithPassword(encFile.readBytes(), masterPass)
            val (relPath, plain) = unpackVaultEntry(decrypted)
            val outFile = File(pubDir, relPath)
            outFile.parentFile?.mkdirs()
            outFile.writeBytes(plain)
            encFile.delete()
            count++
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_LOCKED, false)
        }
        return count
    }

    fun destroyVault(context: Context) {
        if (hasVault(context)) {
            getPublicDir(context).deleteRecursively()
        }
        getPrivateStoreDir(context).deleteRecursively()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { clear() }
    }

    fun enforceBootRelock(context: Context) {
        if (hasVault(context) && isAutoRelockEnabled(context) && !isVaultLocked(context)) {
            lockAndHideVault(context)
        }
    }

    private fun packVaultEntry(relPath: String, data: ByteArray): ByteArray {
        val pathBytes = relPath.toByteArray(Charsets.UTF_8)
        val buf = ByteBuffer.allocate(4 + pathBytes.size + data.size)
        buf.putInt(pathBytes.size)
        buf.put(pathBytes)
        buf.put(data)
        return buf.array()
    }

    private fun unpackVaultEntry(raw: ByteArray): Pair<String, ByteArray> {
        val buf = ByteBuffer.wrap(raw)
        val len = buf.int
        val path = ByteArray(len).also { buf.get(it) }.toString(Charsets.UTF_8)
        val data = ByteArray(buf.remaining()).also { buf.get(it) }
        return path to data
    }
}
@Composable
fun VaultScreen(colors: ColorScheme, activeAlgorithm: BearCipherAlgo) {
    val context = LocalContext.current
    var hasVault by remember { mutableStateOf(VaultStateManager.hasVault(context)) }
    var vaultName by remember { mutableStateOf(VaultStateManager.getVaultName(context)) }
    var quotaGb by remember { mutableIntStateOf(VaultStateManager.getQuotaGb(context)) }
    var isLocked by remember { mutableStateOf(VaultStateManager.isVaultLocked(context)) }
    var autoRelock by remember { mutableStateOf(VaultStateManager.isAutoRelockEnabled(context)) }

    var authMethod by remember { mutableStateOf(BearAuthMethod.PASSWORD) }
    var password by remember { mutableStateOf("") }
    var usbKeyBytes by remember { mutableStateOf<ByteArray?>(null) }
    var usbKeyName by remember { mutableStateOf("") }
    var selectedCbearKey by remember { mutableStateOf<CbearKeyItem?>(null) }

    var statusText by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showConfirmDisableAuto by remember { mutableStateOf(false) }
    var showConfirmDestroy by remember { mutableStateOf(false) }

    fun hasCredentials(): Boolean = when (authMethod) {
        BearAuthMethod.PASSWORD -> password.isNotEmpty()
        BearAuthMethod.USB_KEY -> usbKeyBytes != null
        BearAuthMethod.MY_KEYS -> selectedCbearKey != null
        BearAuthMethod.BIOMETRIC -> true
    }

    fun hasAllFilesPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = BearStrings.tr("desc_vault_sub"),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = colors.onSurface.copy(alpha = 0.8f)
        )

        if (!hasAllFilesPermission()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = BearStrings.tr("vault_perm_warn"),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, "package:${context.packageName}".toUri())
                                context.startActivity(intent)
                            }
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(BearStrings.tr("vault_perm_btn"), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }
            }
        }

        Button(
            onClick = {
                if (!hasVault) {
                    if (!hasCredentials()) {
                        statusText = BearStrings.tr("vault_err_no_creds")
                    } else {
                        showCreateDialog = true
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(Icons.Default.DoorSliding, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (!hasVault) BearStrings.tr("vault_create_btn") else "$vaultName ($quotaGb GB)",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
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
        if (hasVault) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isLocked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            tint = if (isLocked) colors.primary else colors.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isLocked) BearStrings.tr("vault_state_hidden") else BearStrings.tr("vault_state_visible"),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isLocked) colors.primary else colors.secondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (autoRelock) {
                                    showConfirmDisableAuto = true
                                } else {
                                    autoRelock = true
                                    VaultStateManager.setAutoRelock(context, true)
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = autoRelock,
                            onCheckedChange = { checked ->
                                if (!checked) {
                                    showConfirmDisableAuto = true
                                } else {
                                    autoRelock = true
                                    VaultStateManager.setAutoRelock(context, true)
                                }
                            }
                        )
                        Text(
                            text = if (autoRelock) BearStrings.tr("vault_auto_active") else BearStrings.tr("vault_auto_inactive"),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = if (autoRelock) colors.primary else colors.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val moved = VaultStateManager.lockAndHideVault(context)
                    isLocked = true
                    statusText = "${BearStrings.tr("vault_status_hidden")} ($moved)"
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(BearStrings.tr("vault_encrypt_folder"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = {
                    if (!hasCredentials()) {
                        statusText = BearStrings.tr("vault_err_no_creds")
                        return@OutlinedButton
                    }
                    val envelope = VaultStateManager.getKeyEnvelope(context) ?: return@OutlinedButton
                    BearAuthHelper.decrypt(
                        context = context,
                        method = authMethod,
                        cipherData = envelope,
                        password = password,
                        usbKeyBytes = usbKeyBytes,
                        cbearKey = selectedCbearKey,
                        onSuccess = {
                            val restored = VaultStateManager.unlockAndShowVault(context)
                            isLocked = false
                            statusText = "${BearStrings.tr("vault_status_visible")} ($restored)"
                        },
                        onError = {
                            statusText = BearStrings.tr("vault_err_wrong_creds")
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(BearStrings.tr("vault_decrypt_folder"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = {
                    if (!hasCredentials()) {
                        statusText = BearStrings.tr("vault_err_no_creds")
                        return@OutlinedButton
                    }
                    val envelope = VaultStateManager.getKeyEnvelope(context) ?: return@OutlinedButton
                    BearAuthHelper.decrypt(
                        context = context,
                        method = authMethod,
                        cipherData = envelope,
                        password = password,
                        usbKeyBytes = usbKeyBytes,
                        cbearKey = selectedCbearKey,
                        onSuccess = { showConfirmDestroy = true },
                        onError = { statusText = BearStrings.tr("vault_err_wrong_creds") }
                    )
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(BearStrings.tr("vault_destroy_btn"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        if (statusText.isNotEmpty()) {
            Text(statusText, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = colors.primary)
        }
    }

    if (showCreateDialog) {
        val freeGb = remember {
            val stat = StatFs(Environment.getExternalStorageDirectory().path)
            (stat.availableBytes / (1024L * 1024L * 1024L)).toInt().coerceAtLeast(1)
        }
        var selectedGb by remember { mutableFloatStateOf((freeGb / 4f).coerceIn(1f, freeGb.toFloat())) }
        var inputName by remember { mutableStateOf("CryptoBearVault") }
        var nameError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(BearStrings.tr("vault_create_btn"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${BearStrings.tr("vault_ask_space")} (${selectedGb.toInt()} / $freeGb GB)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    )
                    Slider(
                        value = selectedGb,
                        onValueChange = { selectedGb = it },
                        valueRange = 1f..freeGb.toFloat()
                    )
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it; nameError = "" },
                        label = { Text(BearStrings.tr("vault_ask_name"), fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (nameError.isNotEmpty()) {
                        Text(nameError, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = inputName.trim()
                    if (clean.isEmpty() || clean.contains("/")) {
                        nameError = BearStrings.tr("vault_err_invalid_name")
                        return@Button
                    }
                    if (VaultStateManager.isReservedSystemName(clean)) {
                        nameError = BearStrings.tr("vault_err_system_name")
                        return@Button
                    }
                    val masterKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
                    BearAuthHelper.encrypt(
                        context = context,
                        method = authMethod,
                        plainData = masterKey,
                        password = password,
                        usbKeyBytes = usbKeyBytes,
                        cbearKey = selectedCbearKey,
                        algo = activeAlgorithm,
                        onSuccess = { envelope ->
                            VaultStateManager.createVault(context, clean, selectedGb.toInt(), envelope, masterKey)
                            VaultStateManager.unlockAndShowVault(context)
                            hasVault = true
                            vaultName = clean
                            quotaGb = selectedGb.toInt()
                            isLocked = false
                            showCreateDialog = false
                            statusText = BearStrings.tr("vault_status_created")
                        },
                        onError = { err -> nameError = "Error: $err" }
                    )
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (showConfirmDisableAuto) {
        AlertDialog(
            onDismissRequest = { showConfirmDisableAuto = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text(BearStrings.tr("vault_confirm_disable_auto"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    autoRelock = false
                    VaultStateManager.setAutoRelock(context, false)
                    showConfirmDisableAuto = false
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDisableAuto = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (showConfirmDestroy) {
        AlertDialog(
            onDismissRequest = { showConfirmDestroy = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text(BearStrings.tr("vault_confirm_destroy"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    VaultStateManager.destroyVault(context)
                    hasVault = false
                    vaultName = ""
                    isLocked = true
                    showConfirmDestroy = false
                    statusText = BearStrings.tr("vault_status_destroyed")
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDestroy = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }
}
