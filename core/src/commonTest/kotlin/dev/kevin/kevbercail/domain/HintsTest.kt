package dev.kevin.kevbercail.domain

import dev.kevin.kevbercail.OPEN
import dev.kevin.kevbercail.PEN
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.domain.session.Hint
import dev.kevin.kevbercail.domain.session.HintReason
import dev.kevin.kevbercail.domain.session.Hints
import dev.kevin.kevbercail.domain.session.LocalRules
import dev.kevin.kevbercail.fence
import dev.kevin.kevbercail.left
import dev.kevin.kevbercail.solutionEdges
import dev.kevin.kevbercail.tap
import dev.kevin.kevbercail.top
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HintsTest {
    @Test
    fun `un mouton contre un loup - la cloture passe entre eux`() {
        val hint = assertIs<Hint.Place>(Hints.hintFor(Rules.initial(PEN)))
        assertEquals(Mark.FENCE, hint.mark)
        assertEquals(HintReason.SHEEP_WOLF, hint.reason)
        assertEquals(4, hint.cell)
    }

    @Test
    fun `un chiffre qui a besoin de tous ses cotes`() {
        // Le 3 du coin a trois côtés libres sur quatre une fois la croix posée à droite.
        val level = Level.parse("3.", "..")
        val state = Rules.initial(level).tap(level.left(1, 0), level.left(1, 0))
        val all = LocalRules.deductions(state).filter { it.reason == HintReason.CLUE_ALL }
        assertEquals(3, all.size)
        assertTrue(all.all { it.cell == 0 && it.mark == Mark.FENCE })
    }

    @Test
    fun `un zero laisse ses cotes libres`() {
        val level = Level.parse("0M")
        val full = LocalRules.deductions(Rules.initial(level)).filter { it.reason == HintReason.CLUE_FULL }
        assertEquals(4, full.size)
    }

    @Test
    fun `la cloture continue - s'arrete aux coins pleins - evite les culs-de-sac`() {
        val level = Level.parse("...", "...")
        val g = level.grid
        // Un bout qui arrive au coin haut gauche : la seule sortie est vers le bas.
        val one = Rules.initial(level).fence(listOf(level.top(0, 0)))
        val keep = LocalRules.deductions(one).filter { it.reason == HintReason.KEEP_GOING }
        assertTrue(keep.any { it.edge == level.left(0, 0) && it.vertex == g.vertex(0, 0) })
        // Deux bouts au même piquet : les autres côtés restent libres.
        val two = one.fence(listOf(level.top(1, 0)))
        assertTrue(LocalRules.deductions(two).any { it.reason == HintReason.CORNER_FULL && it.edge == level.left(1, 0) })
        // Un coin dont une sortie est barrée : l'autre aussi.
        val crossed = Rules.initial(level).tap(level.top(0, 0), level.top(0, 0))
        assertTrue(LocalRules.deductions(crossed).any { it.reason == HintReason.DEAD_END && it.edge == level.left(0, 0) })
    }

    @Test
    fun `deux voisins du meme cote n'ont pas de cloture entre eux`() {
        val level = Level.parse("MM", "LL")
        val same = LocalRules.deductions(Rules.initial(level)).filter { it.reason == HintReason.SAME_SIDE }
        assertTrue(same.any { it.edge == level.left(1, 0) })
        assertTrue(same.any { it.edge == level.left(1, 1) })
        assertTrue(same.all { it.mark == Mark.CROSS })
    }

    @Test
    fun `une cloture de trop est a retirer - en citant le chiffre deborde`() {
        val level = Level.parse("M1", "..")
        val solution = level.solutionEdges()
        val wrong = (0 until level.grid.edges).first { it !in solution && it in level.grid.sidesOf(1) }
        val state = Rules.initial(level).fence(solution.filter { it in level.grid.sidesOf(1) } + wrong)
        val hint = assertIs<Hint.Remove>(Hints.hintFor(state))
        assertEquals(Mark.FENCE, hint.mark)
        assertEquals(1, hint.cell)
    }

    @Test
    fun `une cloture ou une croix contraire a la solution est signalee`() {
        val solution = PEN.solutionEdges()
        val outside = (0 until PEN.grid.edges).first { it !in solution }
        assertEquals(Hint.Remove(outside, Mark.FENCE), Hints.hintFor(Rules.initial(PEN).tap(outside)))
        val crossed = Rules.initial(PEN).tap(solution[0], solution[0])
        assertEquals(Hint.Remove(solution[0], Mark.CROSS), Hints.hintFor(crossed))
    }

    @Test
    fun `une croix utile est conseillee - sinon le prochain bout de la chaine`() {
        val level = Level.parse("3.", "..", "M.")
        val start = Rules.initial(level)
        val hint = Hints.hintFor(start)
        assertTrue(hint is Hint.Place)
        // Sans aucune déduction d'un coup d'œil, l'indice donne le prochain bout de la seule clôture.
        val chain = Hints.hintFor(Rules.initial(Level.parse("...", ".M.", "..2")))
        assertTrue(chain is Hint.Place)
    }

    @Test
    fun `sans solution sure - pas d'indice`() {
        assertEquals(Hint.None, Hints.hintFor(Rules.initial(OPEN), budget = 1))
        assertEquals(Hint.None, Hints.hintFor(Rules.initial(Level.parse("MLM"))))
    }
}
