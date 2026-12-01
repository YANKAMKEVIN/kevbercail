package dev.kevin.kevbercail.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : crème, encre brune, indigo pour agir ; Material 3 pour les composants système. */
@Composable
fun BercailTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = BercailColors.Action,
            onPrimary = BercailColors.White,
            secondary = BercailColors.Sun,
            onSecondary = BercailColors.Ink,
            background = BercailColors.Cream,
            onBackground = BercailColors.Ink,
            surface = BercailColors.Paper,
            onSurface = BercailColors.Ink,
            surfaceVariant = BercailColors.CreamDeep,
            onSurfaceVariant = BercailColors.InkSoft,
            outline = BercailColors.CreamLine,
            error = BercailColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalBercailTypography provides bercailTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `BercailTheme.type.title`. */
object BercailTheme {
    val type: BercailTypography
        @Composable @ReadOnlyComposable
        get() = LocalBercailTypography.current
}
