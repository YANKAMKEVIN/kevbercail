package dev.kevin.kevbercail.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevbercail.palette.Palette

/**
 * Couleurs de l'écran, lues dans la palette du moteur (où contrastes et daltonismes sont testés).
 * Fond crème, texte brun, herbe du pré, bois de la clôture ; l'indigo est réservé à l'action.
 */
object BercailColors {
    val Cream = Color(Palette.CREAM)
    val CreamDeep = Color(Palette.CREAM_DEEP)
    val CreamLine = Color(Palette.CREAM_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_FAINT)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.CLUE_OVER)
    val Grass = Color(Palette.GRASS)
    val GrassDeep = Color(Palette.GRASS_DEEP)
    val GrassLine = Color(Palette.GRASS_LINE)
    val Soil = Color(Palette.SOIL)
    val SoilDeep = Color(Palette.SOIL_DEEP)
    val Leaf = Color(Palette.LEAF)
    val Post = Color(Palette.POST)
    val Rail = Color(Palette.RAIL)
    val RailLight = Color(Palette.RAIL_LIGHT)
    val Wool = Color(Palette.WOOL)
    val WoolShade = Color(Palette.WOOL_SHADE)
    val Face = Color(Palette.FACE)
    val Wolf = Color(Palette.WOLF)
    val WolfDark = Color(Palette.WOLF_DARK)
    val WolfLight = Color(Palette.WOLF_LIGHT)
    val Fur = Color(Palette.FUR)
    val FurLight = Color(Palette.FUR_LIGHT)
    val FurDark = Color(Palette.FUR_DARK)
    val ClueOpen = Color(Palette.CLUE_OPEN)
    val ClueDone = Color(Palette.CLUE_DONE)
    val ClueOver = Color(Palette.CLUE_OVER)
    val White = Color(Palette.WHITE)
    val Shadow = Color(Palette.SHADOW)
    val Scrim = Color(Palette.SCRIM)

    /** Couleurs des six pâturages (tampons du carnet, confettis) : teintures de pagnes. */
    val Stages =
        listOf(
            Color(0xFF2F7D4F),
            Color(0xFF2F4A9E),
            Color(0xFFB5387A),
            Color(0xFFC0602A),
            Color(0xFF6A3FA0),
            Color(0xFF7A4A28),
        )
}
