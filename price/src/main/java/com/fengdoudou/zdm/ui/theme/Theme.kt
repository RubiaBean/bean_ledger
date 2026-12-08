package com.fengdoudou.zdm.ui.theme

import android.app.Activity
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ZdmColors {
    val Red = Color(0xFFE23B2F)
    val RedDark = Color(0xFFB42318)
    val RedSoft = Color(0xFFFFF1EF)
    val Ink = Color(0xFF1C1917)
    val Muted = Color(0xFF8A817C)
    val Line = Color(0xFFE7E1DB)
    val Bg = Color(0xFFF6F3F0)
    val Card = Color(0xFFFFFFFF)
    val Good = Color(0xFF0E8A4B)
    val GoodSoft = Color(0xFFE7F6EE)
    val Amber = Color(0xFFB86E00)
    val AmberSoft = Color(0xFFFFF6E8)
    val Blue = Color(0xFF2F5D8C)
    val BlueSoft = Color(0xFFE7F0F8)
}

@Composable
fun ZdmTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    val scheme = lightColorScheme(
        primary = ZdmColors.Red,
        onPrimary = Color.White,
        secondary = ZdmColors.RedDark,
        onSecondary = Color.White,
        background = ZdmColors.Bg,
        surface = ZdmColors.Card,
        onBackground = ZdmColors.Ink,
        onSurface = ZdmColors.Ink,
        onSurfaceVariant = ZdmColors.Muted,
        outline = ZdmColors.Line,
        error = ZdmColors.Red,
        onError = Color.White,
    )
    SideEffect {
        val activity = view.context as? Activity ?: return@SideEffect
        (activity as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                ZdmColors.Card.toArgb(),
                ZdmColors.Card.toArgb(),
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.window.isNavigationBarContrastEnforced = false
        }
        @Suppress("DEPRECATION")
        activity.window.navigationBarColor = ZdmColors.Card.toArgb()
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = ZdmColors.Ink),
            titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ZdmColors.Ink),
            bodyLarge = TextStyle(fontSize = 16.sp, color = ZdmColors.Ink),
            bodyMedium = TextStyle(fontSize = 14.sp, color = ZdmColors.Ink),
            labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
        ),
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
