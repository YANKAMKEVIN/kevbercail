package dev.kevin.kevbercail.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.session.Hint
import dev.kevin.kevbercail.domain.session.HintReason
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.fault_clue_short
import dev.kevin.kevbercail.resources.fault_crowded
import dev.kevin.kevbercail.resources.fault_fork
import dev.kevin.kevbercail.resources.fault_sheep_out
import dev.kevin.kevbercail.resources.fault_stray
import dev.kevin.kevbercail.resources.fault_wolf_in
import dev.kevin.kevbercail.resources.hint_chain
import dev.kevin.kevbercail.resources.hint_clue_all
import dev.kevin.kevbercail.resources.hint_clue_full
import dev.kevin.kevbercail.resources.hint_corner_full
import dev.kevin.kevbercail.resources.hint_dead_end
import dev.kevin.kevbercail.resources.hint_keep_going
import dev.kevin.kevbercail.resources.hint_none
import dev.kevin.kevbercail.resources.hint_remove_cross
import dev.kevin.kevbercail.resources.hint_remove_crowded
import dev.kevin.kevbercail.resources.hint_remove_fence
import dev.kevin.kevbercail.resources.hint_same_side
import dev.kevin.kevbercail.resources.hint_sheep_border
import dev.kevin.kevbercail.resources.hint_sheep_wolf
import dev.kevin.kevbercail.resources.hint_wolf_border
import dev.kevin.kevbercail.resources.upcoming
import dev.kevin.kevbercail.ui.components.BercailIcons
import dev.kevin.kevbercail.ui.text.label
import dev.kevin.kevbercail.ui.text.text
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.BercailTheme
import dev.kevin.kevbercail.ui.theme.Dimens
import dev.kevin.kevbercail.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val background: Color,
    val border: Color,
) {
    INFO(BercailColors.Paper, BercailColors.CreamLine),
    ADVICE(BercailColors.Paper, BercailColors.Sun),
    WARNING(BercailColors.Paper, BercailColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (l'indice demandé, la règle enfreinte, la leçon du niveau, la nouveauté qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(message.tone.background)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = BercailColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = BercailTheme.type.bodyStrong, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val hint = state.hint
    val fault = state.faults.firstOrNull()
    val lesson = state.lesson
    val upcoming = state.upcoming
    return when {
        hint != null -> Message(hintText(hint, state.game), Tone.ADVICE, BercailIcons.Hint)
        fault != null -> Message(faultText(fault, state.game), Tone.WARNING, null)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, BercailIcons.Lock)
        else -> null
    }
}

/** La règle enfreinte, dite simplement : c'est l'échec court qui explique. */
@Composable
private fun faultText(
    fault: Fault,
    game: GameState,
): String =
    when (fault) {
        is Fault.Fork -> stringResource(Res.string.fault_fork)
        is Fault.Crowded -> stringResource(Res.string.fault_crowded, game.level.clue(fault.cell))
        is Fault.Stray -> stringResource(Res.string.fault_stray)
        is Fault.SheepOut -> stringResource(Res.string.fault_sheep_out)
        is Fault.WolfIn -> stringResource(Res.string.fault_wolf_in)
        is Fault.ClueShort -> stringResource(Res.string.fault_clue_short, game.level.clue(fault.cell))
    }

/** L'indice dit pourquoi ce côté : il cite la déduction, c'est ce qui apprend à jouer. */
@Composable
private fun hintText(
    hint: Hint,
    game: GameState,
): String =
    when (hint) {
        is Hint.Place -> placeText(hint, game)
        is Hint.Remove -> {
            val crowded = hint.cell
            when {
                crowded != null -> stringResource(Res.string.hint_remove_crowded, game.level.clue(crowded))
                hint.mark == Mark.CROSS -> stringResource(Res.string.hint_remove_cross)
                else -> stringResource(Res.string.hint_remove_fence)
            }
        }
        Hint.None -> stringResource(Res.string.hint_none)
    }

@Composable
private fun placeText(
    hint: Hint.Place,
    game: GameState,
): String {
    val clue = hint.cell?.let { game.level.clue(it) } ?: 0
    val border = game.grid.onBorder(hint.edge)
    return when (hint.reason) {
        HintReason.SHEEP_WOLF -> stringResource(if (border) Res.string.hint_sheep_border else Res.string.hint_sheep_wolf)
        HintReason.SAME_SIDE -> stringResource(if (border) Res.string.hint_wolf_border else Res.string.hint_same_side)
        HintReason.CLUE_ALL -> stringResource(Res.string.hint_clue_all, clue)
        HintReason.CLUE_FULL -> stringResource(Res.string.hint_clue_full, clue)
        HintReason.KEEP_GOING -> stringResource(Res.string.hint_keep_going)
        HintReason.CORNER_FULL -> stringResource(Res.string.hint_corner_full)
        HintReason.DEAD_END -> stringResource(Res.string.hint_dead_end)
        HintReason.CHAIN -> stringResource(Res.string.hint_chain)
    }
}
