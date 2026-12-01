package dev.kevin.kevbercail.ui.game

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Link
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.domain.session.Hint
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.scene.BoardScene
import dev.kevin.kevbercail.ui.theme.BercailColors

/** Ce que l'œil doit trouver : une liaison et des îles éclairées (indice ou tutoriel). */
data class Focus(
    val linkId: Int?,
    val islands: List<Int>,
    /** Vrai si l'indice conseille de retirer un pont : le halo est rouge. */
    val remove: Boolean,
)

/** L'indice demandé, sinon le geste montré par le tutoriel. */
fun focusOf(state: GameUiState): Focus? {
    val level = state.game.level
    return when (val hint = state.hint) {
        is Hint.Add -> Focus(hint.linkId, listOf(hint.islandId), remove = false)
        is Hint.Remove -> Focus(hint.linkId, listOfNotNull(hint.islandId), remove = true)
        else ->
            state.pointAt?.let { p ->
                Focus(level.linkBetween(p.from, p.to)?.id, listOf(p.from, p.to), remove = false)
            }
    }
}

/** Ce que l'image doit savoir en plus de la scène. */
class BoardMarks(
    val focus: Focus?,
    /** Battement du halo (0..1). */
    val beat: Float,
    val drag: Drag?,
)

/** Le geste en cours vise une liaison : voici ce qu'il ferait. */
private class Preview(
    val link: Link,
    val next: Int,
    /** Le pont croiserait celui-ci : il serait refusé. */
    val crossing: Int?,
    /** L'étang tel qu'il serait après le geste. */
    val after: GameState?,
)

private fun previewOf(
    g: BoardGeometry,
    state: GameState,
    drag: Drag?,
): Preview? {
    drag ?: return null
    val target = g.dragTarget(drag.from, drag.point.x, drag.point.y) ?: return null
    val link = state.level.linkBetween(drag.from, target) ?: return null
    return when (val result = Rules.cycle(state, link.id)) {
        is MoveResult.Moved -> Preview(link, result.after, null, result.state)
        is MoveResult.Blocked -> Preview(link, 0, Rules.crossing(state, link.id), null)
        MoveResult.Ignored -> null
    }
}

/** Tout le plateau à l'instant [t] : halos, ponts, aperçu du geste, îles. */
fun DrawScope.drawBoard(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    marks: BoardMarks,
    digits: List<TextLayoutResult>,
) {
    val level = state.game.level
    val glow = 0.35f + 0.65f * marks.beat
    val focus = marks.focus
    focus?.linkId?.let { drawLinkGlow(g, level.links[it], if (focus.remove) BercailColors.IslandOver else BercailColors.Sun, glow) }
    val preview = previewOf(g, state.game, marks.drag)
    for (link in level.links) {
        val pose = scene.link(link.id, t)
        if (pose.bump >= 0f) {
            if (state.game.bridges[link.id] == 0) {
                drawRefused(g, link, 1f - pose.bump)
            } else {
                drawLinkGlow(g, link, BercailColors.IslandOver, 1f - pose.bump)
            }
        }
        drawBridge(g, link, pose)
    }
    preview?.let { drawPreview(g, it, level) }
    marks.drag?.let { if (preview == null) drawRope(g, it.from, it.point) }
    val shown = preview?.after ?: state.game
    val cut =
        state.faults
            .filterIsInstance<Fault.Isolated>()
            .flatMap { it.islands }
            .toSet()
    for (island in level.islands) {
        val center = g.center(island).offset()
        if (focus != null && island.id in focus.islands) drawRing(g, center, BercailColors.Sun, glow)
        if (island.id in cut) drawRing(g, center, BercailColors.IslandOver, 1f, dashed = true)
        if (marks.drag?.from == island.id) drawRing(g, center, BercailColors.Sun, 1f)
        val look = IslandLook.of(shown.missing(island.id))
        drawIsland(g, center, look, digits[island.need.coerceIn(0, digits.lastIndex)], scene.island(island.id, t).pop)
    }
}

/** Aperçu avant de lâcher : le pont à venir en transparence, ou le refus en rouge. */
private fun DrawScope.drawPreview(
    g: BoardGeometry,
    preview: Preview,
    level: Level,
) {
    val crossing = preview.crossing
    when {
        crossing != null -> {
            drawRefused(g, preview.link, PREVIEW_ALPHA)
            drawLinkGlow(g, level.links[crossing], BercailColors.IslandOver, PREVIEW_ALPHA)
        }
        preview.next == 0 -> drawLinkGlow(g, preview.link, BercailColors.IslandOver, PREVIEW_ALPHA)
        else -> repeat(preview.next) { drawPlank(g, preview.link, offsetOf(it, preview.next, gap(g)), alpha = PREVIEW_ALPHA) }
    }
}

private const val PREVIEW_ALPHA = 0.5f
