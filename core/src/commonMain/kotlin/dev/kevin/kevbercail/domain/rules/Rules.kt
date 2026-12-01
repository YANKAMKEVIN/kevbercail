package dev.kevin.kevbercail.domain.rules

import dev.kevin.kevbercail.domain.model.EdgeChange
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.model.Status

/**
 * Règles de l'enclos.
 *  - On plante une seule clôture, fermée, le long des côtés des cases : elle ne se croise pas et ne
 *    se ramifie pas.
 *  - Tous les moutons sont dedans, tous les loups dehors.
 *  - Une case à chiffre a exactement ce nombre de côtés clôturés.
 * Toucher un côté fait tourner son marquage (vide, clôture, croix) ; glisser le long des piquets
 * clôture tout le tracé d'un coup (ou l'efface, si le premier côté était déjà clôturé).
 */
object Rules {
    fun initial(level: Level): GameState = GameState(level, List(level.grid.edges) { Mark.EMPTY }, Status.PLAYING)

    /** Toucher le côté [edge] : vide, clôture, croix, puis vide. */
    fun tap(
        state: GameState,
        edge: Int,
    ): MoveResult {
        if (edge !in state.marks.indices) return MoveResult.Ignored
        return apply(state, mapOf(edge to state.marks[edge].next()))
    }

    /**
     * Un tracé du doigt sur les côtés [edges] : tout devient clôture, ou tout s'efface si le premier
     * côté portait déjà la clôture (on gomme en repassant dessus).
     */
    fun stroke(
        state: GameState,
        edges: List<Int>,
    ): MoveResult {
        val valid = edges.distinct().filter { it in state.marks.indices }
        if (valid.isEmpty()) return MoveResult.Ignored
        val mark = if (state.marks[valid.first()] == Mark.FENCE) Mark.EMPTY else Mark.FENCE
        return apply(state, valid.associateWith { mark })
    }

    /** Pose exactement les marquages demandés, en un seul geste. */
    fun apply(
        state: GameState,
        wanted: Map<Int, Mark>,
    ): MoveResult {
        if (state.status != Status.PLAYING) return MoveResult.Ignored
        val changes =
            wanted
                .filter { (edge, mark) -> state.marks[edge] != mark }
                .map { (edge, mark) -> EdgeChange(edge, state.marks[edge], mark) }
        if (changes.isEmpty()) return MoveResult.Ignored
        val marks = state.marks.toMutableList()
        for (change in changes) marks[change.edge] = change.after
        val next = evaluate(state.copy(marks = marks))
        val touched = changes.flatMap { c -> state.grid.banksOf(c.edge).toList() }.filter { it >= 0 }.distinct()
        val met = touched.filter { state.level.hasClue(it) && next.clueMet(it) && !state.clueMet(it) }.sorted()
        val closed = changes.any { it.after == Mark.FENCE } && Loops.pieces(next).any { Loops.isClosed(next, it) }
        return MoveResult.Moved(next, changes, met, closed)
    }

    /** Gagné : une seule boucle, rien d'autre ; moutons dedans, loups dehors ; chaque chiffre exact. */
    fun isSolved(state: GameState): Boolean {
        val pieces = Loops.pieces(state)
        if (pieces.size != 1 || !Loops.isClosed(state, pieces[0])) return false
        return enclosureFaults(state).isEmpty()
    }

    /** Les règles enfreintes, de la plus visible à la plus subtile. */
    fun faults(state: GameState): List<Fault> {
        val grid = state.grid
        val forks = (0 until grid.vertices).filter { state.degree(it) > 2 }.map { Fault.Fork(it) }
        val crowded =
            state.level.clueCells
                .filter { state.fencesAround(it) > state.level.clue(it) }
                .map { Fault.Crowded(it) }
        val pieces = Loops.pieces(state)
        val loop = pieces.firstOrNull { Loops.isClosed(state, it) }
        val closed =
            when {
                loop == null -> emptyList()
                pieces.size > 1 -> listOf(Fault.Stray(loop))
                else -> enclosureFaults(state).filterNot { it is Fault.Crowded }
            }
        return forks + crowded + closed
    }

    /** Une fois la boucle fermée : moutons dehors, loups dedans, chiffres faux. */
    private fun enclosureFaults(state: GameState): List<Fault> {
        val inside = Loops.inside(state)
        val level = state.level
        return level.sheep.filter { !inside[it] }.map { Fault.SheepOut(it) } +
            level.wolves.filter { inside[it] }.map { Fault.WolfIn(it) } +
            level.clueCells.filter { state.fencesAround(it) != level.clue(it) }.map {
                if (state.fencesAround(it) > level.clue(it)) Fault.Crowded(it) else Fault.ClueShort(it)
            }
    }

    private fun evaluate(state: GameState): GameState = state.copy(status = if (isSolved(state)) Status.WON else Status.PLAYING)
}
