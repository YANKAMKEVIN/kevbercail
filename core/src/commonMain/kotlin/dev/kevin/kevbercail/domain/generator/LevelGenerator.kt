package dev.kevin.kevbercail.domain.generator

import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.Grid
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32

/**
 * Paramètres d'un niveau généré : taille du pré, part des cases dans l'enclos ([fill]), goût pour
 * les formes biscornues ([wiggle]), nombre de moutons et de loups, paris tolérés pour le résoudre
 * (0 : la déduction pure suffit) et difficulté visée (voir [Difficulty]).
 */
data class GenParams(
    val width: Int,
    val height: Int,
    val fill: Double = 0.5,
    val wiggle: Double = 0.5,
    val sheep: Int = 2,
    val wolves: Int = 2,
    val maxGuesses: Int = 0,
    val target: Int = 0,
)

/**
 * Générateur : fait pousser un enclos (voir [Region]), y met des moutons et autour des loups, écrit
 * le chiffre de toutes les autres cases, puis efface des chiffres un à un, tant que le solveur prouve
 * que la solution reste unique, jusqu'à atteindre la difficulté visée. Même graine, même niveau.
 */
object LevelGenerator {
    private const val ATTEMPTS = 12

    fun generate(
        params: GenParams,
        seed: Long,
    ): Level {
        val rng = Mulberry32(seed)
        repeat(ATTEMPTS) { attempt(params, rng)?.let { return it } }
        error("Aucun pré à solution unique pour $params (graine $seed)")
    }

    private fun attempt(
        params: GenParams,
        rng: Mulberry32,
    ): Level? {
        val grid = Grid(params.width, params.height)
        val inside = Region.grow(grid, params.fill, params.wiggle, rng)
        val inCells = (0 until grid.cells).filter { inside[it] }
        val outCells = (0 until grid.cells).filter { !inside[it] }
        val animals = MutableList(grid.cells) { Animal.NONE }
        for (c in pickSome(inCells, params.sheep, rng)) animals[c] = Animal.SHEEP
        for (c in pickSome(outCells, params.wolves, rng)) animals[c] = Animal.WOLF
        val full = Region.clues(grid, inside)
        val clues = MutableList(grid.cells) { c -> if (animals[c] == Animal.NONE) full[c] else Level.NO_CLUE }
        var level = Level(params.width, params.height, clues.toList(), animals.toList())
        var solution = Solver.solve(level)
        if (!solution.isUnique || solution.guesses > params.maxGuesses) return null
        for (cell in shuffled(level.clueCells, rng)) {
            if (params.target > 0 && Difficulty.score(level, solution) >= params.target) break
            clues[cell] = Level.NO_CLUE
            val candidate = Level(params.width, params.height, clues.toList(), animals.toList())
            val tried = Solver.solve(candidate)
            if (tried.isUnique && tried.guesses <= params.maxGuesses) {
                level = candidate
                solution = tried
            } else {
                clues[cell] = full[cell]
            }
        }
        return level
    }

    private fun pickSome(
        cells: List<Int>,
        count: Int,
        rng: Mulberry32,
    ): List<Int> = shuffled(cells, rng).take(count)

    /** Mélange de Fisher-Yates, reproductible. */
    private fun shuffled(
        items: List<Int>,
        rng: Mulberry32,
    ): List<Int> {
        val list = items.toMutableList()
        for (i in list.indices.reversed()) {
            val j = rng.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
        return list
    }
}
