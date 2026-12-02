package dev.kevin.kevbercail.game

import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.campaign.Daily
import dev.kevin.kevbercail.domain.campaign.Feature
import dev.kevin.kevbercail.domain.campaign.Lesson
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.model.Status
import dev.kevin.kevbercail.domain.rules.Loops
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.domain.session.GameSession
import dev.kevin.kevbercail.domain.session.Hint
import dev.kevin.kevbercail.domain.session.Hints
import dev.kevin.kevbercail.domain.session.SavedRun
import dev.kevin.kevbercail.domain.solver.Solver
import dev.kevin.kevbercail.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevbercail.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevbercail.domain.usecase.RecordWinUseCase
import dev.kevin.kevbercail.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevbercail.domain.usecase.SaveRunUseCase
import dev.kevin.kevbercail.scene.BoardScene
import dev.kevin.kevbercail.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul du solveur (indices, geste du tutoriel). */
    val solver: CoroutineDispatcher,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il applique les gestes aux règles, programme la scène
 * animée et les sons, sauvegarde à chaque coup, montre les règles enfreintes et présente la victoire
 * une fois les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    val level: Level
    private val session: GameSession
    val scene: BoardScene
    private val mutable: MutableStateFlow<GameUiState>
    private var outcome: Job? = null
    private var analysis: Job? = null

    /** La clôture de la solution, dans l'ordre du tour (pour le tutoriel du tracé). */
    private val loop: List<Int>

    val state: StateFlow<GameUiState>

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun?
        when (mode) {
            is GameMode.Route -> {
                level = Campaign.level(mode.number)
                saved = progress.run.takeIf { mode.number == progress.level }
            }
            is GameMode.Daily -> {
                level = Daily.level(mode.day)
                saved = progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        }
        val fences =
            Solver
                .solve(level, limit = 1)
                .first
                ?.let { Solver.fences(level, it) }
                .orEmpty()
        loop = Loops.walk(level.grid, fences.indices.filter { fences[it] })
        session = GameSession(level, saved ?: SavedRun())
        scene = BoardScene(level, deps.timing).also { it.reset(session.state) }
        mutable = MutableStateFlow(snapshot(GameUiState(mode, session.state, total = fences.count { it })))
        state = mutable.asStateFlow()
        analyse()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.EdgeTapped -> play { session.tap(event.edge) }
            is GameEvent.Stroke -> play { session.stroke(event.edges) }
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    private fun play(move: () -> MoveResult) {
        if (state.value.overlay != Overlay.None) return
        val before = state.value.faults
        val result = move()
        if (result !is MoveResult.Moved) return
        val now = deps.clock()
        Sounds.play(scope, deps, scene.apply(result, now))
        save()
        mutable.update { snapshot(it).copy(hint = null) }
        val faults = state.value.faults
        if (faults.any { it !in before }) deps.feedback.fault()
        if (result.state.status == Status.WON) won() else analyse()
    }

    private fun undo() {
        if (state.value.overlay != Overlay.None) return
        val changes = session.undo() ?: return
        scene.revert(changes, deps.clock())
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(hint = null) }
        analyse()
    }

    private fun restart() {
        if (session.state.status == Status.WON) return
        outcome?.cancel()
        session.restart()
        scene.reset(session.state)
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null) }
        analyse()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        deps.feedback.hint()
        session.useHint()
        save()
        val current = session.state
        scope.launch {
            val hint = withContext(deps.solver) { Hints.hintFor(current) }
            if (session.state !== current) return@launch
            edgeOf(hint)?.let { scene.bump(it, deps.clock()) }
            mutable.update { it.copy(hint = hint) }
        }
    }

    /** Pendant le tutoriel, cherche en arrière-plan le prochain geste à montrer du doigt. */
    private fun analyse() {
        analysis?.cancel()
        val lesson = lesson()
        if (session.state.status != Status.PLAYING || lesson == null) return
        if (lesson == Lesson.DRAG && session.state.fences == 0) {
            mutable.update { it.copy(pointAt = Pointer(loop)) }
            return
        }
        val current = session.state
        analysis =
            scope.launch {
                val hint = withContext(deps.solver) { Hints.hintFor(current) }
                if (session.state !== current) return@launch
                mutable.update { it.copy(pointAt = edgeOf(hint)?.let { e -> Pointer(level.grid.endsOf(e).toList()) }) }
            }
    }

    private fun edgeOf(hint: Hint): Int? =
        when (hint) {
            is Hint.Place -> hint.edge
            is Hint.Remove -> hint.edge
            Hint.None -> null
        }

    private fun won() {
        val stars = session.stars()
        val seed = (mode as? GameMode.Route)?.number ?: ((mode as GameMode.Daily).day % VICTORY_TITLES).toInt()
        val base =
            Overlay.Won(
                stars = stars,
                title = (seed * TITLE_STEP + stars) % VICTORY_TITLES,
                fences = session.state.fences,
                sheep = level.sheep.size,
                hints = session.hints,
                clean = session.isClean(),
                toChest = 0,
                chest = -1,
                unlocks = null,
                streak = 0,
            )
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val onRoute = mode.number <= Campaign.LEVELS
                    base.copy(
                        toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    base.copy(
                        streak =
                            deps
                                .observeProgress()
                                .value.daily.streak,
                    )
                }
            }
        scene.celebrate(session.state, scene.settleAt.coerceAtLeast(deps.clock()))
        outcome?.cancel()
        outcome =
            scope.launch {
                // On savoure la grille résolue un instant avant que la fenêtre ne la recouvre.
                delay((scene.settleAt - deps.clock()).coerceAtLeast(0) + deps.timing.solvedHoldMs)
                deps.feedback.win()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState =
        previous.copy(
            game = session.state,
            canUndo = session.canUndo,
            faults = Rules.faults(session.state),
            lesson = lesson(),
            upcoming = upcoming(),
            pointAt = null,
        )

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
    }
}
