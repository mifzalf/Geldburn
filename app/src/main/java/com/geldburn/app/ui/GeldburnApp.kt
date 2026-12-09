package com.geldburn.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.geldburn.app.R
import com.geldburn.app.ui.overview.OverviewScreen

internal val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extra_bold, FontWeight.ExtraBold),
)
internal val Manrope = FontFamily(Font(R.font.manrope_regular))
internal val Paper = Color(0xFFF3F0DE)
internal val Ink = Color(0xFF332936)
internal val Purple = Color(0xFF9162BA)
internal val Yellow = Color(0xFFFFC400)

@Composable
internal fun GeldburnApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences by remember { com.geldburn.app.data.PreferencesStore(context) }.values.collectAsState(initial = null)
    if (preferences == null) return
    val dark = preferences!!.theme == "Gelap" || (preferences!!.theme == "Ikuti sistem" && androidx.compose.foundation.isSystemInDarkTheme())
    val base = Typography()
    MaterialTheme(
        colorScheme = if (dark) androidx.compose.material3.darkColorScheme(primary = Color(0xFFD4B2EC), background = Color(0xFF29242D), surface = Color(0xFF29242D), onSurface = Color(0xFFF3F0DE)) else lightColorScheme(
            primary = Color(0xFF72509A), onPrimary = Color.White,
            background = Paper, onBackground = Ink,
            surface = Paper, onSurface = Ink,
            surfaceVariant = Color(0xFFE7DFC3), onSurfaceVariant = Ink,
        ),
        typography = base.copy(
            bodyLarge = base.bodyLarge.copy(fontFamily = Nunito, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
            bodyMedium = base.bodyMedium.copy(fontFamily = Nunito, letterSpacing = 0.sp),
            bodySmall = base.bodySmall.copy(fontFamily = Nunito, letterSpacing = 0.sp),
            titleLarge = base.titleLarge.copy(fontFamily = Nunito, fontSize = 18.sp, letterSpacing = (-0.45).sp, fontWeight = FontWeight.ExtraBold),
            titleMedium = base.titleMedium.copy(fontFamily = Nunito, fontSize = 18.sp, letterSpacing = (-0.45).sp, fontWeight = FontWeight.ExtraBold),
            labelLarge = base.labelLarge.copy(fontFamily = Nunito, letterSpacing = 0.sp, fontWeight = FontWeight.ExtraBold),
        ),
    ) { AppLock(preferences!!.locked) { OverviewScreen() } }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun GeldburnPreview() { GeldburnApp() }
