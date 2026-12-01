package dev.kevin.kevbercail.domain.session

import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Grid
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.domain.solver.Solver

/** Le raisonnement derrière un indice, du plus simple au plus long. */
enum class HintReason {
    /** Un mouton à côté d'un loup (ou du bord) : la clôture passe entre eux. */
    SHEEP_WOLF,

    /** Le chiffre a besoin de tous ses côtés encore libres. */
    CLUE_ALL,

    /** La clôture arrive à un piquet qui n'a plus qu'une sortie : elle continue par là. */
    KEEP_GOING,

    /** Deux voisins du même côté (deux moutons, deux loups, un loup au bord) : pas de clôture entre eux. */
    SAME_SIDE,

    /** Le chiffre a déjà son compte : ses autres côtés restent libres. */
    CLUE_FULL,

    /** Deux bouts de clôture se rejoignent déjà à ce piquet : rien d'autre n'en part. */
    CORNER_FULL,

    /** Un piquet sans issue : la clôture ne peut pas y entrer sans en ressortir. */
    DEAD_END,

    /** Déduction plus longue : ce bout fait partie de la seule clôture possible. */
    CHAIN,
}

/** Un indice qui s'explique : il montre un côté et la case ou le piquet d'où part le raisonnement, sans jouer à la place du joueur. */
sealed interface Hint {
    /** Poser [mark] (clôture ou croix) sur [edge]. */
    data class Place(
        val edge: Int,
        val mark: Mark,
        val reason: HintReason,
        /** Case d'où part le raisonnement (chiffre, mouton), s'il y en a une. */
        val cell: Int? = null,
        /** Piquet d'où part le raisonnement, s'il y en a un. */
        val vertex: Int? = null,
    ) : Hint

    /** Le marquage [mark] de [edge] est faux ; [cell] : le chiffre débordé qui le prouve, s'il y en a un. */
    data class Remove(
        val edge: Int,
        val mark: Mark,
        val cell: Int? = null,
    ) : Hint

    /** Recherche trop longue : pas d'indice sûr. */
    data object None : Hint
}

/** Calcul des indices : pur, utilisable hors du fil principal. */
object Hints {
    fun hintFor(
        state: GameState,
        budget: Int = Solver.DEFAULT_BUDGET,
    ): Hint {
        val inside = Solver.solve(state.level, limit = 1, budget = budget).first ?: return Hint.None
        val solution = Solver.fences(state.level, inside)
        wrong(state, solution)?.let { return it }
        val fence = LocalRules.deductions(state).filter { it.mark == Mark.FENCE && solution[it.edge] }
        fence.minByOrNull { it.reason.ordinal }?.let { return it }
        useful(state, solution)?.let { return it }
        return chain(state, solution) ?: Hint.None
    }

    /** Un marquage contraire à la solution : une clôture de trop, ou une croix là où la clôture passe. */
    private fun wrong(
        state: GameState,
        solution: List<Boolean>,
    ): Hint? {
        val crowded = Rules.faults(state).filterIsInstance<Fault.Crowded>().firstOrNull()
        if (crowded != null) {
            val edge = state.grid.sidesOf(crowded.cell).firstOrNull { state.isFence(it) && !solution[it] }
            if (edge != null) return Hint.Remove(edge, Mark.FENCE, crowded.cell)
        }
        val fence = state.marks.indices.firstOrNull { state.marks[it] == Mark.FENCE && !solution[it] }
        if (fence != null) return Hint.Remove(fence, Mark.FENCE)
        val cross = state.marks.indices.firstOrNull { state.marks[it] == Mark.CROSS && solution[it] }
        return cross?.let { Hint.Remove(it, Mark.CROSS) }
    }

