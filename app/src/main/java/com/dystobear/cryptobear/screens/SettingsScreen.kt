package com.dystobear.cryptobear.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.dystobear.cryptobear.*
import com.dystobear.cryptobear.i18n.BearLanguage
import com.dystobear.cryptobear.i18n.BearStrings

object AppLockManager {
    private const val PREFS = "cryptobear_applock"
    private const val KEY_ENABLED = "lock_enabled"
    private const val KEY_BLOB = "lock_verify_blob"

    fun isLockEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun enableLock(context: Context, verificationBlob: ByteArray) {
        val b64 = android.util.Base64.encodeToString(verificationBlob, android.util.Base64.NO_WRAP)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_ENABLED, true)
            putString(KEY_BLOB, b64)
        }
    }

    fun getVerificationBlob(context: Context): ByteArray? {
        val b64 = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_BLOB, null) ?: return null
        return android.util.Base64.decode(b64, android.util.Base64.NO_WRAP)
    }

    fun disableLock(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_ENABLED, false)
            remove(KEY_BLOB)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    colors: ColorScheme,
    currentTheme: BearTheme,
    onThemeChange: (BearTheme) -> Unit,
    currentAlgo: BearCipherAlgo,
    onAlgoChange: (BearCipherAlgo) -> Unit
) {
    val context = LocalContext.current
    var lockEnabled by remember { mutableStateOf(AppLockManager.isLockEnabled(context)) }
    var showLockDialog by remember { mutableStateOf(false) }

    var langExpanded by remember { mutableStateOf(false) }
    var themeExpanded by remember { mutableStateOf(false) }
    var algoExpanded by remember { mutableStateOf(false) }
    var disguiseExpanded by remember { mutableStateOf(false) }
    var selectedDisguise by remember { mutableStateOf(CamouflageManager.getCurrentDisguise(context)) }

    var savedCustom by remember { mutableStateOf(CryptoEngine.customScheme) }
    var showCreateCustomDialog by remember { mutableStateOf(false) }
    var showDeleteCustomConfirm by remember { mutableStateOf(false) }

    fun themeLabel(mode: BearTheme): String = when (mode) {
        BearTheme.LIGHT -> BearStrings.tr("theme_light")
        BearTheme.DARK -> BearStrings.tr("theme_dark")
        BearTheme.NEON_GREEN -> BearStrings.tr("theme_neon_green")
        BearTheme.NEON_BLUE -> BearStrings.tr("theme_neon_blue")
        BearTheme.NEON_RED -> BearStrings.tr("theme_neon_red")
    }

    fun disguiseLabel(d: AppDisguise): String = BearStrings.tr(d.labelKey)

    fun algoLabel(algo: BearCipherAlgo): String = when (algo) {
        BearCipherAlgo.AES_GCM -> "AES-256-GCM"
        BearCipherAlgo.CHACHA20 -> "ChaCha20-Poly1305"
        BearCipherAlgo.AES_CTR_HMAC -> "AES-256-CTR + HMAC-SHA512"
        BearCipherAlgo.AES_CBC_HMAC -> "AES-256-CBC + HMAC-SHA256"
        BearCipherAlgo.CASCADE -> "Cascada (AES-GCM + ChaCha20)"
        BearCipherAlgo.TRIPLE_CASCADE -> "Triple Cascada (AES + ChaCha20 + CTR)"
        BearCipherAlgo.CUSTOM -> savedCustom?.name ?: BearStrings.tr("set_algo_custom")
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BearStrings.tr("set_applock"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.primary)
                Text(
                    text = if (lockEnabled) BearStrings.tr("set_applock_on") else BearStrings.tr("set_applock_off"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = colors.onSurface.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { showLockDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(6.dp)) {
                    Icon(if (lockEnabled) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(text = if (lockEnabled) BearStrings.tr("set_applock_off") else BearStrings.tr("set_applock"), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BearStrings.tr("set_algo"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.primary)
                ExposedDropdownMenuBox(expanded = algoExpanded, onExpandedChange = { algoExpanded = !algoExpanded }) {
                    OutlinedTextField(
                        value = algoLabel(currentAlgo),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = algoExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = algoExpanded, onDismissRequest = { algoExpanded = false }) {
                        BearCipherAlgo.entries.filter { it != BearCipherAlgo.CUSTOM || savedCustom != null }.forEach { algo ->
                            DropdownMenuItem(
                                text = { Text(algoLabel(algo), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                                onClick = {
                                    CryptoEngine.activeAlgorithm = algo
                                    onAlgoChange(algo)
                                    algoExpanded = false
                                }
                            )
                        }
                    }
                }
                if (savedCustom == null) {
                    OutlinedButton(
                        onClick = { showCreateCustomDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(BearStrings.tr("set_algo_create"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${BearStrings.tr("set_algo_custom_saved")}: ${savedCustom!!.name}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = colors.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showDeleteCustomConfirm = true }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BearStrings.tr("set_lang"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.primary)
                ExposedDropdownMenuBox(expanded = langExpanded, onExpandedChange = { langExpanded = !langExpanded }) {
                    OutlinedTextField(
                        value = BearStrings.currentLang.nativeName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = langExpanded, onDismissRequest = { langExpanded = false }) {
                        BearLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = { Text(lang.nativeName, fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                                onClick = {
                                    BearStrings.currentLang = lang
                                    langExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BearStrings.tr("set_theme"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.primary)
                ExposedDropdownMenuBox(expanded = themeExpanded, onExpandedChange = { themeExpanded = !themeExpanded }) {
                    OutlinedTextField(
                        value = themeLabel(currentTheme),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = themeExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = themeExpanded, onDismissRequest = { themeExpanded = false }) {
                        BearTheme.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(themeLabel(mode), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                                onClick = {
                                    onThemeChange(mode)
                                    themeExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(BearStrings.tr("set_disguise"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.primary)
                ExposedDropdownMenuBox(expanded = disguiseExpanded, onExpandedChange = { disguiseExpanded = !disguiseExpanded }) {
                    OutlinedTextField(
                        value = disguiseLabel(selectedDisguise),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = disguiseExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = disguiseExpanded, onDismissRequest = { disguiseExpanded = false }) {
                        AppDisguise.entries.forEach { disguise ->
                            DropdownMenuItem(
                                text = { Text(disguiseLabel(disguise), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                                onClick = {
                                    selectedDisguise = disguise
                                    CamouflageManager.applyDisguise(context, disguise)
                                    disguiseExpanded = false
                                    Toast.makeText(context, "${BearStrings.tr("set_disguise_toast")}: ${disguiseLabel(disguise)}", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    if (showCreateCustomDialog) {
        var customName by remember { mutableStateOf("") }
        var useSha512 by remember { mutableStateOf(true) }
        var iterations by remember { mutableIntStateOf(300_000) }
        var useAesGcm by remember { mutableStateOf(true) }
        var useChaCha by remember { mutableStateOf(true) }
        var useCtrHmac by remember { mutableStateOf(false) }
        var useCbcHmac by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateCustomDialog = false },
            title = { Text(BearStrings.tr("set_custom_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(BearStrings.tr("set_custom_name"), fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(BearStrings.tr("set_custom_kdf"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = useSha512, onClick = { useSha512 = true }, label = { Text("SHA-512", fontSize = 11.sp) })
                        FilterChip(selected = !useSha512, onClick = { useSha512 = false }, label = { Text("SHA-256", fontSize = 11.sp) })
                    }
                    Text(BearStrings.tr("set_custom_iter"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(150_000, 300_000, 600_000).forEach { itVal ->
                            FilterChip(selected = iterations == itVal, onClick = { iterations = itVal }, label = { Text("${itVal / 1000}k", fontSize = 11.sp) })
                        }
                    }
                    Text(BearStrings.tr("set_custom_prims"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    FilterChip(selected = useAesGcm, onClick = { useAesGcm = !useAesGcm }, label = { Text("AES-256-GCM", fontSize = 11.sp) })
                    FilterChip(selected = useChaCha, onClick = { useChaCha = !useChaCha }, label = { Text("ChaCha20-Poly1305", fontSize = 11.sp) })
                    FilterChip(selected = useCtrHmac, onClick = { useCtrHmac = !useCtrHmac }, label = { Text("AES-256-CTR + HMAC-SHA512", fontSize = 11.sp) })
                    FilterChip(selected = useCbcHmac, onClick = { useCbcHmac = !useCbcHmac }, label = { Text("AES-256-CBC + HMAC-SHA256", fontSize = 11.sp) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val chosen = buildList {
                        if (useAesGcm) add(BearCipherAlgo.AES_GCM)
                        if (useChaCha) add(BearCipherAlgo.CHACHA20)
                        if (useCtrHmac) add(BearCipherAlgo.AES_CTR_HMAC)
                        if (useCbcHmac) add(BearCipherAlgo.AES_CBC_HMAC)
                    }.ifEmpty { listOf(BearCipherAlgo.AES_GCM) }
                    val scheme = CustomCipherScheme(
                        customName.trim().ifEmpty { BearStrings.tr("set_algo_custom") },
                        useSha512,
                        iterations,
                        chosen
                    )
                    CryptoEngine.customScheme = scheme
                    CryptoEngine.activeAlgorithm = BearCipherAlgo.CUSTOM
                    savedCustom = scheme
                    onAlgoChange(BearCipherAlgo.CUSTOM)
                    showCreateCustomDialog = false
                }) { Text(BearStrings.tr("btn_save"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCustomDialog = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }
    if (showDeleteCustomConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCustomConfirm = false },
            title = { Text(BearStrings.tr("confirm_title"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
            text = { Text(BearStrings.tr("set_custom_delete_msg"), fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
            confirmButton = {
                Button(onClick = {
                    CryptoEngine.customScheme = null
                    savedCustom = null
                    if (currentAlgo == BearCipherAlgo.CUSTOM) {
                        CryptoEngine.activeAlgorithm = BearCipherAlgo.AES_GCM
                        onAlgoChange(BearCipherAlgo.AES_GCM)
                    }
                    showDeleteCustomConfirm = false
                }) { Text(BearStrings.tr("btn_confirm"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCustomConfirm = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }

    if (showLockDialog) {
        var lockPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text(if (lockEnabled) BearStrings.tr("set_applock_verify") else BearStrings.tr("set_applock"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp) },
            text = { BearPasswordField(value = lockPass, onValueChange = { lockPass = it }, label = BearStrings.tr("auth_pass_label")) },
            confirmButton = {
                Button(onClick = {
                    if (!lockEnabled && lockPass.isNotEmpty()) {
                        val token = CryptoEngine.encryptWithPassword("CRYPTOBEAR_UNLOCK_OK".toByteArray(), lockPass)
                        AppLockManager.enableLock(context, token)
                        lockEnabled = true
                        showLockDialog = false
                    } else if (lockEnabled) {
                        val blob = AppLockManager.getVerificationBlob(context)
                        try {
                            if (blob != null && CryptoEngine.decryptWithPassword(blob, lockPass).toString(Charsets.UTF_8) == "CRYPTOBEAR_UNLOCK_OK") {
                                AppLockManager.disableLock(context)
                                lockEnabled = false
                                showLockDialog = false
                            }
                        } catch (_: Exception) {
                            Toast.makeText(context, BearStrings.tr("vault_err_wrong_creds"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Text(BearStrings.tr("btn_save"), fontFamily = FontFamily.Monospace) }
            },
            dismissButton = {
                TextButton(onClick = { showLockDialog = false }) { Text(BearStrings.tr("btn_cancel"), fontFamily = FontFamily.Monospace) }
            }
        )
    }
}
