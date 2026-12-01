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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import dev.kevin.kevbercail.game.GameEvent
import dev.kevin.kevbercail.game.GameUiState
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kevbercail.scene.BoardScene
import dev.kevin.kevbercail.scene.StrokeTracer
import dev.kevin.kevbercail.ui.components.LocalAnimated
import dev.kevin.kevbercail.ui.theme.BercailTheme
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Le plateau : le pré, ses piquets, la clôture, les chiffres et les bêtes, dessinés d'après la scène
 * à l'instant présent. On glisse le doigt de piquet en piquet pour clôturer tout un tracé (le tracé
 * à venir s'affiche en transparence avant de lâcher), ou on touche un côté pour faire tourner son
 * marquage. Le plateau ne redessine en continu que pendant une animation ; au repos, il ne coûte rien.
 * Côtés et cases sont aussi des éléments lisibles par un lecteur d'écran.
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
    var traced by remember { mutableStateOf<List<Int>>(emptyList()) }
    val send by rememberUpdatedState(onEvent)
    val pulsing = animated && (focus != null || state.pointAt != null)
    LaunchedEffect(state.game, state.hint, pulsing) {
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
                val size = with(density) { (g.cell * DIGIT_SIZE).toSp() }
                (0..MAX_CLUE).map { measurer.measure("$it", digitStyle.copy(fontSize = size)) }
            }
        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("plateau")
                .strokeInput(g, onTrace = { traced = it }, send = { send(it) }),
        ) {
            val beat = if (animated) (sin(frame % GLOW_MS / GLOW_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f
            drawField(g)
            drawBoard(g, state, scene, frame, BoardMarks(focus, beat, traced), digits)
        }
        BoardTargets(state, g, onEvent)
        state.pointAt?.let { TutorialHand(g, it, frame, animated) }
    }
}

/**
 * Le geste du plateau : glisser de piquet en piquet trace une clôture (montrée par [onTrace] avant de
 * lâcher), toucher un côté sans bouger fait tourner son marquage.
 */
private fun Modifier.strokeInput(
    g: BoardGeometry,
    onTrace: (List<Int>) -> Unit,
    send: (GameEvent) -> Unit,
): Modifier =
    pointerInput(g) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val start = g.vertexAt(down.position.x, down.position.y) ?: return@awaitEachGesture
            down.consume()
            val tracer = StrokeTracer(g, start)
            var moved = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    val p = change.position
                    if (hypot(p.x - down.position.x, p.y - down.position.y) > viewConfiguration.touchSlop) moved = true
                    if (moved) {
                        tracer.moveTo(p.x, p.y)
                        onTrace(tracer.traced)
                    }
                    if (!change.pressed) {
                        val edges = tracer.traced
                        when {
                            edges.isNotEmpty() -> send(GameEvent.Stroke(edges))
                            !moved -> g.edgeAt(down.position.x, down.position.y)?.let { send(GameEvent.EdgeTapped(it)) }
                        }
                        break
                    }
                }
            } finally {
                onTrace(emptyList())
            }
        }
    }

private const val GLOW_MS = 1100L
private const val DIGIT_SIZE = 0.36f
private const val MAX_CLUE = 3
