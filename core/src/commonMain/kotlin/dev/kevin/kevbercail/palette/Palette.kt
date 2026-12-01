package dev.kevin.kevbercail.palette

/**
 * Palette du jeu, en ARGB, en Kotlin pur pour être vérifiée par les tests du moteur (contraste,
 * daltonismes). L'écran la lit telle quelle. Fond crème, texte brun, herbe du pré, bois de la
 * clôture ; une seule couleur d'action (l'indigo des pagnes teints, sur les boutons) que rien
 * d'autre n'utilise.
 */
object Palette {
    // Fonds : crème.
    const val CREAM = 0xFFF7EFD9
    const val CREAM_DEEP = 0xFFEBDDBA
    const val CREAM_LINE = 0xFFD5C08F
    const val PAPER = 0xFFFFFBF2

    // Textes : brun.
    const val INK = 0xFF3F2A1C
    const val INK_SOFT = 0xFF684C38
    const val INK_FAINT = 0x66684C38

    // Action (boutons seulement) : indigo.
    const val ACTION = 0xFF2F4A9E
    const val ACTION_LIGHT = 0xFF5B78C9
    const val ACTION_DEEP = 0xFF1F3375

    // Récompenses et indices.
    const val SUN = 0xFFFFC23A
    const val SUN_DEEP = 0xFFD7900D

    // Le pré et sa terre.
    const val GRASS = 0xFFB5D486
    const val GRASS_DEEP = 0xFF8DB85E
    const val GRASS_LINE = 0xFFD3E8B0
    const val SOIL = 0xFFD8B486
    const val SOIL_DEEP = 0xFFB98E5C
    const val LEAF = 0xFF4F7F3A

    // La clôture : piquets sombres, perches claires.
    const val POST = 0xFF5C3820
    const val RAIL = 0xFF8A5530
    const val RAIL_LIGHT = 0xFFC48C55

    // Les bêtes : laine des moutons, pelage des loups, et le chien de berger.
    const val WOOL = 0xFFFFFDF6
    const val WOOL_SHADE = 0xFFE5DCCB
    const val FACE = 0xFF3A2D27
    const val WOLF = 0xFF5F6672
    const val WOLF_DARK = 0xFF3C414B
    const val WOLF_LIGHT = 0xFFAEB4BE
    const val FUR = 0xFFB0703A
    const val FUR_LIGHT = 0xFFF1D9B5
    const val FUR_DARK = 0xFF3B2A20

    // États des chiffres : ils portent une règle, chacun a aussi son symbole (rien, coche, point d'exclamation).
    const val CLUE_OPEN = 0xFFFFF3D6
    const val CLUE_DONE = 0xFF2F7D4F
    const val CLUE_OVER = 0xFFC0392B

    const val WHITE = 0xFFFFFFFF
    const val SHADOW = 0x33301808
    const val SCRIM = 0xB82A1608
    const val SCRIM_SOLID = 0xFF2A1608

    /** Couleurs d'états qui portent une règle et doivent rester distinctes pour tous les regards. */
    val RULE_COLORS: Map<String, Long> =
        mapOf(
            "pré" to GRASS,
            "chiffre à compléter" to CLUE_OPEN,
            "chiffre exact" to CLUE_DONE,
            "chiffre débordé" to CLUE_OVER,
            "loup" to WOLF,
        )

    /** Paires texte / fond utilisées à l'écran : contraste de 4,5:1 au moins. */
    val TEXT_PAIRS: Map<String, Pair<Long, Long>> =
        mapOf(
            "encre sur papier" to (INK to PAPER),
            "encre sur crème" to (INK to CREAM),
            "encre sur crème foncé" to (INK to CREAM_DEEP),
            "encre sur jaune" to (INK to SUN),
            "encre douce sur papier" to (INK_SOFT to PAPER),
            "encre douce sur crème" to (INK_SOFT to CREAM),
            "encre douce sur crème foncé" to (INK_SOFT to CREAM_DEEP),
            "blanc sur le bouton" to (WHITE to ACTION_DEEP),
            "blanc sur le voile" to (WHITE to SCRIM_SOLID),
            "chiffre à compléter" to (INK to CLUE_OPEN),
            "chiffre exact" to (WHITE to CLUE_DONE),
            "chiffre débordé" to (WHITE to CLUE_OVER),
            "croix sur l'herbe" to (INK to GRASS),
        )
}
