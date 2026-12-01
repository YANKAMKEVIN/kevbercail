package dev.kevin.kevbercail.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevbercail.palette.Palette

/**
 * Couleurs de l'écran, lues dans la palette du moteur (où contrastes et daltonismes sont testés).
 * Fond crème, texte brun, eau de la rivière, bois du castor ; l'orange latérite est réservé à l'action.
 */
object BercailColors {
    val Sand = Color(Palette.SAND)
    val SandDeep = Color(Palette.SAND_DEEP)
    val SandLine = Color(Palette.SAND_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_FAINT)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.ISLAND_OVER)
    val Water = Color(Palette.WATER)
    val WaterDeep = Color(Palette.WATER_DEEP)
    val WaterLine = Color(Palette.WATER_LINE)
    val Reed = Color(Palette.REED)
    val Wood = Color(Palette.WOOD)
    val WoodDark = Color(Palette.WOOD_DARK)
    val WoodLight = Color(Palette.WOOD_LIGHT)
    val Fur = Color(Palette.FUR)
    val FurLight = Color(Palette.FUR_LIGHT)
    val IslandOpen = Color(Palette.ISLAND_OPEN)
    val IslandDone = Color(Palette.ISLAND_DONE)
    val IslandOver = Color(Palette.ISLAND_OVER)
    val White = Color(Palette.WHITE)
    val Shadow = Color(Palette.SHADOW)
    val Scrim = Color(Palette.SCRIM)

    /** Couleurs des six étangs de la rivière (tampons du carnet, confettis). */
    val Stages =
        listOf(
            Color(0xFF2E7A50),
            Color(0xFF1E78C2),
            Color(0xFFB5387A),
            Color(0xFF8C3209),
            Color(0xFF5B3CA8),
            Color(0xFF63361A),
        )
}
