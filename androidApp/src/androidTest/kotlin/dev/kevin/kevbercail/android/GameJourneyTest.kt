package dev.kevin.kevbercail.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.rules.Loops
import dev.kevin.kevbercail.domain.solver.Solver
import dev.kevin.kevbercail.scene.BoardGeometry
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android, au doigt : accueil, premier niveau gagné en un tour de doigt,
 * clôture de trop annulée, croix posée, retour système (pause), reprise après fermeture, indice, carnet et réglages.
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevbercail", 0)
            .edit()
            .clear()
            // La CI tourne en anglais : le parcours se joue en français, la langue d'origine du jeu.
            .putString(LanguagePreference.KEY, AppLanguage.FRENCH.code)
            .commit()
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    /** Le tour de l'enclos de la seule solution, piquet après piquet. */
    private fun loopOf(number: Int): List<Int> {
        val level = Campaign.level(number)
        val fences = Solver.fences(level, Solver.solve(level).first!!)
        return Loops.walk(level.grid, fences.indices.filter { fences[it] })
    }

    /** Glisse le doigt de piquet en piquet le long de [vertices] sur le plateau du niveau [number]. */
    private fun trace(
        number: Int,
        vertices: List<Int>,
    ) {
        rule.waitTag("plateau")
        val size = rule.onNodeWithTag("plateau").fetchSemanticsNode().size
        val g = BoardGeometry(Campaign.level(number), size.width.toFloat(), size.height.toFloat())
        val points = vertices.map { g.vertex(it).let { p -> Offset(p.x, p.y) } }
        rule.onNodeWithTag("plateau").performTouchInput {
            down(points.first())
            points.zipWithNext().forEach { (a, b) ->
                for (i in 1..STEPS) moveTo(a + (b - a) * (i / STEPS.toFloat()), STEP_MS)
            }
            up()
        }
        rule.waitForIdle()
    }

    private fun win(number: Int) {
        trace(number, loopOf(number))
        rule.waitTag("victoire")
    }

    private fun next() {
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    @Test
    fun deLAccueilAuSixiemeNiveau() {
        // Premier geste : accueil, un bouton, le plateau. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("case-0")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        win(1)
        capture("03-victoire")
        next()
        win(2)
        next()

        // Niveau 3 : une clôture contre le 0 s'explique, on annule.
        val grid = Campaign.level(LAST_LESSON - 1).grid
        trace(LAST_LESSON - 1, listOf(grid.vertex(2, 2), grid.vertex(3, 2)))
        capture("04-trop-de-cloture")
        rule.tap("annuler")
        rule.tap("recommencer")
        win(LAST_LESSON - 1)
        next()

        // Niveau 4 : toucher deux fois un côté y pose une croix.
        val middle =
            rule.onNodeWithTag("plateau").fetchSemanticsNode().size.let {
                BoardGeometry(Campaign.level(LAST_LESSON), it.width.toFloat(), it.height.toFloat()).middle(0)
            }
        repeat(2) {
            rule.onNodeWithTag("plateau").performTouchInput { click(Offset(middle.x, middle.y)) }
            rule.waitForIdle()
        }
        capture("05-croix")
        rule.tap("recommencer")
        win(LAST_LESSON)
        next()
        win(LAST_LESSON + 1)
        next()

        // Niveau 6 : un bout de clôture, retour système (pause), puis l'appli se ferme et reprend la partie.
        trace(LAST_LESSON + 2, loopOf(LAST_LESSON + 2).takeLast(2))
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("06-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("07-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        rule.tap("indice")
        capture("08-reprise-indice")
        win(LAST_LESSON + 2)
        capture("09-victoire")
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Carnet et réglages.
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("10-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("11-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val LAST_LESSON = 4
        const val STEPS = 6
        const val STEP_MS = 16L
    }
}
