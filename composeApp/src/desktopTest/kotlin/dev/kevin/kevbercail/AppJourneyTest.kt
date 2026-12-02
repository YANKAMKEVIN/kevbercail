package dev.kevin.kevbercail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevbercail.di.appModules
import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.campaign.Daily
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.Progress
import dev.kevin.kevbercail.domain.repository.ProgressRepository
import dev.kevin.kevbercail.domain.rules.Loops
import dev.kevin.kevbercail.domain.solver.Solver
import dev.kevin.kevbercail.domain.usecase.TodayUseCase
import dev.kevin.kevbercail.presentation.AppConfig
import dev.kevin.kevbercail.presentation.home.HomeViewModel
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait), au doigt sur le plateau :
 * du premier lancement au premier coffre, avec clôture de trop annulée, croix posée, pause, reprise,
 * indice, pré du jour, carnet et réglages.
 * Puis les contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place du
 * bouton principal, aucun toucher sans effet.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(frenchStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Le tour de l'enclos de la seule solution, piquet après piquet, en revenant au départ. */
    private fun loopOf(level: Level): List<Int> {
        val inside = Solver.solve(level).first!!
        val fences = Solver.fences(level, inside)
        return Loops.walk(level.grid, fences.indices.filter { fences[it] })
    }

    /** Glisse le doigt de piquet en piquet le long de [vertices], comme un joueur, puis lâche. */
    private fun ComposeUiTest.trace(
        level: Level,
        vertices: List<Int>,
    ) {
        waitTag("plateau")
        val size = onNodeWithTag("plateau").fetchSemanticsNode().size
        val g = BoardGeometry(level, size.width.toFloat(), size.height.toFloat())
        val points = vertices.map { g.vertex(it).let { p -> Offset(p.x, p.y) } }
        onNodeWithTag("plateau").performTouchInput {
            down(points.first())
            points.zipWithNext().forEach { (a, b) ->
                for (i in 1..STEPS) moveTo(a + (b - a) * (i / STEPS.toFloat()), STEP_MS)
            }
            up()
        }
        waitForIdle()
    }

    /** Touche le milieu du côté [edge], sans glisser. */
    private fun ComposeUiTest.touch(
        level: Level,
        edge: Int,
    ) {
        waitTag("plateau")
        val size = onNodeWithTag("plateau").fetchSemanticsNode().size
        val m = BoardGeometry(level, size.width.toFloat(), size.height.toFloat()).middle(edge)
        onNodeWithTag("plateau").performTouchInput { click(Offset(m.x, m.y)) }
        waitForIdle()
    }

    /** Toute la clôture d'un seul geste : un tour complet de l'enclos. */
    private fun ComposeUiTest.win(level: Level) {
        trace(level, loopOf(level))
        waitTag("victoire")
    }

    @Test
    fun `du premier lancement au premier coffre - puis pre du jour - carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstLevels()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            albumAndSettings()
        }

    /**
     * Un écran, un bouton : le premier niveau se gagne en un seul tour de doigt montré par la main.
     * Puis une règle par niveau : le loup dehors, le compte (une clôture de trop s'explique et
     * s'annule), la croix posée en touchant deux fois un côté.
     */
    private fun ComposeUiTest.firstLevels() {
        waitTag("ecran-accueil")
        assertFalse(exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        waitTag("main")
        win(Campaign.level(1))
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()

        win(Campaign.level(2))
        next()

        // Niveau 3 : une clôture contre le 0, c'est trop ; on annule, on recommence, on gagne.
        val third = Campaign.level(3)
        val grid = third.grid
        val tooMuch = listOf(grid.vertex(2, 2), grid.vertex(3, 2))
        trace(third, tooMuch)
        assertEquals(1, progress.run?.moves?.size)
        assertTrue(exists("conseil"))
        tap("annuler")
        assertEquals(0, progress.run?.moves?.size ?: 0)
        trace(third, tooMuch)
        tap("recommencer")
        assertNull(progress.run)
        win(third)
        next()

        // Niveau 4 : toucher un côté pose la clôture, le toucher encore la change en croix.
        val fourth = Campaign.level(4)
        touch(fourth, 0)
        touch(fourth, 0)
        assertEquals(Mark.CROSS.ordinal, progress.run?.moves?.last())
        tap("recommencer")
        win(fourth)
        next()

        win(Campaign.level(LAST_LESSON + 1))
        next()
    }

    /** Niveau 6 : un bout de clôture, pause, accueil ; la partie est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val level = Campaign.level(LAST_LESSON + 2)
        val loop = loopOf(level)
        trace(level, loop.takeLast(2))
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(1, progress.run?.moves?.size)
        // Le défi du jour n'ouvre qu'après le niveau DAILY_FROM.
        assertEquals(progress.level > HomeViewModel.DAILY_FROM, exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("annuler"))
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        win(level)
        assertTrue(exists("performance"))
        assertEquals(2, progress.stars.last())
        next()
    }

    /** Jusqu'au niveau 10 : le coffre du premier pré s'ouvre. */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in LAST_LESSON + 3..Campaign.STAGE) {
            win(Campaign.level(n))
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Pré du jour : une victoire fait naître la série, puis il se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        tap("jour")
        waitTag("ecran-partie")
        win(Daily.level(day))
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        tap("jour")
        assertTrue(exists("ecran-accueil"))
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("pre-0"))
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 70 et 80 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : le plateau est le deuxième écran.
            tap("jouer")
            waitTag("ecran-partie")
            assertTrue(exists("case-0"))
            assertTargets("niveau 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            waitGone("pause-fenetre")
            win(Campaign.level(1))
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes sur les plateaux les plus denses`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2, Campaign.STAGE * 4, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("niveau $level")
                // Les piquets du plus grand pré restent faciles à suivre du doigt : un côté tracé, un geste gardé.
                val field = Campaign.level(level)
                trace(field, loopOf(field).take(2))
                assertEquals(1, progress.run?.moves?.size)
                tap("pause")
                tap("accueil")
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 8, stars = List(7) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf("jouer" to "ecran-partie", "jour" to "ecran-partie", "carnet" to "ecran-carnet", "reglages" to "ecran-reglages")
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val STEPS = 6
        const val STEP_MS = 16L
        const val LAST_LESSON = 4
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 5.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}

/** La CI tourne en anglais : les parcours se jouent en français, la langue d'origine du jeu. */
private fun frenchStore(): MemoryStore = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
