package dev.kevin.kevbercail

import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.model.Progress
import dev.kevin.kevbercail.domain.repository.ProgressRepository
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.domain.solver.Solver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Un mouton seul au milieu, quatre loups autour : la clôture fait le tour de la case du milieu. */
val PEN = Level.parse(".L.", "LML", ".L.")

/** Un pré de deux cases sans rien : plusieurs enclos possibles. */
val OPEN = Level.parse("..")

/** Un pré 3 x 3 : un mouton et quatre chiffres, l'enclos fait 2 x 2 en haut à gauche. */
val SMALL = Level.parse("M.1", "...", "110")

/** Le côté horizontal du haut de la case (x, y) et le côté vertical à sa gauche. */
fun Level.top(
    x: Int,
    y: Int,
): Int = grid.hEdge(x, y)

fun Level.left(
    x: Int,
    y: Int,
): Int = grid.vEdge(x, y)

/** Les côtés clôturés de la solution, dans l'ordre. */
fun Level.solutionEdges(): List<Int> {
    val fences = Solver.fences(this, Solver.solve(this).first!!)
    return fences.indices.filter { fences[it] }
}

/** Touche les côtés dans l'ordre. */
fun GameState.tap(vararg edges: Int): GameState = edges.fold(this) { s, e -> (Rules.tap(s, e) as MoveResult.Moved).state }

/** Clôture les côtés d'un trait. */
fun GameState.fence(edges: List<Int>): GameState = (Rules.stroke(this, edges) as MoveResult.Moved).state
