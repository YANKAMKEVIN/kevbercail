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
import dev.kevin.kevbercail.domain.session.Hint
import dev.kevin.kevbercail.domain.session.HintReason
import dev.kevin.kevbercail.domain.session.Hints
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.blocked_crossing
import dev.kevin.kevbercail.resources.fault_cut
import dev.kevin.kevbercail.resources.fault_over
import dev.kevin.kevbercail.resources.hint_all_needed
import dev.kevin.kevbercail.resources.hint_at_least
import dev.kevin.kevbercail.resources.hint_chain
import dev.kevin.kevbercail.resources.hint_none
import dev.kevin.kevbercail.resources.hint_only_way
import dev.kevin.kevbercail.resources.hint_over
import dev.kevin.kevbercail.resources.hint_wrong
import dev.kevin.kevbercail.resources.upcoming
import dev.kevin.kevbercail.ui.components.BercailIcons
import dev.kevin.kevbercail.ui.text.label
import dev.kevin.kevbercail.ui.text.text
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.BercailTheme
import dev.kevin.kevbercail.ui.theme.Dimens
import dev.kevin.kevbercail.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val background: Color,
    val border: Color,
) {
    INFO(BercailColors.Paper, BercailColors.SandLine),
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
 * (pourquoi c'est refusé, l'indice demandé, la règle enfreinte, la leçon du niveau, la nouveauté qui approche).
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
        state.blocked != null -> Message(stringResource(Res.string.blocked_crossing), Tone.WARNING, BercailIcons.Lock)
        hint != null -> Message(hintText(hint, state.game), Tone.ADVICE, BercailIcons.Hint)
        fault is Fault.TooMany ->
            Message(
                stringResource(
                    Res.string.fault_over,
                    state.game.level.islands[fault.islandId]
                        .need,
                ),
                Tone.WARNING,
                null,
            )
        fault is Fault.Isolated -> Message(stringResource(Res.string.fault_cut), Tone.WARNING, null)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, BercailIcons.Lock)
        else -> null
    }
}

/** L'indice dit pourquoi ce pont : il cite la déduction, c'est ce qui apprend à jouer. */
@Composable
private fun hintText(
    hint: Hint,
    game: GameState,
): String =
    when (hint) {
        is Hint.Add -> {
            val need = game.level.islands[hint.islandId].need
            val neighbours = game.level.linksOf[hint.islandId].count { Hints.room(game, it, hint.islandId) > 0 || game.bridges[it] > 0 }
            when (hint.reason) {
                HintReason.ONLY_WAY -> stringResource(Res.string.hint_only_way, need)
                HintReason.ALL_NEEDED -> pluralStringResource(Res.plurals.hint_all_needed, neighbours, need, neighbours)
                HintReason.AT_LEAST_ONE -> pluralStringResource(Res.plurals.hint_at_least, neighbours, need, neighbours)
                HintReason.CHAIN -> stringResource(Res.string.hint_chain)
            }
        }
        is Hint.Remove ->
            hint.islandId?.let { stringResource(Res.string.hint_over, game.level.islands[it].need) }
                ?: stringResource(Res.string.hint_wrong)
        Hint.None -> stringResource(Res.string.hint_none)
    }
