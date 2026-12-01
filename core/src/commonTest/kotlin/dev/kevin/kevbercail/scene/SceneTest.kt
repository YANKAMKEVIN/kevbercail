package dev.kevin.kevbercail.scene

import dev.kevin.kevbercail.PEN
import dev.kevin.kevbercail.SMALL
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.solutionEdges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SceneTest {
    /** 3 x 3 cases dans un cadre de 330 x 400 : case de 90 environ. */
    private val g = BoardGeometry(PEN, 330f, 400f)

    @Test
    fun `le pre est centre avec une marge pour les piquets`() {
        assertEquals(330f / (3 + 2 * BoardGeometry.PAD), g.cell, 0.01f)
        assertEquals((330f - g.fieldWidth) / 2, g.left, 0.01f)
        assertEquals((400f - g.fieldHeight) / 2, g.top, 0.01f)
        val v = g.vertex(PEN.grid.vertex(1, 1))
        assertEquals(g.left + g.cell, v.x, 0.01f)
        val c = g.center(4)
        assertEquals(g.left + 1.5f * g.cell, c.x, 0.01f)
        val m = g.middle(PEN.grid.hEdge(1, 1))
        assertEquals(c.x, m.x, 0.01f)
        assertEquals(g.top + g.cell, m.y, 0.01f)
    }

    @Test
    fun `le doigt trouve le cote et le piquet`() {
        val grid = PEN.grid
        for (e in 0 until grid.edges) {
            val m = g.middle(e)
            assertEquals(e, g.edgeAt(m.x, m.y), "côté $e")
        }
        assertNull(g.edgeAt(-500f, -500f))
        val v = g.vertex(grid.vertex(2, 1))
        assertEquals(grid.vertex(2, 1), g.vertexAt(v.x + 3f, v.y - 3f))
        assertEquals(grid.vertex(2, 1), g.snap(v.x, v.y))
        assertNull(g.snap(v.x + g.cell * 0.5f, v.y))
        assertNull(g.vertexAt(-500f, -500f))
    }

    @Test
    fun `un trace suit les piquets - saute les rapides et revient sur ses pas`() {
        val grid = PEN.grid
        val t = StrokeTracer(g, grid.vertex(0, 0))
        val far = g.vertex(grid.vertex(2, 0))
        t.moveTo(far.x, far.y)
        assertEquals(listOf(grid.hEdge(0, 0), grid.hEdge(1, 0)), t.traced)
        val back = g.vertex(grid.vertex(1, 0))
        t.moveTo(back.x, back.y)
        assertEquals(listOf(grid.hEdge(0, 0)), t.traced)
        val down = g.vertex(grid.vertex(1, 2))
        t.moveTo(down.x, down.y)
        assertEquals(3, t.traced.size)
        assertEquals(4, t.vertices.size)
        t.moveTo(-900f, -900f)
        assertEquals(3, t.traced.size)
    }

    @Test
    fun `la scene deroule la cloture et sonne chaque bout`() {
        val timing = Timing()
        val scene = BoardScene(SMALL, timing)
        val start = Rules.initial(SMALL)
        scene.reset(start)
        val move = Rules.stroke(start, SMALL.solutionEdges()) as MoveResult.Moved
        val cues = scene.apply(move, 1_000)
        assertEquals(move.changes.size, cues.count { it.kind == CueKind.FENCE })
        assertTrue(cues.any { it.kind == CueKind.COMPLETE })
        assertTrue(cues.any { it.kind == CueKind.CLOSE })
        assertTrue(scene.isAnimating(1_000))
        val last = move.changes.last().edge
        val pose = scene.edge(last, 1_000)
        assertEquals(Mark.EMPTY, pose.from)
        assertEquals(Mark.FENCE, pose.to)
        assertEquals(0f, pose.progress)
        assertEquals(1f, scene.edge(last, 100_000).progress)
        assertEquals(-1f, scene.edge(last, 100_000).bump)
        assertFalse(scene.isAnimating(100_000))
        scene.bump(last, 2_000)
        assertTrue(scene.edge(last, 2_100).bump in 0f..1f)
        scene.celebrate(move.state, 3_000)
        assertTrue(scene.edge(last, 3_000 + timing.popMs).shine >= -1f)
        assertTrue(scene.pop(0, scene.settleAt - timing.popMs / 2) in 0f..1f)
        scene.revert(move.changes.map { it.copy(before = it.after, after = it.before) }, 50_000)
        assertEquals(Mark.EMPTY, scene.edge(last, 50_000).to)
        scene.reset(start)
        assertEquals(-1f, scene.pop(3, 0))
    }

    @Test
    fun `en mode rapide tout est instantane`() {
        val scene = BoardScene(PEN, Timing.INSTANT)
        val move = Rules.stroke(Rules.initial(PEN), PEN.solutionEdges()) as MoveResult.Moved
        scene.apply(move, 10)
        scene.celebrate(move.state, 10)
        assertFalse(scene.isAnimating(10))
        assertEquals(1f, scene.edge(move.changes[0].edge, 10).progress)
        assertTrue(BoardGeometry.overshoot(1f) == 1f && BoardGeometry.easeOut(1f) == 1f)
    }
}
