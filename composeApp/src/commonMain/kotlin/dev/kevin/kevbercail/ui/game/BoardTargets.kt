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
import dev.kevin.kevbercail.domain.model.Link
import dev.kevin.kevbercail.game.GameEvent
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.game.Pointer
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.island_done
import dev.kevin.kevbercail.resources.island_label
import dev.kevin.kevbercail.resources.island_open
import dev.kevin.kevbercail.resources.island_over
import dev.kevin.kevbercail.resources.link_action
import dev.kevin.kevbercail.resources.link_label
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.ui.components.BercailIcons
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.Dimens
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Les éléments que lisent les lecteurs d'écran (et les parcours automatisés) : chaque île avec son
 * compte, et chaque passage entre deux îles, dont l'action d'accessibilité fait tourner les ponts
 * (0, 1, 2) sans avoir à glisser. Aucun n'arrête le doigt : le geste reste au plateau.
 */
@Composable
fun BoardTargets(
    state: GameUiState,
    g: BoardGeometry,
    onEvent: (GameEvent) -> Unit,
) {
    val level = state.game.level
    level.links.forEach { LinkTarget(it, state.game.bridges[it.id], g, onEvent) }
    level.islands.forEach { island ->
        val missing = state.game.missing(island.id)
        val label = pluralStringResource(Res.plurals.island_label, island.need, island.id + 1, island.need, state.game.count(island.id))
        val status =
            stringResource(
                when {
                    missing == 0 -> Res.string.island_done
                    missing < 0 -> Res.string.island_over
                    else -> Res.string.island_open
                },
            )
        val c = g.center(island)
        val r = g.islandRadius
        Box(
            Modifier
                .offset { IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt()) }
                .size(with(LocalDensity.current) { (2 * r).toDp() })
                .testTag("ile-${island.id}")
                .semantics {
                    contentDescription = label
                    stateDescription = status
                },
        )
    }
}

/** Le couloir entre deux îles, hors de leurs zones tactiles, pour les lecteurs d'écran. */
@Composable
private fun LinkTarget(
    link: Link,
    count: Int,
    g: BoardGeometry,
    onEvent: (GameEvent) -> Unit,
) {
    val a = g.center(link.a)
    val b = g.center(link.b)
    val half = g.cell * CORRIDOR
    val left = if (link.horizontal) a.x + g.touchRadius else a.x - half
    val top = if (link.horizontal) a.y - half else a.y + g.touchRadius
    val width = if (link.horizontal) b.x - a.x - 2 * g.touchRadius else 2 * half
    val height = if (link.horizontal) 2 * half else b.y - a.y - 2 * g.touchRadius
    if (width <= 0f || height <= 0f) return
    val label = pluralStringResource(Res.plurals.link_label, count, link.a + 1, link.b + 1, count)
    val action = stringResource(Res.string.link_action)
    val density = LocalDensity.current
    Box(
        Modifier
            .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
            .size(with(density) { width.toDp() }, with(density) { height.toDp() })
            .testTag("liaison-${link.id}")
            .semantics {
                contentDescription = label
                customActions =
                    listOf(
                        CustomAccessibilityAction(action) {
                            onEvent(GameEvent.LinkTapped(link.id))
                            true
                        },
                    )
            },
    )
}

/** La main du tutoriel glisse d'une île à l'autre, encore et encore, pour montrer le geste. */
@Composable
fun TutorialHand(
    g: BoardGeometry,
    pointer: Pointer,
    frame: Long,
    animated: Boolean,
) {
    val from = g.center(pointer.from)
    val to = g.center(pointer.to)
    val phase = if (animated) (frame % HAND_MS) / HAND_MS.toFloat() else HAND_REST
    val travel = BoardGeometry.easeOut(((phase - HAND_START) / HAND_TRAVEL).coerceIn(0f, 1f))
    val x = from.x + (to.x - from.x) * travel
    val y = from.y + (to.y - from.y) * travel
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

private const val CORRIDOR = 0.4f
private const val HAND_MS = 1600L
private const val HAND_START = 0.15f
private const val HAND_TRAVEL = 0.55f
private const val HAND_FADE = 0.8f
private const val HAND_REST = 0.5f
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
