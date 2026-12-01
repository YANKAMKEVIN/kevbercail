package dev.kevin.kevbercail.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevbercail.palette.Palette
import dev.kevin.kevbercail.ui.theme.BercailColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Contrastes et daltonismes sont vérifiés dans le moteur (`core`, PaletteTest) ; ici, on vérifie que
 * l'écran utilise bien ces couleurs-là, sans retouche.
 */
class PaletteTest {
    @Test
    fun `l'ecran reprend la palette verifiee du moteur`() {
        val pairs =
            listOf(
                BercailColors.Cream to Palette.CREAM,
                BercailColors.Ink to Palette.INK,
                BercailColors.Action to Palette.ACTION,
                BercailColors.ActionDeep to Palette.ACTION_DEEP,
                BercailColors.ClueOpen to Palette.CLUE_OPEN,
                BercailColors.ClueDone to Palette.CLUE_DONE,
                BercailColors.ClueOver to Palette.CLUE_OVER,
                BercailColors.Grass to Palette.GRASS,
                BercailColors.Rail to Palette.RAIL,
                BercailColors.Wool to Palette.WOOL,
                BercailColors.Wolf to Palette.WOLF,
            )
        pairs.forEach { (color, argb) -> assertEquals(Color(argb), color) }
    }

    @Test
    fun `chaque paturage a sa propre encre de tampon`() {
        assertEquals(6, BercailColors.Stages.size)
        assertTrue(BercailColors.Stages.toSet().size == BercailColors.Stages.size)
    }
}
