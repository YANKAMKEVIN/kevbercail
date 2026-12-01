package dev.kevin.kevbercail.domain

import dev.kevin.kevbercail.PEN
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.model.Status
import dev.kevin.kevbercail.domain.session.GameSession
import dev.kevin.kevbercail.domain.session.SavedRun
import dev.kevin.kevbercail.solutionEdges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionTest {
    private val ring = PEN.solutionEdges()

    @Test
    fun `un trace s'annule d'un coup`() {
        val s = GameSession(PEN)
        assertIs<MoveResult.Moved>(s.stroke(ring.take(3)))
        assertTrue(s.canUndo)
        val undone = s.undo()!!
        assertEquals(3, undone.size)
        assertTrue(undone.all { it.before == Mark.FENCE && it.after == Mark.EMPTY })
        assertEquals(0, s.state.fences)
        assertNull(s.undo())
        assertEquals(1, s.undos)
        assertFalse(s.isClean())
    }

    @Test
    fun `la partie se sauvegarde et se reprend`() {
        val s = GameSession(PEN)
        s.tap(ring[0])
        s.tap(ring[1])
        s.tap(ring[1])
        s.useHint()
        val saved = s.snapshot()
        val expected =
            listOf(
                GameSession.encode(ring[0], Mark.FENCE),
                GameSession.encode(ring[1], Mark.FENCE),
                GameSession.encode(ring[1], Mark.CROSS),
            )
        assertEquals(expected, saved.moves)
        val again = GameSession(PEN, saved)
        assertEquals(s.state.marks, again.state.marks)
        assertEquals(1, again.hints)
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier marquage impossible`() {
        val again = GameSession(PEN, SavedRun(listOf(GameSession.encode(ring[0], Mark.FENCE), 9_999, 3)))
        assertEquals(1, again.state.fences)
        val same = GameSession(PEN, SavedRun(listOf(GameSession.encode(ring[0], Mark.FENCE), GameSession.encode(ring[0], Mark.FENCE))))
        assertEquals(1, same.moves.size)
    }

    @Test
    fun `gagner sans aide donne trois etoiles et un sans-faute`() {
        val s = GameSession(PEN)
        s.stroke(ring)
        assertEquals(Status.WON, s.state.status)
        assertFalse(s.canUndo)
        assertEquals(3, s.stars())
        assertTrue(s.isClean())
        repeat(2) { s.useHint() }
        assertEquals(2, s.stars())
        s.useHint()
        assertEquals(1, s.stars())
    }

    @Test
    fun `recommencer efface tout`() {
        val s = GameSession(PEN)
        s.stroke(ring.take(2))
        s.stroke(ring.take(1))
        assertFalse(s.isClean())
        s.restart()
        assertEquals(0, s.state.fences)
        assertTrue(s.isClean())
        assertTrue(s.moves.isEmpty())
    }

    @Test
    fun `une tres longue partie est compactee`() {
        val s = GameSession(PEN)
        s.tap(ring[0])
        repeat(GameSession.MAX_STEPS + 5) { s.tap(ring[1]) }
        assertTrue(s.moves.size <= GameSession.MAX_OPS)
        val again = GameSession(PEN, s.snapshot())
        assertEquals(s.state.marks, again.state.marks)
        assertTrue(s.undos >= 1)
    }
}
