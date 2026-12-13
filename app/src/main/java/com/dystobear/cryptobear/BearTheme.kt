package com.dystobear.cryptobear

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class BearSection {
    HOME, SANITIZER, SCANNER, STEGO, VAULT, LOCKER, KEYS, SETTINGS, HELP, ABOUT
}

enum class BearTheme(val labelKey: String) {
    LIGHT("theme_light"),
    DARK("theme_dark"),
    NEON_GREEN("theme_neon_green"),
    NEON_BLUE("theme_neon_blue"),
    NEON_RED("theme_neon_red")
}

fun getBearColorScheme(theme: BearTheme): ColorScheme {
    return when (theme) {
        BearTheme.LIGHT -> lightColorScheme(
            primary = Color(0xFF0969DA),
            secondary = Color(0xFF374151),
            tertiary = Color(0xFF374151),
            background = Color(0xFFF8FAFC),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF1F5F9),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = Color.White,
            onBackground = Color(0xFF111827),
            onSurface = Color(0xFF111827),
            onSurfaceVariant = Color(0xFF374151),
            outline = Color(0xFFCBD5E1)
        )
        BearTheme.DARK -> darkColorScheme(
            primary = Color(0xFFE6EDF3),
            secondary = Color(0xFF8B949E),
            tertiary = Color(0xFF9CA3AF),
            background = Color(0xFF0D1117),
            surface = Color(0xFF161B22),
            surfaceVariant = Color(0xFF21262D),
            onPrimary = Color(0xFF0D1117),
            onBackground = Color(0xFFE6EDF3),
            onSurface = Color(0xFFE6EDF3),
            onSurfaceVariant = Color(0xFF9CA3AF),
            outline = Color(0xFF30363D)
        )
        BearTheme.NEON_GREEN -> darkColorScheme(
            primary = Color(0xFF00FF41),
            secondary = Color(0xFF00B32C),
            tertiary = Color(0xFF6EE7B7),
            background = Color(0xFF050805),
            surface = Color(0xFF0B120B),
            surfaceVariant = Color(0xFF111D11),
            onPrimary = Color(0xFF050805),
            onBackground = Color(0xFFD0FFD6),
            onSurface = Color(0xFFD0FFD6),
            outline = Color(0xFF00FF41)
        )
        BearTheme.NEON_BLUE -> darkColorScheme(
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFF0091EA),
            tertiary = Color(0xFF7DD3FC),
            background = Color(0xFF060B12),
            surface = Color(0xFF0D1520),
            surfaceVariant = Color(0xFF132030),
            onPrimary = Color(0xFF060B12),
            onBackground = Color(0xFFE0F7FA),
            onSurface = Color(0xFFE0F7FA),
            outline = Color(0xFF00E5FF)
        )
        BearTheme.NEON_RED -> darkColorScheme(
            primary = Color(0xFFFF1E42),
            secondary = Color(0xFFB00020),
            tertiary = Color(0xFFFCA5A5),
            background = Color(0xFF0D0507),
            surface = Color(0xFF170A0D),
            surfaceVariant = Color(0xFF240F14),
            onPrimary = Color.White,
            onBackground = Color(0xFFFFEBEE),
            onSurface = Color(0xFFFFEBEE),
            outline = Color(0xFFFF1E42)
        )
    }
}
