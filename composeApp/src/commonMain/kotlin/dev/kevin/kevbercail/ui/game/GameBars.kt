package dev.kevin.kevbercail.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.model.Status
import dev.kevin.kevbercail.game.GameEvent
import dev.kevin.kevbercail.game.GameMode
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.game.Overlay
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.game_beyond
import dev.kevin.kevbercail.resources.game_daily
import dev.kevin.kevbercail.resources.game_done
import dev.kevin.kevbercail.resources.game_done_short
import dev.kevin.kevbercail.resources.game_hard
import dev.kevin.kevbercail.resources.game_level
import dev.kevin.kevbercail.resources.game_pause
import dev.kevin.kevbercail.resources.tool_hint
import dev.kevin.kevbercail.resources.tool_restart
import dev.kevin.kevbercail.resources.tool_undo
import dev.kevin.kevbercail.ui.components.BercailIcons
import dev.kevin.kevbercail.ui.components.LocalAnimated
import dev.kevin.kevbercail.ui.components.RoundIconButton
import dev.kevin.kevbercail.ui.components.pulse
import dev.kevin.kevbercail.ui.text.stageName
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.BercailTheme
import dev.kevin.kevbercail.ui.theme.Dimens
import dev.kevin.kevbercail.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Barre du haut : pause à gauche, niveau au centre, clôture posée à droite (le compteur défile et sautille). */
@Composable
fun GameTopBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val doneLabel = stringResource(Res.string.game_done, state.done, state.total)
    val animated = LocalAnimated.current
    val shown by animateIntAsState(state.done, if (animated) tween(COUNTER_MS) else snap(), label = "compteur")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(state.done) {
        if (animated && state.done > 0) {
            bump.snapTo(BUMP_FROM)
            bump.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        RoundIconButton(
            BercailIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            when (val mode = state.mode) {
                is GameMode.Route -> {
                    Text(
                        stringResource(Res.string.game_level, mode.number),
                        style = BercailTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (Campaign.isHard(mode.number)) {
                            stringResource(Res.string.game_hard)
                        } else if (mode.number > Campaign.LEVELS) {
                            stringResource(Res.string.game_beyond)
                        } else {
                            stringResource(stageName(Campaign.stage(mode.number)))
                        },
                        style = BercailTheme.type.label,
                    )
                }
                is GameMode.Daily ->
                    Text(
                        stringResource(Res.string.game_daily),
                        style = BercailTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .graphicsLayer {
                    scaleX = bump.value
                    scaleY = bump.value
                }.clip(CircleShape)
                .background(BercailColors.Paper)
                .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                .testTag("compteur")
                .clearAndSetSemantics { contentDescription = doneLabel },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("$shown/${state.total}", style = BercailTheme.type.number)
            Text(stringResource(Res.string.game_done_short), style = BercailTheme.type.caption)
        }
    }
}

/** Les trois outils, gratuits et sans limite : annuler, indice, recommencer. */
@Composable
fun GameToolBar(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = state.game.status == Status.PLAYING && state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(
            BercailIcons.Undo,
            stringResource(Res.string.tool_undo),
            "annuler",
            enabled = state.canUndo,
            urgent = state.faults.isNotEmpty() && state.canUndo,
        ) { onEvent(GameEvent.UndoClicked) }
        Tool(BercailIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = playing) { onEvent(GameEvent.HintClicked) }
        Tool(BercailIcons.Restart, stringResource(Res.string.tool_restart), "recommencer", enabled = state.canUndo) {
            onEvent(GameEvent.RestartClicked)
        }
    }
}

/** Un outil : bouton rond et son nom dessous. [urgent] le fait battre en jaune (une règle est enfreinte : annuler aide). */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        RoundIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            enabled = enabled,
            size = Dimens.toolButton,
            background = if (urgent) BercailColors.Sun else BercailColors.Paper,
            modifier =
                Modifier.testTag(tag).graphicsLayer {
                    scaleX = 1f + beat * URGENT_GROW
                    scaleY = 1f + beat * URGENT_GROW
                },
        )
        Text(
            label,
            style = BercailTheme.type.label.copy(color = if (enabled) BercailColors.Ink else BercailColors.InkSoft),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val URGENT_GROW = 0.12f
private const val COUNTER_MS = 450
private const val BUMP_FROM = 1.3f
