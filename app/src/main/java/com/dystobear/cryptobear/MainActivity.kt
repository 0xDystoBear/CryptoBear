package com.dystobear.cryptobear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity
import com.dystobear.cryptobear.i18n.BearLanguage
import com.dystobear.cryptobear.i18n.BearStrings
import com.dystobear.cryptobear.screens.*
import com.dystobear.cryptobear.tools.*
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                VaultStateManager.enforceBootRelock(context)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VaultStateManager.enforceBootRelock(this)
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
        setContent {
            CryptoBearApp()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CryptoBearApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cryptobear_prefs", Context.MODE_PRIVATE) }
    val systemDark = isSystemInDarkTheme()

    LaunchedEffect(Unit) {
        prefs.getString("saved_lang", null)?.let { code ->
            BearLanguage.entries.firstOrNull { it.name == code }?.let { BearStrings.currentLang = it }
        }
        prefs.getString("saved_algo", null)?.let { code ->
            BearCipherAlgo.entries.firstOrNull { it.name == code }?.let { CryptoEngine.activeAlgorithm = it }
        }
    }

    var currentTheme by remember {
        val saved = prefs.getString("saved_theme", null)?.let { name ->
            BearTheme.entries.firstOrNull { it.name == name }
        }
        mutableStateOf(saved ?: if (systemDark) BearTheme.DARK else BearTheme.LIGHT)
    }
    var currentAlgo by remember {
        val saved = prefs.getString("saved_algo", null)?.let { name ->
            BearCipherAlgo.entries.firstOrNull { it.name == name }
        }
        mutableStateOf(saved ?: CryptoEngine.activeAlgorithm)
    }
    var currentSection by remember { mutableStateOf(BearSection.HOME) }
    var isUnlocked by remember { mutableStateOf(!AppLockManager.isLockEnabled(context)) }

    val activeLang = BearStrings.currentLang
    LaunchedEffect(activeLang) {
        prefs.edit { putString("saved_lang", activeLang.name) }
    }

    val colors = getBearColorScheme(currentTheme)
    val isRtl = activeLang == BearLanguage.AR || activeLang == BearLanguage.FA

    CompositionLocalProvider(LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = colors) {
            if (!isUnlocked) {
                AppLockGateScreen(colors = colors, onUnlocked = { isUnlocked = true })
                return@MaterialTheme
            }

            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()

            BackHandler(enabled = drawerState.isOpen || currentSection != BearSection.HOME) {
                if (drawerState.isOpen) {
                    scope.launch { drawerState.close() }
                } else {
                    currentSection = BearSection.HOME
                }
            }
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = colors.surface,
                        drawerContentColor = colors.onSurface
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BearPawIcon(tint = colors.primary, modifier = Modifier.size(22.dp))
                                Text("CryptoBear", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.primary)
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

                        HorizontalDivider(color = colors.outline.copy(alpha = 0.3f))
                        Spacer(Modifier.height(6.dp))

                        val menuItems = listOf(
                            Triple(BearSection.HOME, "sec_home", Icons.Default.Home),
                            Triple(BearSection.SANITIZER, "sec_sanitizer", Icons.Default.PhotoCamera),
                            Triple(BearSection.SCANNER, "sec_scanner", Icons.Default.ImageSearch),
                            Triple(BearSection.STEGO, "sec_stego", Icons.Default.VisibilityOff),
                            Triple(BearSection.VAULT, "sec_vault", Icons.Default.DoorSliding),
                            Triple(BearSection.LOCKER, "sec_locker", Icons.Default.EnhancedEncryption),
                            Triple(BearSection.KEYS, "sec_keys", Icons.Default.Key),
                            Triple(BearSection.SETTINGS, "sec_settings", Icons.Default.Settings),
                            Triple(BearSection.HELP, "sec_help", Icons.AutoMirrored.Filled.MenuBook),
                            Triple(BearSection.ABOUT, "sec_about", Icons.Default.Info)
                        )

                        menuItems.forEach { (section, labelKey, icon) ->
                            NavigationDrawerItem(
                                icon = { Icon(icon, contentDescription = null) },
                                label = { Text(BearStrings.tr(labelKey), fontFamily = FontFamily.Monospace, fontSize = 13.sp) },
                                selected = currentSection == section,
                                onClick = {
                                    currentSection = section
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            if (section == BearSection.HOME || section == BearSection.KEYS) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 16.dp),
                                    color = colors.outline.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }
            ) {
                Scaffold(
                    containerColor = colors.background,
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                if (currentSection == BearSection.HOME) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BearPawIcon(tint = colors.primary, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = "CryptoBear",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = colors.primary
                                        )
                                        BearPawIcon(tint = colors.primary, modifier = Modifier.size(20.dp))
                                    }
                                } else {
                                    Text(
                                        text = BearStrings.tr(sectionKey(currentSection)),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = colors.primary
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = colors.primary)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = colors.surface,
                                titleContentColor = colors.primary
                            )
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (currentSection) {
                            BearSection.HOME -> HomeScreen(colors = colors, onSelectSection = { currentSection = it })
                            BearSection.SANITIZER -> SanitizerScreen(colors = colors)
                            BearSection.SCANNER -> ScannerScreen(colors = colors)
                            BearSection.STEGO -> StegoScreen(colors = colors, activeAlgorithm = currentAlgo)
                            BearSection.VAULT -> VaultScreen(colors = colors, activeAlgorithm = currentAlgo)
                            BearSection.LOCKER -> LockerScreen(colors = colors, activeAlgorithm = currentAlgo)
                            BearSection.KEYS -> KeysScreen(colors = colors)
                            BearSection.SETTINGS -> SettingsScreen(
                                colors = colors,
                                currentTheme = currentTheme,
                                onThemeChange = {
                                    currentTheme = it
                                    prefs.edit { putString("saved_theme", it.name) }
                                },
                                currentAlgo = currentAlgo,
                                onAlgoChange = {
                                    currentAlgo = it
                                    CryptoEngine.activeAlgorithm = it
                                    prefs.edit { putString("saved_algo", it.name) }
                                }
                            )
                            BearSection.HELP -> HelpScreen(colors = colors)
                            BearSection.ABOUT -> AboutScreen(colors = colors)
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun AppLockGateScreen(colors: ColorScheme, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    var pass by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BearPawIcon(tint = colors.primary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("CryptoBear", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = colors.primary)
            Spacer(Modifier.height(4.dp))
            Text(BearStrings.tr("lock_title"), fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = colors.onSurface.copy(alpha = 0.75f))
            Spacer(Modifier.height(20.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BearPasswordField(
                        value = pass,
                        onValueChange = { pass = it; errorText = "" },
                        label = BearStrings.tr("auth_pass_label")
                    )
                    Button(
                        onClick = {
                            val blob = AppLockManager.getVerificationBlob(context)
                            try {
                                if (blob != null && CryptoEngine.decryptWithPassword(blob, pass).toString(Charsets.UTF_8) == "CRYPTOBEAR_UNLOCK_OK") {
                                    onUnlocked()
                                } else {
                                    errorText = BearStrings.tr("vault_err_wrong_creds")
                                }
                            } catch (_: Exception) {
                                errorText = BearStrings.tr("vault_err_wrong_creds")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(BearStrings.tr("lock_unlock"), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    if (errorText.isNotEmpty()) {
                        Text(errorText, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun sectionKey(section: BearSection): String = when (section) {
    BearSection.HOME -> "sec_home"
    BearSection.SANITIZER -> "sec_sanitizer"
    BearSection.SCANNER -> "sec_scanner"
    BearSection.STEGO -> "sec_stego"
    BearSection.VAULT -> "sec_vault"
    BearSection.LOCKER -> "sec_locker"
    BearSection.KEYS -> "sec_keys"
    BearSection.SETTINGS -> "sec_settings"
    BearSection.HELP -> "sec_help"
    BearSection.ABOUT -> "sec_about"
}
