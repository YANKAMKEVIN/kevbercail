package dev.kevin.kevbercail.domain

import dev.kevin.kevbercail.OPEN
import dev.kevin.kevbercail.PEN
import dev.kevin.kevbercail.SMALL
import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.generator.Difficulty
import dev.kevin.kevbercail.domain.generator.GenParams
import dev.kevin.kevbercail.domain.generator.LevelGenerator
import dev.kevin.kevbercail.domain.generator.Region
import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.Grid
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.solver.Deduction
import dev.kevin.kevbercail.domain.solver.Relations
import dev.kevin.kevbercail.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    @Test
    fun `les relations retiennent meme cote et cotes opposes`() {
        val rel = Relations(4)
        assertEquals(Relations.UNKNOWN, rel.relation(0, 1))
        assertEquals(Relations.Link.ADDED, rel.link(0, 1, Relations.DIFFERENT))
        assertEquals(Relations.Link.ADDED, rel.link(1, 2, Relations.DIFFERENT))
        assertEquals(Relations.SAME, rel.relation(0, 2))
        assertEquals(Relations.Link.KNOWN, rel.link(2, 0, Relations.SAME))
        assertEquals(Relations.Link.CONFLICT, rel.link(2, 0, Relations.DIFFERENT))
        val copy = rel.copy()
        copy.link(0, copy.outside, Relations.SAME)
        assertEquals(true, copy.inside(1))
        assertEquals(false, copy.inside(2))
        assertNull(rel.inside(1))
        assertEquals(4, rel.nodes)
    }

    @Test
    fun `un mouton cerne de loups a une seule cloture`() {
        val solution = Solver.solve(PEN)
        assertTrue(solution.isUnique)
        assertEquals(0, solution.guesses)
        assertEquals(listOf(4), solution.first!!.indices.filter { solution.first!![it] })
        assertEquals(4, Solver.fences(PEN, solution.first!!).count { it })
    }

    @Test
    fun `un pre sans indice a plusieurs clotures`() {
        val solution = Solver.solve(OPEN)
        assertEquals(2, solution.solutions.size)
        assertFalse(solution.isUnique)
        assertTrue(solution.guesses > 0)
    }

    @Test
    fun `un chiffre et un mouton suffisent parfois`() {
        assertTrue(Solver.solve(SMALL).isUnique)
    }

    @Test
    fun `un pre contradictoire n'a pas de solution`() {
        // Le mouton du milieu ne peut pas être enclos sans le loup qui le coupe du reste : 0 interdit tout.
        assertNull(Solver.solve(Level.parse("0M")).first)
        assertNull(Solver.solve(Level(1, 1, listOf(Level.NO_CLUE), listOf(Animal.WOLF))).first)
    }

    @Test
    fun `la recherche s'arrete au budget`() {
        val solution = Solver.solve(OPEN, budget = 1)
        assertTrue(solution.exhausted)
        assertFalse(solution.isUnique)
    }

    @Test
    fun `la deduction respecte la connexite`() {
        val level = Level.parse("MLM")
        val d = Deduction(level)
        val rel = d.start()!!
        assertTrue(d.propagate(rel))
        // Les deux moutons sont séparés par un loup : une seule clôture ne peut pas les réunir.
        assertFalse(d.connectable(rel))
        assertNull(Solver.solve(level).first)
        // Un loup cerné de moutons ne rejoint pas le bord.
        assertNull(Solver.solve(Level.parse(".M.", "MLM", ".M.")).first)
    }

    @Test
    fun `l'enclos pousse d'un seul tenant - sans trou ni damier`() {
        val grid = Grid(6, 6)
        repeat(20) { seed ->
            val inside = Region.grow(grid, 0.5, 0.6, Mulberry32(seed.toLong()))
            assertTrue(Region.outsideOpen(grid, inside), "graine $seed")
            assertTrue(inside.count { it } >= 2)
            val clues = Region.clues(grid, inside)
            assertTrue(clues.all { it in 0..3 })
        }
        assertFalse(Region.outsideOpen(Grid(3, 3), BooleanArray(9) { it != 4 }))
    }

    @Test
    fun `le generateur donne des pres a solution unique - reproductibles`() {
        val params = GenParams(5, 5, sheep = 2, wolves = 2, target = 40)
        for (seed in 1L..8L) {
            val level = LevelGenerator.generate(params, seed)
            assertTrue(Solver.solve(level).isUnique, "graine $seed")
            assertEquals(2, level.sheep.size)
            assertEquals(2, level.wolves.size)
            assertEquals(level, LevelGenerator.generate(params, seed))
        }
    }

    @Test
    fun `viser plus haut donne un pre plus difficile`() {
        val easy = LevelGenerator.generate(GenParams(5, 5, target = 20), 7)
        val hard = LevelGenerator.generate(GenParams(5, 5, target = 60), 7)
        assertTrue(Difficulty.score(easy) < Difficulty.score(hard))
        assertTrue(easy.clueCells.size > hard.clueCells.size)
        val full = LevelGenerator.generate(GenParams(4, 4), 3)
        assertTrue(Solver.solve(full).isUnique)
    }

    @Test
    fun `un pre impossible a generer est signale`() {
        assertFailsWith<IllegalStateException> { LevelGenerator.generate(GenParams(3, 3, maxGuesses = -1), 1) }
    }

    @Test
    fun `la difficulte suit la taille et le silence du pre`() {
        assertTrue(Difficulty.score(PEN) < Difficulty.score(Campaign.level(10)))
        assertTrue(Difficulty.score(Campaign.level(10)) < Difficulty.score(Campaign.level(60)))
    }
}
