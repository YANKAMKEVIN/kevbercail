package dev.kevin.kevbercail.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import dev.kevin.kevbercail.game.GameEvent
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.scene.BoardScene
import dev.kevin.kevbercail.ui.components.LocalAnimated
import dev.kevin.kevbercail.ui.theme.BercailTheme
import kotlin.math.PI
import kotlin.math.sin

/** Le geste en cours : glisser depuis l'île [from], le doigt est en [point]. */
data class Drag(
    val from: Int,
    val point: Offset,
)

/**
 * Le plateau : l'étang, ses ponts et ses îles, dessinés d'après la scène à l'instant présent. On glisse
 * d'une île vers sa voisine pour poser un pont ; pendant le geste, le pont à venir s'affiche en
 * transparence. Le plateau ne redessine en continu que pendant une animation ou un geste ; au repos,
 * il ne coûte rien. Îles et passages sont aussi des éléments lisibles par un lecteur d'écran.
 */
@Composable
fun BoardView(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = state.game.level
    val animated = LocalAnimated.current
    val focus = focusOf(state)
    var frame by remember { mutableLongStateOf(now()) }
    var drag by remember { mutableStateOf<Drag?>(null) }
    val send by rememberUpdatedState(onEvent)
    val pulsing = animated && focus != null
    LaunchedEffect(state.game, state.blocked?.stamp, pulsing) {
        do {
            withFrameNanos { }
            frame = now()
        } while (scene.isAnimating(frame) || pulsing)
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val digitStyle = BercailTheme.type.number
    BoxWithConstraints(modifier.fillMaxSize()) {
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                BoardGeometry(level, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
        val digits =
            remember(g, digitStyle) {
                val size = with(density) { (g.islandRadius * DIGIT_SIZE).toSp() }
                (0..MAX_NEED).map { measurer.measure("$it", digitStyle.copy(fontSize = size)) }
            }
        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("plateau")
                .pointerInput(g) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val from = g.islandAt(down.position.x, down.position.y) ?: return@awaitEachGesture
                        down.consume()
                        drag = Drag(from, down.position)
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                drag = Drag(from, change.position)
                                if (!change.pressed) {
                                    g.dragTarget(from, change.position.x, change.position.y)?.let { send(GameEvent.Bridge(from, it)) }
                                    break
                                }
                            }
                        } finally {
                            drag = null
                        }
                    }
                },
        ) {
            val beat = if (animated) (sin(frame % GLOW_MS / GLOW_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f
            drawPond(g, level)
            drawBoard(g, state, scene, frame, BoardMarks(focus, beat, drag), digits)
        }
        BoardTargets(state, g, onEvent)
        state.pointAt?.let { TutorialHand(g, it, frame, animated) }
    }
}

private const val GLOW_MS = 1100L
private const val DIGIT_SIZE = 1.05f
private const val MAX_NEED = 8
