package dev.kevin.kevbercail.domain.solver

import dev.kevin.kevbercail.domain.model.Grid
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.rules.Loops

/**
 * Résultat d'une recherche : les enclos trouvés (cases dedans ; deux au plus, pour prouver
 * l'unicité), le nombre de paris qu'il a fallu ([guesses], 0 si la déduction pure suffit), les tours
 * de déduction du départ ([passes]) et si la recherche a été coupée faute de temps.
 */
data class Solution(
    val solutions: List<List<Boolean>>,
    val guesses: Int,
    val passes: Int,
    val exhausted: Boolean,
) {
    val isUnique: Boolean get() = !exhausted && solutions.size == 1

    /** Cases dans l'enclos de la première solution. */
    val first: List<Boolean>? get() = solutions.firstOrNull()
}

/**
 * Solveur : déduction (voir [Deduction]) puis paris avec retour arrière sur les cases encore
 * incertaines. Sert à prouver que chaque niveau a une solution et une seule, à mesurer sa difficulté
 * et à nourrir les indices.
 */
object Solver {
    const val DEFAULT_BUDGET = 4_000
    private const val UNIQUENESS = 2

    fun solve(
        level: Level,
        limit: Int = UNIQUENESS,
        budget: Int = DEFAULT_BUDGET,
    ): Solution {
        val deduction = Deduction(level)
        val start = deduction.start() ?: return Solution(emptyList(), 0, 0, exhausted = false)
        val search = Search(deduction, limit, budget)
        search.run(start, root = true)
        return Solution(search.found, search.guesses, search.passes, search.nodes > budget)
    }

    /** Les côtés clôturés de la solution [inside] (cases dans l'enclos). */
    fun fences(
        level: Level,
        inside: List<Boolean>,
    ): List<Boolean> = Loops.fencesOf(level.grid, inside.toBooleanArray())

    private class Search(
        private val deduction: Deduction,
        private val limit: Int,
        private val budget: Int,
    ) {
        val found = ArrayList<List<Boolean>>()
        var guesses = 0
        var nodes = 0
        var passes = 0
        private val grid: Grid = deduction.level.grid

        fun run(
            rel: Relations,
            root: Boolean = false,
        ) {
            if (found.size >= limit || ++nodes > budget) return
            val ok = deduction.propagate(rel)
            if (root) passes = deduction.passes
            if (!ok || !deduction.connectable(rel)) return
            val pick = pick(rel)
            if (pick == null) {
                val inside = deduction.inside(rel) ?: return
                if (inside.any { it }) found += inside.toList()
                return
            }
            guesses++
            for (relation in intArrayOf(Relations.DIFFERENT, Relations.SAME)) {
                val branch = rel.copy()
                branch.link(pick, rel.outside, relation)
                run(branch)
            }
        }

        /** La case incertaine qui touche le plus de cases sûres : le pari le plus éclairé. */
        private fun pick(rel: Relations): Int? {
            var best: Int? = null
            var bestScore = -1
            for (c in 0 until grid.cells) {
                if (rel.inside(c) != null) continue
                val score = grid.neighboursOf(c).count { it == Grid.OUTSIDE || rel.inside(it) != null }
                if (score > bestScore) {
                    best = c
                    bestScore = score
                }
            }
            return best
        }
    }
}
