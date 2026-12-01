package dev.kevin.kevbercail.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevbercail.game.GameEvent
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.pause_home
import dev.kevin.kevbercail.resources.pause_restart
import dev.kevin.kevbercail.resources.pause_resume
import dev.kevin.kevbercail.resources.pause_saved
import dev.kevin.kevbercail.resources.pause_title
import dev.kevin.kevbercail.ui.components.AppButton
import dev.kevin.kevbercail.ui.components.ButtonStyle
import dev.kevin.kevbercail.ui.components.Mascot
import dev.kevin.kevbercail.ui.components.Mood
import dev.kevin.kevbercail.ui.components.Panel
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.BercailTheme
import dev.kevin.kevbercail.ui.theme.Dimens
import dev.kevin.kevbercail.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Voile sombre qui arrête les touchers : le plateau reste visible dessous, à sa place. */
@Composable
fun Scrim(
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(BercailColors.Scrim)
            .pointerInput(onDismiss) { detectTapGestures { onDismiss?.invoke() } },
        content = content,
    )
}

/** Pause : reprendre est le geste évident ; toucher à côté reprend aussi. */
@Composable
fun PauseSheet(onEvent: (GameEvent) -> Unit) {
    Scrim(Modifier.testTag("pause-fenetre"), onDismiss = { onEvent(GameEvent.ResumeClicked) }) {
        Panel(
            Modifier
                .align(Alignment.Center)
                .padding(Spacing.xl)
                .widthIn(max = Dimens.menuMaxWidth)
                .fillMaxWidth(),
        ) {
            Mascot(Mood.THINK, Modifier.size(Dimens.mascotSmall).align(Alignment.CenterHorizontally))
            Text(
                stringResource(Res.string.pause_title),
                style = BercailTheme.type.title,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Text(
                stringResource(Res.string.pause_saved),
                style = BercailTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.s),
            )
            AppButton(
                stringResource(Res.string.pause_resume),
                { onEvent(GameEvent.ResumeClicked) },
                Modifier.fillMaxWidth().testTag("reprendre"),
                ButtonStyle.PRIMARY,
            )
            AppButton(
                stringResource(Res.string.pause_restart),
                { onEvent(GameEvent.RestartClicked) },
                Modifier.fillMaxWidth(),
                small = true,
            )
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.fillMaxWidth().testTag("accueil"),
                small = true,
            )
        }
    }
}
