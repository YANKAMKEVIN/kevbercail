package dev.kevin.kevbercail.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.solver.Solver
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android, au doigt : accueil, premier niveau gagné en un glisser, île
 * surchargée annulée, pont refusé, retour système (pause), reprise après fermeture, indice, carnet et réglages.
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
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private fun moves(number: Int): List<Pair<Int, Int>> {
        val level = Campaign.level(number)
        return Solver.solve(level).first!!.flatMapIndexed { id, n -> List(n) { level.links[id].a to level.links[id].b } }
    }

    /** Glisse le doigt de l'île [from] à l'île [to] sur le plateau. */
    private fun bridge(
        from: Int,
        to: Int,
    ) {
        rule.waitTag("ile-$from")
        val board = rule.onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot
        val start =
            rule
                .onNodeWithTag("ile-$from")
                .fetchSemanticsNode()
                .boundsInRoot.center - board.topLeft
        val end =
            rule
                .onNodeWithTag("ile-$to")
                .fetchSemanticsNode()
                .boundsInRoot.center - board.topLeft
        rule.onNodeWithTag("plateau").performTouchInput { swipe(start, end, SWIPE_MS) }
        rule.waitForIdle()
    }

    private fun win(
        number: Int,
        list: List<Pair<Int, Int>> = moves(number),
    ) {
        list.forEach { (a, b) -> bridge(a, b) }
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
        rule.waitTag("ile-0")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        bridge(0, 1)
        rule.waitTag("victoire")
        capture("03-victoire")
        next()
        win(2)
        next()

        // Niveau 3 : une île surchargée s'explique, on annule.
        bridge(1, 2)
        bridge(1, 2)
        capture("04-trop-de-ponts")
        rule.tap("annuler")
        rule.tap("recommencer")
        win(LAST_LESSON - 1)
        next()

        // Niveau 4 : un pont qui en croiserait un autre est refusé.
        bridge(2, 3)
        bridge(0, 1)
        capture("05-croisement")
        rule.tap("recommencer")
        win(LAST_LESSON)
        next()
        win(LAST_LESSON + 1)
        next()

        // Niveau 6 : un pont, retour système (pause), puis l'appli se ferme et reprend la partie.
        val six = moves(LAST_LESSON + 2)
        bridge(six.first().first, six.first().second)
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
        win(LAST_LESSON + 2, six.drop(1))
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
        const val SWIPE_MS = 250L
    }
}