    /** Une croix qui débloque aussitôt une déduction de clôture : utile, donc conseillée. */
    private fun useful(
        state: GameState,
        solution: List<Boolean>,
    ): Hint? =
        LocalRules
            .deductions(state)
            .filter { it.mark == Mark.CROSS && !solution[it.edge] }
            .sortedBy { it.reason.ordinal }
            .firstOrNull { cross ->
                val marks = state.marks.toMutableList().also { it[cross.edge] = Mark.CROSS }
                val after = state.copy(marks = marks)
                LocalRules.deductions(after).any { it.mark == Mark.FENCE && solution[it.edge] }
            }

    /** Le prochain bout de la solution, de préférence dans le prolongement de la clôture déjà posée. */
    private fun chain(
        state: GameState,
        solution: List<Boolean>,
    ): Hint? {
        val grid = state.grid
        val missing = solution.indices.filter { solution[it] && !state.isFence(it) }
        if (missing.isEmpty()) return null
        val next =
            missing.firstOrNull { e -> grid.endsOf(e).any { state.degree(it) == 1 } }
                ?: missing.firstOrNull { e -> grid.banksOf(e).any { it != Grid.OUTSIDE && state.level.hasClue(it) } }
                ?: missing.first()
        return Hint.Place(next, Mark.FENCE, HintReason.CHAIN)
    }
}

/** Les déductions d'un coup d'œil, à partir des seuls marquages posés (supposés justes). */
object LocalRules {
    fun deductions(state: GameState): List<Hint.Place> {
        val found = ArrayList<Hint.Place>()
        animals(state, found)
        clues(state, found)
        corners(state, found)
        return found
    }

    private fun animals(
        state: GameState,
        found: MutableList<Hint.Place>,
    ) {
        val level = state.level
        for (edge in 0 until state.grid.edges) {
            if (state.marks[edge] != Mark.EMPTY) continue
            val banks = state.grid.banksOf(edge)
            val kinds = banks.map { if (it == Grid.OUTSIDE) Animal.WOLF else level.animals[it] }
            if (Animal.NONE in kinds) continue
            val sheep = banks.firstOrNull { it != Grid.OUTSIDE && level.animals[it] == Animal.SHEEP }
            found +=
                if (kinds[0] != kinds[1]) {
                    Hint.Place(edge, Mark.FENCE, HintReason.SHEEP_WOLF, cell = sheep)
                } else {
                    Hint.Place(edge, Mark.CROSS, HintReason.SAME_SIDE, cell = banks.first { it != Grid.OUTSIDE })
                }
        }
    }

    private fun clues(
        state: GameState,
        found: MutableList<Hint.Place>,
    ) {
        for (cell in state.level.clueCells) {
            val sides = state.grid.sidesOf(cell)
            val fences = sides.count { state.marks[it] == Mark.FENCE }
            val free = sides.filter { state.marks[it] == Mark.EMPTY }
            if (free.isEmpty()) continue
            val clue = state.level.clue(cell)
            when {
                fences == clue -> free.forEach { found += Hint.Place(it, Mark.CROSS, HintReason.CLUE_FULL, cell = cell) }
                fences + free.size == clue -> free.forEach { found += Hint.Place(it, Mark.FENCE, HintReason.CLUE_ALL, cell = cell) }
            }
        }
    }

    private fun corners(
        state: GameState,
        found: MutableList<Hint.Place>,
    ) {
        for (vertex in 0 until state.grid.vertices) {
            val edges = state.grid.edgesAt(vertex)
            val fences = edges.count { state.marks[it] == Mark.FENCE }
            val free = edges.filter { state.marks[it] == Mark.EMPTY }
            if (free.isEmpty()) continue
            when {
                fences == 1 && free.size == 1 -> found += Hint.Place(free[0], Mark.FENCE, HintReason.KEEP_GOING, vertex = vertex)
                fences == 2 -> free.forEach { found += Hint.Place(it, Mark.CROSS, HintReason.CORNER_FULL, vertex = vertex) }
                fences == 0 && free.size == 1 -> found += Hint.Place(free[0], Mark.CROSS, HintReason.DEAD_END, vertex = vertex)
            }
        }
    }
}
