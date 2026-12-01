package dev.kevin.kevbercail.domain.model

enum class Status { PLAYING, WON }

/** Ce que porte un côté : rien, un bout de clôture, ou une croix (« la clôture ne passe pas ici »). */
enum class Mark {
    EMPTY,
    FENCE,
    CROSS,
    ;

    /** Le marquage suivant quand on touche le côté : vide, clôture, croix, vide… */
    fun next(): Mark = entries[(ordinal + 1) % entries.size]
}

/** État d'une partie : le marquage de chaque côté du pré ([marks], dans l'ordre des côtés). */
data class GameState(
    val level: Level,
    val marks: List<Mark>,
    val status: Status,
) {
    val grid: Grid get() = level.grid

    fun isFence(edge: Int): Boolean = marks[edge] == Mark.FENCE

    /** Bouts de clôture autour de la case [cell]. */
    fun fencesAround(cell: Int): Int = grid.sidesOf(cell).count { marks[it] == Mark.FENCE }

    /** Bouts de clôture qui partent du piquet [vertex]. */
    fun degree(vertex: Int): Int = grid.edgesAt(vertex).count { marks[it] == Mark.FENCE }

    val fences: Int get() = marks.count { it == Mark.FENCE }

    /** Vrai si le chiffre de la case est exactement atteint. */
    fun clueMet(cell: Int): Boolean = level.hasClue(cell) && fencesAround(cell) == level.clue(cell)
}

/** Un côté qui change de marquage. */
data class EdgeChange(
    val edge: Int,
    val before: Mark,
    val after: Mark,
)

/** Résultat d'un geste. */
sealed interface MoveResult {
    data class Moved(
        val state: GameState,
        val changes: List<EdgeChange>,
        /** Cases à chiffre devenues exactes grâce à ce geste. */
        val met: List<Int>,
        /** Vrai si le geste vient de fermer une boucle. */
        val closed: Boolean,
    ) : MoveResult

    /** Geste sans objet (partie finie, rien ne change). */
    data object Ignored : MoveResult
}

/** Une règle enfreinte sur le plateau, montrée et expliquée au joueur. */
sealed interface Fault {
    /** Trop de clôture autour d'un chiffre. */
    data class Crowded(
        val cell: Int,
    ) : Fault

    /** Trois bouts de clôture ou plus au même piquet : la clôture ne se ramifie pas. */
    data class Fork(
        val vertex: Int,
    ) : Fault

    /** Une boucle est fermée mais d'autres bouts traînent : il n'y a qu'une seule clôture. */
    data class Stray(
        val loop: List<Int>,
    ) : Fault

    /** La boucle est fermée et laisse ce mouton dehors. */
    data class SheepOut(
        val cell: Int,
    ) : Fault

    /** La boucle est fermée et enferme ce loup avec les moutons. */
    data class WolfIn(
        val cell: Int,
    ) : Fault

    /** La boucle est fermée mais ce chiffre n'a pas son compte. */
    data class ClueShort(
        val cell: Int,
    ) : Fault
}
