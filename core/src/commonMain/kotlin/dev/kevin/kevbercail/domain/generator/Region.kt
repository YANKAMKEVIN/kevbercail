package dev.kevin.kevbercail.domain.generator

import dev.kevin.kevbercail.domain.model.Grid
import dev.kevin.kit.random.Mulberry32

/**
 * Fait pousser un enclos case après case : il reste d'un seul tenant, le dehors rejoint toujours le
 * bord (pas de trou dans l'enclos) et aucun piquet n'est entouré en damier. Sa frontière est donc une
 * seule boucle, sans croisement.
 */
object Region {
    fun grow(
        grid: Grid,
        fill: Double,
        wiggle: Double,
        rng: Mulberry32,
    ): BooleanArray {
        val inside = BooleanArray(grid.cells)
        inside[rng.nextInt(grid.cells)] = true
        val goal = (fill * grid.cells).toInt().coerceAtLeast(2).coerceAtMost(grid.cells - 1)
        var count = 1
        var tries = 0
        while (count < goal && tries++ < grid.cells * TRIES_PER_CELL) {
            val frontier = (0 until grid.cells).filter { c -> !inside[c] && touching(grid, inside, c) > 0 }
            if (frontier.isEmpty()) break
            val thin = frontier.filter { touching(grid, inside, it) == 1 }
            val pool = if (thin.isNotEmpty() && rng.next() < wiggle) thin else frontier
            val cell = pool[rng.nextInt(pool.size)]
            if (canAdd(grid, inside, cell)) {
                inside[cell] = true
                count++
            }
        }
        return inside
    }

    /** Nombre de voisines déjà dans l'enclos. */
    private fun touching(
        grid: Grid,
        inside: BooleanArray,
        cell: Int,
    ): Int = grid.neighboursOf(cell).count { it != Grid.OUTSIDE && inside[it] }

    private fun canAdd(
        grid: Grid,
        inside: BooleanArray,
        cell: Int,
    ): Boolean {
        inside[cell] = true
        val ok = noCheckerboard(grid, inside, cell) && outsideOpen(grid, inside)
        inside[cell] = false
        return ok
    }

    private fun noCheckerboard(
        grid: Grid,
        inside: BooleanArray,
        cell: Int,
    ): Boolean {
        val x = grid.cellX(cell)
        val y = grid.cellY(cell)
        for (vy in y..y + 1) {
            for (vx in x..x + 1) {
                if (vx == 0 || vy == 0 || vx == grid.width || vy == grid.height) continue
                val a = inside[grid.cell(vx - 1, vy - 1)]
                val b = inside[grid.cell(vx, vy - 1)]
                val c = inside[grid.cell(vx - 1, vy)]
                val d = inside[grid.cell(vx, vy)]
                if (a == d && b == c && a != b) return false
            }
        }
        return true
    }

    /** Vrai si chaque case du dehors rejoint le bord du pré par d'autres cases du dehors. */
    fun outsideOpen(
        grid: Grid,
        inside: BooleanArray,
    ): Boolean {
        val seen = BooleanArray(grid.cells)
        val stack = ArrayDeque<Int>()
        for (c in 0 until grid.cells) {
            if (!inside[c] && grid.neighboursOf(c).any { it == Grid.OUTSIDE }) {
                seen[c] = true
                stack += c
            }
        }
        while (stack.isNotEmpty()) {
            val c = stack.removeLast()
            for (n in grid.neighboursOf(c)) {
                if (n != Grid.OUTSIDE && !inside[n] && !seen[n]) {
                    seen[n] = true
                    stack += n
                }
            }
        }
        return (0 until grid.cells).all { inside[it] || seen[it] }
    }

    /** Le chiffre de chaque case : ses côtés qui séparent le dedans du dehors. */
    fun clues(
        grid: Grid,
        inside: BooleanArray,
    ): IntArray =
        IntArray(grid.cells) { c ->
            grid.neighboursOf(c).count { n -> inside[c] != (n != Grid.OUTSIDE && inside[n]) }
        }

    private const val TRIES_PER_CELL = 30
}
