package dev.kevin.kevbercail.scene

import dev.kevin.kevbercail.domain.model.Level
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

data class Pt(
    val x: Float,
    val y: Float,
)

/**
 * Géométrie du plateau : où tombent cases, côtés et piquets dans un cadre de [width] x [height]
 * (dans l'unité de l'écran), et quel côté ou quel piquet se trouve sous le doigt. Kotlin pur, testé
 * sans écran.
 */
class BoardGeometry(
    val level: Level,
    val width: Float,
    val height: Float,
) {
    private val grid = level.grid

    /** Côté d'une case. Le pré est centré dans le cadre, avec une marge pour les piquets du bord. */
    val cell: Float = min(width / (grid.width + 2 * PAD), height / (grid.height + 2 * PAD))

    /** Piquet (0, 0) dans le cadre. */
    val left = (width - cell * grid.width) / 2
    val top = (height - cell * grid.height) / 2

    val fieldWidth: Float get() = cell * grid.width
    val fieldHeight: Float get() = cell * grid.height

    fun vertex(v: Int): Pt = Pt(left + grid.vertexX(v) * cell, top + grid.vertexY(v) * cell)

    fun center(c: Int): Pt = Pt(left + (grid.cellX(c) + HALF) * cell, top + (grid.cellY(c) + HALF) * cell)

    /** Milieu du côté [edge]. */
    fun middle(edge: Int): Pt {
        val (a, b) = grid.endsOf(edge).let { vertex(it[0]) to vertex(it[1]) }
        return Pt((a.x + b.x) / 2, (a.y + b.y) / 2)
    }

    /** Le côté le plus proche du point, s'il est à moins d'une demi-case de lui. */
    fun edgeAt(
        x: Float,
        y: Float,
    ): Int? {
        val gx = (x - left) / cell
        val gy = (y - top) / cell
        val row = gy.roundToInt()
        val col = gx.roundToInt()
        val hx = gx.toInt().let { if (gx < 0) -1 else it }
        val vy = gy.toInt().let { if (gy < 0) -1 else it }
        val horizontal = if (row in 0..grid.height && hx in 0 until grid.width) abs(gy - row) else Float.MAX_VALUE
        val vertical = if (col in 0..grid.width && vy in 0 until grid.height) abs(gx - col) else Float.MAX_VALUE
        val best = minOf(horizontal, vertical)
        if (best > HALF) return null
        return if (horizontal <= vertical) grid.hEdge(hx, row) else grid.vEdge(col, vy)
    }

    /** Le piquet le plus proche du point (ramené dans le pré), s'il est à moins d'une case de lui. */
    fun vertexAt(
        x: Float,
        y: Float,
    ): Int? {
        val vx = ((x - left) / cell).roundToInt().coerceIn(0, grid.width)
        val vy = ((y - top) / cell).roundToInt().coerceIn(0, grid.height)
        val v = grid.vertex(vx, vy)
        return v.takeIf { distance(vertex(v), x, y) <= cell }
    }

    /** Le piquet sous le doigt pour suivre un tracé : il faut en être assez près. */
    fun snap(
        x: Float,
        y: Float,
    ): Int? = vertexAt(x, y)?.takeIf { distance(vertex(it), x, y) <= cell * SNAP }

    private fun distance(
        p: Pt,
        x: Float,
        y: Float,
    ): Float = hypot(p.x - x, p.y - y)

    companion object {
        /** Marge autour du pré, en cases. */
        const val PAD = 0.32f
        const val SNAP = 0.4f
        private const val HALF = 0.5f

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        /** Rebond : dépasse légèrement puis revient (apparition d'une clôture, chiffre complété). */
        fun overshoot(t: Float): Float {
            val u = t - 1f
            return 1f + u * u * ((BOUNCE + 1f) * u + BOUNCE)
        }

        private const val BOUNCE = 1.70158f
    }
}

/**
 * Un tracé du doigt le long des piquets : chaque piquet voisin atteint ajoute le côté parcouru ;
 * revenir sur ses pas retire le dernier côté. Un doigt rapide qui saute des piquets est suivi pas à pas.
 */
class StrokeTracer(
    private val geometry: BoardGeometry,
    start: Int,
) {
    private val grid = geometry.level.grid
    private val path = arrayListOf(start)

    /** Le côté parcouru à chaque pas (parallèle à [path], sans le départ). */
    private val walked = ArrayList<Int>()

    /** Les piquets parcourus, dans l'ordre. */
    val vertices: List<Int> get() = path.toList()

    /** Les côtés tracés, dans l'ordre, chacun une fois. */
    val traced: List<Int> get() = walked.distinct()

    /** Le doigt est en (x, y) : le tracé suit jusqu'au piquet visé. */
    fun moveTo(
        x: Float,
        y: Float,
    ) {
        val target = geometry.snap(x, y) ?: return
        var guard = grid.width + grid.height + 2
        while (path.last() != target && guard-- > 0) step(path.last(), target)
    }

    private fun step(
        from: Int,
        target: Int,
    ) {
        val dx = grid.vertexX(target) - grid.vertexX(from)
        val dy = grid.vertexY(target) - grid.vertexY(from)
        val next =
            if (abs(dx) >= abs(dy)) {
                grid.vertex(grid.vertexX(from) + if (dx > 0) 1 else -1, grid.vertexY(from))
            } else {
                grid.vertex(grid.vertexX(from), grid.vertexY(from) + if (dy > 0) 1 else -1)
            }
        val edge = grid.edgeBetween(from, next) ?: return
        if (walked.isNotEmpty() && walked.last() == edge) {
            walked.removeAt(walked.lastIndex)
            path.removeAt(path.lastIndex)
        } else {
            walked += edge
            path += next
        }
    }
}
