package dev.kevin.kevbercail.domain

import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.campaign.Daily
import dev.kevin.kevbercail.domain.campaign.Feature
import dev.kevin.kevbercail.domain.campaign.Lesson
import dev.kevin.kevbercail.domain.generator.Difficulty
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.domain.solver.Solver
import dev.kevin.kevbercail.solutionEdges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    private val levels = (1..Campaign.LEVELS).map { Campaign.level(it) }

    @Test
    fun `les 60 niveaux ont une solution et une seule - sans deviner`() {
        for ((i, level) in levels.withIndex()) {
            val solution = Solver.solve(level)
            assertTrue(solution.isUnique, "niveau ${i + 1}")
            assertEquals(0, solution.guesses, "niveau ${i + 1}")
            assertTrue(level.sheep.isNotEmpty(), "niveau ${i + 1}")
        }
    }

    @Test
    fun `le niveau 1 se gagne en un seul trace`() {
        val level = Campaign.level(1)
        val state = Rules.stroke(Rules.initial(level), level.solutionEdges())
        assertTrue(state is dev.kevin.kevbercail.domain.model.MoveResult.Moved && Rules.isSolved(state.state))
        assertEquals(Lesson.DRAG, Campaign.lesson(1))
        assertEquals(Lesson.CROSS, Campaign.lesson(4))
        assertNull(Campaign.lesson(5))
        assertTrue(Campaign.level(2).wolves.isNotEmpty())
        assertTrue(Campaign.level(1).wolves.isEmpty() && Campaign.level(1).clueCells.isEmpty())
        assertTrue(Campaign.level(3).clueCells.isNotEmpty())
    }

    @Test
    fun `la courbe monte - de paturage en paturage`() {
        val scores = levels.map { Difficulty.score(it) }
        val means = scores.chunked(Campaign.STAGE).map { it.average() }
        for (i in 1 until means.size) assertTrue(means[i] > means[i - 1], "pâturage ${i + 1}")
        // Les niveaux corsés dépassent la moyenne de leur pâturage.
        for (n in 6..Campaign.LEVELS) {
            if (Campaign.isHard(n)) assertTrue(scores[n - 1] >= means[Campaign.stage(n)], "niveau $n")
        }
        assertTrue(levels.last().grid.cells > levels[4].grid.cells)
    }

    @Test
    fun `paturages - coffres et nouveautes`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(200))
        assertTrue(Campaign.isHard(10) && Campaign.isHard(15) && !Campaign.isHard(5) && !Campaign.isHard(11))
        assertEquals(Feature.BIG_FIELD, Campaign.unlockedAt(11))
        assertNull(Campaign.unlockedAt(12))
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(2, Campaign.chests(25))
        assertEquals(6, Campaign.chests(99))
        assertEquals(1, Campaign.params(21).sheep)
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
    }

    @Test
    fun `apres 60 - le chemin continue sans fin`() {
        for (n in listOf(61, 75)) assertTrue(Solver.solve(Campaign.level(n)).isUnique, "niveau $n")
    }

    @Test
    fun `le pre du jour est le meme pour tous et a une seule solution`() {
        for (i in 0L until 5L) {
            val level = Daily.level(20_800 + i)
            assertTrue(Solver.solve(level).isUnique)
            assertEquals(level, Daily.level(20_800 + i))
        }
        assertEquals(4, Daily.nextStreak(10, 9, 3))
        assertEquals(3, Daily.nextStreak(9, 9, 3))
        assertEquals(1, Daily.nextStreak(12, 9, 3))
        assertEquals(3, Daily.liveStreak(10, 9, 3))
        assertEquals(0, Daily.liveStreak(11, 9, 3))
    }
}
