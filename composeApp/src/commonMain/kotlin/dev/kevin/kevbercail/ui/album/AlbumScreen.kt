package dev.kevin.kevbercail.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.presentation.album.AlbumUiState
import dev.kevin.kevbercail.presentation.album.AlbumViewModel
import dev.kevin.kevbercail.presentation.album.StageCard
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.album_best_streak
import dev.kevin.kevbercail.resources.album_beyond
import dev.kevin.kevbercail.resources.album_locked
import dev.kevin.kevbercail.resources.album_progress
import dev.kevin.kevbercail.resources.album_stamp_done
import dev.kevin.kevbercail.resources.album_stamp_todo
import dev.kevin.kevbercail.resources.album_title
import dev.kevin.kevbercail.resources.back
import dev.kevin.kevbercail.resources.stars
import dev.kevin.kevbercail.ui.components.BercailIcons
import dev.kevin.kevbercail.ui.components.MenuScaffold
import dev.kevin.kevbercail.ui.components.ProgressPill
import dev.kevin.kevbercail.ui.text.stageName
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.BercailTheme
import dev.kevin.kevbercail.ui.theme.Dimens
import dev.kevin.kevbercail.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack)
}

/** Le carnet du castor : une page par étang, tamponnée quand ses dix niveaux sont gagnés. */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = BercailTheme.type.bodyStrong,
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond), style = BercailTheme.type.body)
            }
        }
    }
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (reached) BercailColors.Paper else BercailColors.SandDeep)
            .border(Dimens.border, if (card.current) BercailColors.Action else BercailColors.SandLine, shape)
            .padding(Spacing.m)
            .testTag("etang-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = BercailTheme.type.heading)
            if (reached) {
                ProgressPill(card.won / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = BercailTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = BercailTheme.type.label)
            }
        }
    }
}

/** Le tampon de l'étang : un pont sur l'eau à l'encre de sa couleur une fois gagné, un cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val ink = BercailColors.Stages[card.index % BercailColors.Stages.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(ink, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(ink, r * INNER, c, style = Stroke(r * THIN))
                // Un pont en arche au-dessus de deux vagues, et un chiffre d'étang.
                drawArc(ink, 200f, 140f, false, Offset(c.x - r * 0.5f, c.y - r * 0.35f), Size(r, r * 0.7f), style = Stroke(r * RING))
                drawLine(ink, Offset(c.x - r * 0.5f, c.y + r * 0.02f), Offset(c.x + r * 0.5f, c.y + r * 0.02f), r * THIN * 2)
                for (i in -1..1) {
                    drawArc(
                        ink,
                        0f,
                        180f,
                        false,
                        Offset(c.x + i * r * 0.3f - r * 0.15f, c.y + r * 0.2f),
                        Size(r * 0.3f, r * 0.16f),
                        style = Stroke(r * THIN * 1.5f),
                    )
                }
            }
        } else {
            Icon(BercailIcons.Lock, contentDescription = null, tint = BercailColors.InkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
