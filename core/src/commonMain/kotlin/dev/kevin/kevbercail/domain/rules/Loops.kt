package dev.kevin.kevbercail.domain.rules

import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Grid

/** Lecture des bouts de clôture posés : morceaux d'un seul tenant, boucles fermées, dedans et dehors. */
object Loops {
    /** Les morceaux de clôture d'un seul tenant (côtés reliés par leurs piquets), chacun trié. */
    fun pieces(state: GameState): List<List<Int>> {
        val grid = state.grid
        val seen = BooleanArray(grid.edges)
        val pieces = ArrayList<List<Int>>()
        for (start in 0 until grid.edges) {
            if (!state.isFence(start) || seen[start]) continue
            val piece = ArrayList<Int>()
            val stack = ArrayDeque(listOf(start))
            seen[start] = true
            while (stack.isNotEmpty()) {
                val edge = stack.removeLast()
                piece += edge
                for (next in touching(state, edge)) {
                    if (!seen[next]) {
                        seen[next] = true
                        stack += next
                    }
                }
            }
            pieces += piece.sorted()
        }
        return pieces
    }

    /** Les bouts de clôture qui touchent [edge] par l'un de ses piquets. */
    private fun touching(
        state: GameState,
        edge: Int,
    ): List<Int> = state.grid.endsOf(edge).flatMap { end -> state.grid.edgesAt(end).filter { it != edge && state.isFence(it) } }

    /** Vrai si le morceau est une boucle fermée : chacun de ses piquets porte exactement deux bouts. */
    fun isClosed(
        state: GameState,
        piece: List<Int>,
    ): Boolean = piece.size >= MIN_LOOP && piece.all { e -> state.grid.endsOf(e).all { state.degree(it) == 2 } }

    /**
     * Les cases à l'intérieur des clôtures posées : on compte les côtés verticaux clôturés à gauche
     * de chaque case (un rayon qui traverse la clôture change de côté à chaque passage).
     */
    fun inside(state: GameState): BooleanArray {
        val grid = state.grid
        val inside = BooleanArray(grid.cells)
        for (y in 0 until grid.height) {
            var crossing = false
            for (x in 0 until grid.width) {
                if (state.isFence(grid.vEdge(x, y))) crossing = !crossing
                inside[grid.cell(x, y)] = crossing
            }
        }
        return inside
    }

    /** Les côtés clôturés quand les cases [inside] sont dans l'enclos : la frontière entre dedans et dehors. */
    fun fencesOf(
        grid: Grid,
        inside: BooleanArray,
    ): List<Boolean> =
        List(grid.edges) { e ->
            val (a, b) = grid.banksOf(e).let { it[0] to it[1] }
            val ia = a != Grid.OUTSIDE && inside[a]
            val ib = b != Grid.OUTSIDE && inside[b]
            ia != ib
        }

    /**
     * Les piquets d'une boucle fermée dans l'ordre du tour, en partant du plus petit et en revenant
     * à lui : de quoi faire suivre le tracé à la main du tutoriel.
     */
    fun walk(
        grid: Grid,
        loop: List<Int>,
    ): List<Int> {
        if (loop.isEmpty()) return emptyList()
        val set = loop.toSet()
        val start = loop.flatMap { grid.endsOf(it).toList() }.min()
        val path = arrayListOf(start)
        var previous = -1
        var at = start
        do {
            val edge = grid.edgesAt(at).first { it in set && it != previous }
            at = grid.across(edge, at)
            previous = edge
            path += at
        } while (at != start && path.size <= loop.size)
        return path
    }

    private const val MIN_LOOP = 4
}
