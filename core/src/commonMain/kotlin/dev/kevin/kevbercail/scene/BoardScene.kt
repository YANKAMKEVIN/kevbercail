package dev.kevin.kevbercail.scene

import dev.kevin.kevbercail.domain.model.EdgeChange
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.rules.Loops

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val fenceMs: Long = 200,
    val removeMs: Long = 150,
    /** Écart entre deux côtés d'un même tracé : la clôture se déroule le long du doigt. */
    val strokeGapMs: Long = 28,
    val popMs: Long = 380,
    val bumpMs: Long = 320,
    val waveGapMs: Long = 40,
    /** Grille résolue laissée à l'écran, animations finies, avant la fenêtre de victoire. */
    val solvedHoldMs: Long = 900,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0)
    }
}

/**
 * Où en est un côté : il passe de [from] à [to] ; [progress] (0..1) ; [bump] : clignotement de faute
 * (0..1, ou -1) ; [shine] : reflet de victoire (0..1, ou -1).
 */
data class EdgePose(
    val from: Mark,
    val to: Mark,
    val progress: Float,
    val bump: Float,
    val shine: Float,
)

enum class CueKind { FENCE, CROSS, REMOVE, COMPLETE, CLOSE }

/** Un son à jouer à l'instant [at] ; [step] : rang dans le tracé, ou nombre de chiffres complétés. */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/**
 * La scène animée du plateau, en Kotlin pur : elle transforme les gestes en une chronologie (clôture
 * qui se déroule le long du tracé, chiffre qui rebondit quand il a son compte, moutons qui sautent à
 * la victoire) que l'écran lit à chaque image. Le joueur peut rejouer pendant une animation : les
 * chronologies se chevauchent sans se gêner.
 */
class BoardScene(
    private val level: Level,
    private val timing: Timing = Timing(),
) {
    private val edges = level.grid.edges
    private val from = Array(edges) { Mark.EMPTY }
    private val to = Array(edges) { Mark.EMPTY }
    private val changedAt = LongArray(edges) { PAST }
    private val bumpAt = LongArray(edges) { NEVER }
    private val shineAt = LongArray(edges) { NEVER }
    private val popAt = LongArray(level.grid.cells) { NEVER }

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Remet la scène dans l'état [state], sans animation (reprise, nouveau niveau). */
    fun reset(state: GameState) {
        for (e in 0 until edges) {
            from[e] = state.marks[e]
            to[e] = state.marks[e]
        }
        changedAt.fill(PAST)
        bumpAt.fill(NEVER)
        shineAt.fill(NEVER)
        popAt.fill(NEVER)
        settleAt = PAST
    }

    /** Programme l'animation d'un geste réussi à partir de l'instant [now] et renvoie les sons à jouer. */
    fun apply(
        move: MoveResult.Moved,
        now: Long,
    ): List<Cue> {
        val cues = ArrayList<Cue>()
        var end = now
        for ((rank, change) in move.changes.withIndex()) {
            val at = now + rank * timing.strokeGapMs
            end = maxOf(end, change(change, at))
            val kind =
                when (change.after) {
                    Mark.FENCE -> CueKind.FENCE
                    Mark.CROSS -> CueKind.CROSS
                    Mark.EMPTY -> CueKind.REMOVE
                }
            cues += Cue(at, kind, rank)
        }
        val met = level.clueCells.count { move.state.clueMet(it) }
        for ((rank, cell) in move.met.withIndex()) {
            popAt[cell] = end
            cues += Cue(end, CueKind.COMPLETE, met - move.met.size + rank + 1)
            settleAt = maxOf(settleAt, end + timing.popMs)
        }
        if (move.closed) cues += Cue(end, CueKind.CLOSE)
        return cues
    }

    /** Fait passer un côté d'un marquage à l'autre à partir de [now] ; renvoie l'instant de fin. */
    fun change(
        change: EdgeChange,
        now: Long,
    ): Long {
        from[change.edge] = change.before
        to[change.edge] = change.after
        changedAt[change.edge] = now
        val end = now + if (change.after == Mark.EMPTY) timing.removeMs else timing.fenceMs
        settleAt = maxOf(settleAt, end)
        return end
    }

    /** Annulation : tous les côtés reviennent ensemble. */
    fun revert(
        changes: List<EdgeChange>,
        now: Long,
    ) {
        for (c in changes) change(c, now)
    }

    /** Victoire : un reflet fait le tour de la clôture, puis les moutons sautent l'un après l'autre. */
    fun celebrate(
        state: GameState,
        now: Long,
    ) {
        val grid = level.grid
        val loop = (0 until edges).filter { state.isFence(it) }
        val walk = Loops.walk(grid, loop)
        for (i in 1 until walk.size) {
            grid.edgeBetween(walk[i - 1], walk[i])?.let { shineAt[it] = now + (i - 1) * timing.waveGapMs / 2 }
        }
        val around = now + loop.size * timing.waveGapMs / 2
        for ((rank, sheep) in level.sheep.sortedBy { grid.cellX(it) + grid.cellY(it) }.withIndex()) {
            popAt[sheep] = around + rank * timing.waveGapMs
        }
        settleAt = maxOf(settleAt, around + level.sheep.size * timing.waveGapMs + timing.popMs)
    }

    /** Clignotement d'un côté fautif ou désigné. */
    fun bump(
        edge: Int,
        now: Long,
    ) {
        bumpAt[edge] = now
        settleAt = maxOf(settleAt, now + timing.bumpMs)
    }

    fun isAnimating(now: Long): Boolean = now < settleAt

    fun edge(
        edge: Int,
        now: Long,
    ): EdgePose {
        val duration = if (to[edge] == Mark.EMPTY) timing.removeMs else timing.fenceMs
        return EdgePose(
            from = from[edge],
            to = to[edge],
            progress = progress(changedAt[edge], duration, now).let { if (it < 0f) 0f else it },
            bump = progress(bumpAt[edge], timing.bumpMs, now).let { if (it >= 1f) -1f else it },
            shine = progress(shineAt[edge], timing.popMs, now).let { if (it >= 1f) -1f else it },
        )
    }

    /** Rebond d'une case (chiffre complété, mouton qui saute) : 0..1, ou -1. */
    fun pop(
        cell: Int,
        now: Long,
    ): Float = progress(popAt[cell], timing.popMs, now).let { if (it >= 1f) -1f else it }

    /** Avancement (0..1) d'une animation lancée à [start] ; -1 si elle n'a pas commencé. */
    private fun progress(
        start: Long,
        duration: Long,
        now: Long,
    ): Float =
        when {
            start == NEVER || now < start -> -1f
            duration <= 0 || now >= start + duration -> 1f
            else -> (now - start).toFloat() / duration
        }

    private companion object {
        const val NEVER = Long.MAX_VALUE
        const val PAST = Long.MIN_VALUE / 2
    }
}
