package dev.kevin.kevbercail.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.game.GameEvent
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.game.Pointer
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.cell_clue
import dev.kevin.kevbercail.resources.cell_sheep
import dev.kevin.kevbercail.resources.cell_wolf
import dev.kevin.kevbercail.resources.clue_done
import dev.kevin.kevbercail.resources.clue_open
import dev.kevin.kevbercail.resources.clue_over
import dev.kevin.kevbercail.resources.edge_action
import dev.kevin.kevbercail.resources.edge_label
import dev.kevin.kevbercail.resources.mark_cross
import dev.kevin.kevbercail.resources.mark_empty
import dev.kevin.kevbercail.resources.mark_fence
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.ui.components.BercailIcons
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.Dimens
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Les éléments que lisent les lecteurs d'écran (et les parcours automatisés) : chaque côté, dont
 * l'action d'accessibilité fait tourner le marquage (clôture, croix, libre) sans avoir à glisser,
 * et chaque case qui porte un chiffre ou une bête. Aucun n'arrête le doigt : le geste reste au plateau.
 */
@Composable
fun BoardTargets(
    state: GameUiState,
    g: BoardGeometry,
    onEvent: (GameEvent) -> Unit,
) {
    val game = state.game
    for (edge in 0 until game.grid.edges) EdgeTarget(edge, game, g, onEvent)
    for (cell in 0 until game.grid.cells) CellTarget(cell, game, g)
}

/** Une petite zone au milieu du côté, pour les lecteurs d'écran. */
@Composable
private fun EdgeTarget(
    edge: Int,
    game: GameState,
    g: BoardGeometry,
    onEvent: (GameEvent) -> Unit,
) {
    val grid = game.grid
    val (a, b) = grid.endsOf(edge).let { it[0] to it[1] }
    val mark =
        stringResource(
            when (game.marks[edge]) {
                Mark.EMPTY -> Res.string.mark_empty
                Mark.FENCE -> Res.string.mark_fence
                Mark.CROSS -> Res.string.mark_cross
            },
        )
    val label = stringResource(Res.string.edge_label, grid.vertexX(a), grid.vertexY(a), grid.vertexX(b), grid.vertexY(b), mark)
    val action = stringResource(Res.string.edge_action)
    val m = g.middle(edge)
    val half = g.cell * TARGET
    Box(
        Modifier
            .offset { IntOffset((m.x - half).roundToInt(), (m.y - half).roundToInt()) }
            .size(with(LocalDensity.current) { (2 * half).toDp() })
            .testTag("cote-$edge")
            .semantics {
                contentDescription = label
                customActions =
                    listOf(
                        CustomAccessibilityAction(action) {
                            onEvent(GameEvent.EdgeTapped(edge))
                            true
                        },
                    )
            },
    )
}

@Composable
private fun CellTarget(
    cell: Int,
    game: GameState,
    g: BoardGeometry,
) {
    val level = game.level
    val row = game.grid.cellY(cell) + 1
    val column = game.grid.cellX(cell) + 1
    val label =
        when {
            level.hasClue(cell) ->
                pluralStringResource(Res.plurals.cell_clue, game.fencesAround(cell), level.clue(cell), row, column, game.fencesAround(cell))
            level.animals[cell] == Animal.SHEEP -> stringResource(Res.string.cell_sheep, row, column)
            level.animals[cell] == Animal.WOLF -> stringResource(Res.string.cell_wolf, row, column)
            else -> return
        }
    val status =
        if (level.hasClue(cell)) {
            val missing = level.clue(cell) - game.fencesAround(cell)
            stringResource(
                when {
                    missing == 0 -> Res.string.clue_done
                    missing < 0 -> Res.string.clue_over
                    else -> Res.string.clue_open
                },
            )
        } else {
            ""
        }
    val c = g.center(cell)
    val r = g.cell * CELL_TARGET
    Box(
        Modifier
            .offset { IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt()) }
            .size(with(LocalDensity.current) { (2 * r).toDp() })
            .testTag("case-$cell")
            .semantics {
                contentDescription = label
                if (status.isNotEmpty()) stateDescription = status
            },
    )
}

/**
 * La main du tutoriel suit le tracé à faire, encore et encore : tout le tour de l'enclos au premier
 * niveau, un seul côté ensuite.
 */
@Composable
fun TutorialHand(
    g: BoardGeometry,
    pointer: Pointer,
    frame: Long,
    animated: Boolean,
) {
    val path = pointer.path.map { g.vertex(it) }
    if (path.size < 2) return
    val segments = path.size - 1
    val period = HAND_MS + segments * SEGMENT_MS
    val phase = if (animated) (frame % period) / period.toFloat() else HAND_REST
    val travel = ((phase - HAND_START) / HAND_TRAVEL).coerceIn(0f, 1f)
    val along = travel * segments
    val index = along.toInt().coerceAtMost(segments - 1)
    val t = along - index
    val from = path[index]
    val to = path[index + 1]
    val x = from.x + (to.x - from.x) * t
    val y = from.y + (to.y - from.y) * t
    val fade = if (animated) (1f - ((phase - HAND_FADE) / (1f - HAND_FADE)).coerceIn(0f, 1f)) else 1f
    val hand = with(LocalDensity.current) { Dimens.hand.toPx() }
    Icon(
        BercailIcons.Hand,
        contentDescription = null,
        tint = BercailColors.Ink,
        modifier =
            Modifier
                .offset { IntOffset((x - hand * HAND_TIP_X).roundToInt(), (y - hand * HAND_TIP_Y).roundToInt()) }
                .size(Dimens.hand)
                .testTag("main")
                .graphicsLayer { alpha = fade },
    )
}

private const val TARGET = 0.22f
private const val CELL_TARGET = 0.25f
private const val HAND_MS = 900L
private const val SEGMENT_MS = 260L
private const val HAND_START = 0.12f
private const val HAND_TRAVEL = 0.7f
private const val HAND_FADE = 0.88f
private const val HAND_REST = 0.5f
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
