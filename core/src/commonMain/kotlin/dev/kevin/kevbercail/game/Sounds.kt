package dev.kevin.kevbercail.game

import dev.kevin.kevbercail.scene.Cue
import dev.kevin.kevbercail.scene.CueKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Joue les sons d'un geste à l'instant prévu par la scène. */
internal object Sounds {
    private const val MAX_CUE_DELAY = 5_000L

    /** Au-delà, un long tracé ne fait plus sonner chaque bout : un piquet sur deux. */
    private const val DENSE = 8

    fun play(
        scope: CoroutineScope,
        deps: GameDeps,
        cues: List<Cue>,
    ) {
        if (cues.isEmpty()) return
        val dense = cues.count { it.kind == CueKind.FENCE } > DENSE
        scope.launch {
            for (cue in cues) {
                if (dense && cue.kind == CueKind.FENCE && cue.step % 2 == 1) continue
                delay((cue.at - deps.clock()).coerceAtLeast(0).coerceAtMost(MAX_CUE_DELAY))
                when (cue.kind) {
                    CueKind.FENCE -> deps.feedback.fence(cue.step)
                    CueKind.CROSS -> deps.feedback.cross()
                    CueKind.REMOVE -> deps.feedback.remove()
                    CueKind.COMPLETE -> deps.feedback.complete(cue.step)
                    CueKind.CLOSE -> deps.feedback.close()
                }
            }
        }
    }
}
