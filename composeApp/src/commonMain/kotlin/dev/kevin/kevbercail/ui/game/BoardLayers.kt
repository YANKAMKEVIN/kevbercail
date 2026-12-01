package dev.kevin.kevbercail.ui.game

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.Status
import dev.kevin.kevbercail.domain.rules.Loops
import dev.kevin.kevbercail.domain.session.Hint
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.scene.BoardScene
import dev.kevin.kevbercail.ui.theme.BercailColors

/** Ce que l'œil doit trouver : un côté, et la case ou le piquet d'où part le raisonnement (indice ou tutoriel). */
data class Focus(
    val edge: Int?,
    val cell: Int?,
    val vertex: Int?,
    /** Vrai si l'indice conseille de retirer un marquage : le halo est rouge. */
    val remove: Boolean,
)

/** L'indice demandé, sinon le geste montré par le tutoriel. */
fun focusOf(state: GameUiState): Focus? =
    when (val hint = state.hint) {
        is Hint.Place -> Focus(hint.edge, hint.cell, hint.vertex, remove = false)
        is Hint.Remove -> Focus(hint.edge, hint.cell, null, remove = true)
        else ->
            state.pointAt?.path?.takeIf { it.size == 2 }?.let { path ->
                Focus(state.game.grid.edgeBetween(path[0], path[1]), null, null, remove = false)
            }
    }

/** Ce que l'image doit savoir en plus de la scène. */
class BoardMarks(
    val focus: Focus?,
    /** Battement du halo (0..1). */
    val beat: Float,
    /** Les côtés du tracé en cours, avant de lâcher. */
    val traced: List<Int>,
)

/** Les cases, côtés et piquets en faute, pour les montrer sur le plateau. */
private class FaultMarks(
    faults: List<Fault>,
) {
    val cells: Set<Int> =
        faults
            .mapNotNull {
                when (it) {
                    is Fault.Crowded -> it.cell
                    is Fault.SheepOut -> it.cell
                    is Fault.WolfIn -> it.cell
                    is Fault.ClueShort -> it.cell
                    else -> null
                }
            }.toSet()
    val vertices: Set<Int> = faults.filterIsInstance<Fault.Fork>().map { it.vertex }.toSet()
    val edges: Set<Int> = faults.filterIsInstance<Fault.Stray>().flatMap { it.loop }.toSet()
}

/** Tout le plateau à l'instant [t] : halos, clôture, aperçu du tracé, piquets, chiffres et bêtes. */
fun DrawScope.drawBoard(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    marks: BoardMarks,
    digits: List<TextLayoutResult>,
) {
    val game = state.game
    val glow = 0.35f + 0.65f * marks.beat
    val faults = FaultMarks(state.faults)
    if (game.status == Status.WON) {
        val inside = Loops.inside(game)
        for (c in 0 until game.grid.cells) if (inside[c]) drawPen(g, c)
    }
    drawFenceLayer(g, game, scene, t, marks, faults, glow)
    drawPostLayer(g, game, marks.focus, faults, glow)
    drawCellLayer(g, game, { scene.pop(it, t) }, marks.focus, faults, glow, digits)
}

/** Halos d'arête, clôture posée et aperçu du tracé en cours. */
private fun DrawScope.drawFenceLayer(
    g: BoardGeometry,
    game: GameState,
    scene: BoardScene,
    t: Long,
    marks: BoardMarks,
    faults: FaultMarks,
    glow: Float,
) {
    val focus = marks.focus
    val focusEdge = focus?.edge
    if (focus != null && focusEdge != null) {
        drawEdgeGlow(g, focusEdge, if (focus.remove) BercailColors.ClueOver else BercailColors.Sun, glow)
    }
    for (e in faults.edges) drawEdgeGlow(g, e, BercailColors.ClueOver, 0.6f)
    for (e in 0 until game.grid.edges) drawEdge(g, e, scene.edge(e, t))
    if (marks.traced.isEmpty()) return
    val erase = game.marks[marks.traced.first()] == Mark.FENCE
    for (e in marks.traced) {
        if (erase) drawEdgeGlow(g, e, BercailColors.ClueOver, PREVIEW_ALPHA) else drawRails(g, e, alpha = PREVIEW_ALPHA)
    }
}

/** Piquets, avec l'anneau de faute ou d'indice. */
private fun DrawScope.drawPostLayer(
    g: BoardGeometry,
    game: GameState,
    focus: Focus?,
    faults: FaultMarks,
    glow: Float,
) {
    for (v in 0 until game.grid.vertices) {
        drawPost(g, v, game.degree(v) > 0)
        if (v in faults.vertices) drawVertexRing(g, v, BercailColors.ClueOver, 1f, dashed = true)
        if (focus?.vertex == v) drawVertexRing(g, v, BercailColors.Sun, glow)
    }
}

/** Chiffres, moutons et loups, avec les anneaux d'indice et de faute. */
private fun DrawScope.drawCellLayer(
    g: BoardGeometry,
    game: GameState,
    /** Rebond de chaque case à cet instant. */
    popOf: (Int) -> Float,
    focus: Focus?,
    faults: FaultMarks,
    glow: Float,
    digits: List<TextLayoutResult>,
) {
    for (c in 0 until game.grid.cells) {
        val pop = popOf(c)
        if (focus?.cell == c) drawCellRing(g, c, BercailColors.Sun, glow)
        if (c in faults.cells) drawCellRing(g, c, BercailColors.ClueOver, 1f, dashed = true)
        when {
            game.level.hasClue(c) -> {
                val clue = game.level.clue(c)
                drawClue(g, c, ClueLook.of(clue - game.fencesAround(c)), digits[clue.coerceIn(0, digits.lastIndex)], pop)
            }
            game.level.animals[c] == Animal.SHEEP -> drawSheep(g, c, pop)
            game.level.animals[c] == Animal.WOLF -> drawWolf(g, c, c in faults.cells)
            else -> Unit
        }
    }
}

private const val PREVIEW_ALPHA = 0.5f
