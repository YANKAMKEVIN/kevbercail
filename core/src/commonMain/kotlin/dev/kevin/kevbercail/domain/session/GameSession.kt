package dev.kevin.kevbercail.domain.session

import dev.kevin.kevbercail.domain.model.EdgeChange
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.model.Status
import dev.kevin.kevbercail.domain.rules.Rules

/**
 * Partie en cours, telle qu'on la sauvegarde : les marquages posés dans l'ordre (chacun codé
 * `côté * 3 + marquage`, voir [encode]) et l'aide utilisée.
 */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
)

/**
 * Une partie sur un niveau : état courant, historique pour annuler (gratuit et illimité, un tracé
 * du doigt s'annule d'un coup), et décompte de l'aide utilisée pour les étoiles.
 */
class GameSession(
    val level: Level,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()

    /** Les gestes joués : chacun est la liste de ses marquages codés. */
    private val steps = ArrayList<List<Int>>()

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    /** Bouts de clôture retirés en cours de partie (un sans-faute n'en retire aucun). */
    private var removed = 0

    val moves: List<Int> get() = steps.flatten()

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    init {
        // Une sauvegarde abîmée s'arrête au premier marquage impossible : la partie reste jouable.
        for (op in saved.moves) {
            val edge = op / Mark.entries.size
            if (edge >= level.grid.edges) break
            if (play(Rules.apply(state, mapOf(edge to Mark.entries[op % Mark.entries.size]))) !is MoveResult.Moved) break
        }
    }

    /** Toucher le côté [edge] : vide, clôture, croix, puis vide. */
    fun tap(edge: Int): MoveResult = play(Rules.tap(state, edge))

    /** Tracé du doigt sur les côtés [edges] : clôture partout, ou tout gommer. */
    fun stroke(edges: List<Int>): MoveResult = play(Rules.stroke(state, edges))

    private fun play(result: MoveResult): MoveResult {
        if (result is MoveResult.Moved) {
            if (steps.size >= MAX_STEPS || steps.sumOf { it.size } + result.changes.size > MAX_OPS) compact()
            history += state
            steps += result.changes.map { encode(it.edge, it.after) }
            removed += result.changes.count { it.before == Mark.FENCE }
            state = result.state
        }
        return result
    }

    /** Annule le dernier geste. Renvoie ses changements (à défaire), ou `null` s'il n'y a rien à annuler. */
    fun undo(): List<EdgeChange>? {
        if (!canUndo) return null
        val before = state
        state = history.removeAt(history.lastIndex)
        undos++
        return steps.removeAt(steps.lastIndex).map { op ->
            val edge = op / Mark.entries.size
            EdgeChange(edge, before.marks[edge], state.marks[edge])
        }
    }

    fun restart() {
        history.clear()
        steps.clear()
        state = Rules.initial(level)
        undos = 0
        hints = 0
        removed = 0
    }

    fun snapshot(): SavedRun = SavedRun(moves, undos, hints)

    /** Compte un indice demandé (les étoiles en dépendent). */
    fun useHint() {
        hints++
    }

    /** Étoiles d'une victoire : 3 sans indice, 2 avec un ou deux, 1 au-delà. */
    fun stars(): Int =
        when {
            hints == 0 -> 3
            hints <= 2 -> 2
            else -> 1
        }

    /** Vrai si rien n'a été défait : ni annulation, ni bout de clôture retiré. */
    fun isClean(): Boolean = undos == 0 && removed == 0

    /**
     * Une très longue partie est réécrite au plus court : un seul geste qui pose les marquages
     * actuels, pour que la sauvegarde reste petite. L'annulation repart de là.
     */
    private fun compact() {
        val marks = state.marks
        history.clear()
        steps.clear()
        val wanted = marks.withIndex().filter { it.value != Mark.EMPTY }.associate { it.index to it.value }
        val initial = Rules.initial(level)
        if (wanted.isNotEmpty()) {
            history += initial
            steps += wanted.map { (edge, mark) -> encode(edge, mark) }
        }
        // L'historique réécrit ne dit plus ce qui a été défait : on le retient autrement.
        undos = maxOf(undos, 1)
    }

    companion object {
        /** Au-delà, l'historique est compacté. */
        const val MAX_STEPS = 300

        /** Au-delà, l'historique est compacté aussi : la sauvegarde en accepte 600. */
        const val MAX_OPS = 400

        fun encode(
            edge: Int,
            mark: Mark,
        ): Int = edge * Mark.entries.size + mark.ordinal
    }
}
