package dev.kevin.kevbercail.game

import dev.kevin.kevbercail.FakeProgressRepository
import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.campaign.Daily
import dev.kevin.kevbercail.domain.campaign.Feature
import dev.kevin.kevbercail.domain.campaign.Lesson
import dev.kevin.kevbercail.domain.model.DailyProgress
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.Progress
import dev.kevin.kevbercail.domain.model.Status
import dev.kevin.kevbercail.domain.session.Hint
import dev.kevin.kevbercail.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevbercail.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevbercail.domain.usecase.RecordWinUseCase
import dev.kevin.kevbercail.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevbercail.domain.usecase.SaveRunUseCase
import dev.kevin.kevbercail.scene.Timing
import dev.kevin.kevbercail.solutionEdges
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun fence(step: Int) = log.add("fence$step").let { }

    override fun cross() = log.add("cross").let { }

    override fun remove() = log.add("remove").let { }

    override fun complete(step: Int) = log.add("complete$step").let { }

    override fun close() = log.add("close").let { }

    override fun fault() = log.add("fault").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.event(
        c: GameController,
        vararg events: GameEvent,
    ) {
        events.forEach { c.onEvent(it) }
        settle()
    }

    private fun at(number: Int) = FakeProgressRepository(Progress(level = number, stars = List(number - 1) { 3 }))

    @Test
    fun `le premier niveau montre le trace entier et se gagne en un geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertEquals(Lesson.DRAG, c.state.value.lesson)
            val path = assertNotNull(c.state.value.pointAt).path
            assertEquals(11, path.size)
            assertEquals(path.first(), path.last())
            assertEquals(Feature.BIG_FIELD, c.state.value.upcoming)
            assertEquals(0, c.state.value.done)
            assertEquals(10, c.state.value.total)
            event(c, GameEvent.Stroke(c.level.solutionEdges()))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(10, won.fences)
            assertEquals(6, won.sheep)
            assertTrue(won.clean)
            assertEquals(10, c.state.value.done)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertTrue("close" in feedback.log)
            assertEquals("win", feedback.log.last())
            // Plus rien ne bouge sous la fenêtre.
            event(c, GameEvent.RestartClicked, GameEvent.UndoClicked, GameEvent.HintClicked, GameEvent.EdgeTapped(0))
            assertEquals(Status.WON, c.state.value.game.status)
        }

    @Test
    fun `au deuxieme niveau la main montre le cote entre mouton et loup`() =
        runTest {
            val c = controller(GameMode.Route(2), at(2))
            assertEquals(Lesson.WOLF, c.state.value.lesson)
            assertEquals(
                2,
                c.state.value.pointAt
                    ?.path
                    ?.size,
            )
            // Un mauvais bout : la main montre lequel retirer.
            val wrong = (0 until c.level.grid.edges).first { it !in c.level.solutionEdges() }
            event(c, GameEvent.EdgeTapped(wrong))
            assertEquals(
                c.level.grid
                    .endsOf(wrong)
                    .toList(),
                c.state.value.pointAt
                    ?.path,
            )
        }

    @Test
    fun `chaque geste est sauvegarde et la partie reprend`() =
        runTest {
            val repo = at(3)
            val c = controller(GameMode.Route(3), repo)
            val e = c.level.solutionEdges().first()
            event(c, GameEvent.EdgeTapped(e))
            assertEquals(
                1,
                repo.progress.value.run
                    ?.moves
                    ?.size,
            )
            val again = controller(GameMode.Route(3), repo)
            assertEquals(Mark.FENCE, again.state.value.game.marks[e])
            assertTrue(again.state.value.canUndo)
            assertEquals(1f, again.scene.edge(e, currentTime).progress)
            // La partie d'un autre niveau n'est pas reprise.
            assertFalse(controller(GameMode.Route(2), repo).state.value.canUndo)
        }

    @Test
    fun `une faute est expliquee - sonne - puis s'annule d'un toucher`() =
        runTest {
            val repo = at(3)
            val c = controller(GameMode.Route(3), repo)
            val g = c.level.grid
            val v = g.vertex(1, 1)
            event(c, GameEvent.Stroke(g.edgesAt(v).take(3)))
            assertTrue(
                c.state.value.faults
                    .any { it is Fault.Fork },
            )
            assertTrue("fault" in feedback.log)
            event(c, GameEvent.UndoClicked)
            assertEquals(emptyList(), c.state.value.faults)
            assertEquals("undo", feedback.log.last())
            assertEquals(
                1,
                repo.progress.value.run
                    ?.undos ?: 1,
            )
            event(c, GameEvent.Stroke(c.level.solutionEdges()))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertFalse(won.clean)
        }

    @Test
    fun `l'indice explique sans jouer et coute une etoile`() =
        runTest {
            val repo = at(5)
            val c = controller(GameMode.Route(5), repo)
            assertNull(c.state.value.pointAt)
            event(c, GameEvent.HintClicked)
            assertIs<Hint.Place>(c.state.value.hint)
            assertEquals(0, c.state.value.game.fences)
            c.onEvent(GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            event(c, GameEvent.HintClicked)
            event(c, GameEvent.Stroke(c.level.solutionEdges()))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(2, won.stars)
            assertEquals(2, won.hints)
            assertEquals(
                2,
                repo.progress.value.stars
                    .last(),
            )
        }

    @Test
    fun `recommencer efface la cloture et la partie sauvegardee`() =
        runTest {
            val repo = at(3)
            val c = controller(GameMode.Route(3), repo)
            event(c, GameEvent.Stroke(c.level.solutionEdges().take(2)))
            event(c, GameEvent.RestartClicked)
            assertEquals(0, c.state.value.game.fences)
            assertNull(repo.progress.value.run)
            assertFalse(c.state.value.canUndo)
            event(c, GameEvent.UndoClicked)
            assertFalse("undo" in feedback.log)
        }

    @Test
    fun `la pause s'ouvre et se referme sans toucher au plateau`() =
        runTest {
            val c = controller(GameMode.Route(2), at(2))
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            event(c, GameEvent.EdgeTapped(0), GameEvent.HintClicked, GameEvent.UndoClicked)
            assertEquals(0, c.state.value.game.fences)
            assertNull(c.state.value.hint)
            c.onEvent(GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            c.onEvent(GameEvent.ResumeClicked)
            c.onEvent(GameEvent.NextClicked)
            c.onEvent(GameEvent.HomeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `le dixieme niveau ouvre le coffre et annonce la nouveaute`() =
        runTest {
            val repo = at(10)
            val c = controller(GameMode.Route(10), repo)
            assertNull(c.state.value.lesson)
            event(c, GameEvent.Stroke(c.level.solutionEdges()))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Feature.BIG_FIELD, won.unlocks)
            assertEquals(11, repo.progress.value.level)
            assertTrue(won.title in 0 until GameController.VICTORY_TITLES)
        }

    @Test
    fun `apres la transhumance il n'y a plus de coffre ni de nouveaute`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 70, stars = List(69) { 1 }))
            val c = controller(GameMode.Route(70), repo)
            assertNull(c.state.value.upcoming)
            event(c, GameEvent.Stroke(c.level.solutionEdges()))
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(-1, won.chest)
            assertEquals(0, won.toChest)
            assertNull(won.unlocks)
        }

    @Test
    fun `le pre du jour garde sa partie et fait avancer la serie`() =
        runTest {
            val day = 20_800L
            val repo = FakeProgressRepository(Progress(daily = DailyProgress(lastWin = day - 1, streak = 2, bestStreak = 2)))
            val c = controller(GameMode.Daily(day), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.upcoming)
            val edges = Daily.level(day).solutionEdges()
            event(c, GameEvent.EdgeTapped(edges.first()))
            assertEquals(day, repo.progress.value.daily.runDay)
            assertNotNull(repo.progress.value.daily.run)
            val again = controller(GameMode.Daily(day), repo)
            assertTrue(again.state.value.canUndo)
            event(again, GameEvent.Stroke(edges.drop(1)))
            val won = assertIs<Overlay.Won>(again.state.value.overlay)
            assertEquals(3, won.streak)
            assertNull(repo.progress.value.daily.run)
            assertEquals(1, repo.progress.value.level)
            val stale = FakeProgressRepository(Progress(daily = DailyProgress(runDay = day - 1, run = repo.progress.value.run)))
            assertFalse(controller(GameMode.Daily(day), stale).state.value.canUndo)
        }

    @Test
    fun `la victoire attend la fin des animations et les sons suivent la scene`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            c.onEvent(GameEvent.Stroke(c.level.solutionEdges()))
            advanceTimeBy(10)
            assertEquals(Status.WON, c.state.value.game.status)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertTrue(c.scene.isAnimating(currentTime))
            advanceTimeBy(c.scene.settleAt - currentTime)
            // Animations finies : la grille résolue reste seule à l'écran un moment.
            advanceTimeBy(Timing().solvedHoldMs - 1)
            assertEquals(Overlay.None, c.state.value.overlay)
            advanceTimeBy(2)
            runCurrent()
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals("win", feedback.log.last())
        }

    @Test
    fun `toucher fait tourner cloture - croix et vide - avec leurs sons`() =
        runTest {
            val c = controller(GameMode.Route(4), at(4))
            assertEquals(Lesson.CROSS, c.state.value.lesson)
            event(c, GameEvent.EdgeTapped(0), GameEvent.EdgeTapped(0), GameEvent.EdgeTapped(0))
            assertEquals(listOf("fence0", "cross", "remove"), feedback.log.filter { it in setOf("fence0", "cross", "remove") })
            assertEquals(Mark.EMPTY, c.state.value.game.marks[0])
            assertTrue(Campaign.level(4).clues.contains(0))
            // Un tracé vide ne fait rien.
            event(c, GameEvent.Stroke(emptyList()))
            assertEquals(3, feedback.log.count { it in setOf("fence0", "cross", "remove") })
        }
}
