package dev.kevin.kevbercail.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : crème, encre brune, orange latérite pour agir ; Material 3 pour les composants système. */
@Composable
fun BercailTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = BercailColors.Action,
            onPrimary = BercailColors.White,
            secondary = BercailColors.Sun,
            onSecondary = BercailColors.Ink,
            background = BercailColors.Sand,
            onBackground = BercailColors.Ink,
            surface = BercailColors.Paper,
            onSurface = BercailColors.Ink,
            surfaceVariant = BercailColors.SandDeep,
            onSurfaceVariant = BercailColors.InkSoft,
            outline = BercailColors.SandLine,
            error = BercailColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalCastorTypography provides castorTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `BercailTheme.type.title`. */
object BercailTheme {
    val type: CastorTypography
        @Composable @ReadOnlyComposable
        get() = LocalCastorTypography.current
}
