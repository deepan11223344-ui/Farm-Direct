package com.agon.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val FarmDarkColorScheme = darkColorScheme(
    primary = Green80,
    onPrimary = Green20,
    primaryContainer = Green30,
    onPrimaryContainer = Green90,
    secondary = Brown80,
    onSecondary = Brown20,
    secondaryContainer = Brown30,
    onSecondaryContainer = Brown90,
    tertiary = Blue80,
    onTertiary = Blue20,
    tertiaryContainer = Blue30,
    onTertiaryContainer = Blue90,
    error = Red80,
    onError = Red10,
    errorContainer = Red40,
    onErrorContainer = Red90,
    background = NeutralGrey10,
    onBackground = NeutralGrey90,
    surface = NeutralGrey10,
    onSurface = NeutralGrey90,
    surfaceVariant = NeutralGrey30,
    onSurfaceVariant = NeutralGrey80,
    outline = NeutralGrey60,
    outlineVariant = NeutralGrey30,
    scrim = NeutralGrey10,
    inverseSurface = NeutralGrey90,
    inverseOnSurface = NeutralGrey20,
    inversePrimary = Green40,
    surfaceTint = Green80,
)

private val FarmLightColorScheme = lightColorScheme(
    primary = Green40,
    onPrimary = Green99,
    primaryContainer = Green90,
    onPrimaryContainer = Green10,
    secondary = Brown40,
    onSecondary = Brown99,
    secondaryContainer = Brown90,
    onSecondaryContainer = Brown10,
    tertiary = Blue40,
    onTertiary = Blue90,
    tertiaryContainer = Blue90,
    onTertiaryContainer = Blue10,
    error = Red40,
    onError = Red90,
    errorContainer = Red90,
    onErrorContainer = Red10,
    background = NeutralGrey99,
    onBackground = NeutralGrey10,
    surface = NeutralGrey99,
    onSurface = NeutralGrey10,
    surfaceVariant = NeutralGrey95,
    onSurfaceVariant = NeutralGrey40,
    outline = NeutralGrey50,
    outlineVariant = NeutralGrey80,
    scrim = NeutralGrey10,
    inverseSurface = NeutralGrey20,
    inverseOnSurface = NeutralGrey95,
    inversePrimary = Green80,
    surfaceTint = Green40,
)

@Composable
fun AgonAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FarmDarkColorScheme
        else -> FarmLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FarmTypography,
        content = content,
    )
}
