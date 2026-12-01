package dev.kevin.kevbercail.domain

import dev.kevin.kevbercail.PEN
import dev.kevin.kevbercail.SMALL
import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.Grid
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.model.Mark
import dev.kevin.kevbercail.domain.model.MoveResult
import dev.kevin.kevbercail.domain.model.Status
import dev.kevin.kevbercail.domain.rules.Loops
import dev.kevin.kevbercail.domain.rules.Rules
import dev.kevin.kevbercail.fence
import dev.kevin.kevbercail.left
import dev.kevin.kevbercail.solutionEdges
import dev.kevin.kevbercail.tap
import dev.kevin.kevbercail.top
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RulesTest {
    /** Les quatre côtés de la case du milieu de [PEN]. */
    private val ring = listOf(PEN.top(1, 1), PEN.left(2, 1), PEN.top(1, 2), PEN.left(1, 1))

    @Test
    fun `la grille numerote cases - cotes et piquets`() {
        val g = Grid(3, 2)
        assertEquals(6, g.cells)
        assertEquals(9 + 8, g.edges)
        assertEquals(12, g.vertices)
        assertContentEquals(intArrayOf(g.hEdge(1, 1), g.vEdge(2, 1), g.hEdge(1, 2), g.vEdge(1, 1)), g.sidesOf(g.cell(1, 1)))
        assertContentEquals(intArrayOf(Grid.OUTSIDE, 0), g.banksOf(g.hEdge(0, 0)))
        assertContentEquals(intArrayOf(2, Grid.OUTSIDE), g.banksOf(g.vEdge(3, 0)))
        assertEquals(2, g.edgesAt(g.vertex(0, 0)).size)
        assertEquals(4, g.edgesAt(g.vertex(1, 1)).size)
        assertEquals(g.hEdge(0, 1), g.edgeBetween(g.vertex(0, 1), g.vertex(1, 1)))
        assertEquals(null, g.edgeBetween(g.vertex(0, 0), g.vertex(1, 1)))
        assertEquals(g.vertex(1, 1), g.across(g.hEdge(0, 1), g.vertex(0, 1)))
        assertTrue(g.onBorder(g.vEdge(0, 1)))
        assertFalse(g.onBorder(g.vEdge(1, 1)))
        assertContentEquals(intArrayOf(1, 5, Grid.OUTSIDE, 3), g.neighboursOf(g.cell(1, 1)))
        assertEquals(Grid(3, 2), g)
        assertFailsWith<IllegalArgumentException> { Grid(0, 3) }
    }

    @Test
    fun `un niveau se lit et s'ecrit ligne a ligne`() {
        val level = Level.parse("M.L", "1.3")
        assertEquals(listOf(0), level.sheep)
        assertEquals(listOf(2), level.wolves)
        assertEquals(listOf(3, 5), level.clueCells)
        assertEquals(listOf("M.L", "1.3"), level.rows())
        assertEquals(Level.parse("M.L", "1.3"), level)
        assertEquals(Animal.NONE, level.animals[1])
        assertFailsWith<IllegalArgumentException> { Level.parse("M", "..") }
        assertFailsWith<IllegalArgumentException> { Level(1, 1, listOf(2), listOf(Animal.SHEEP)) }
    }

    @Test
    fun `toucher un cote fait tourner clotures et croix`() {
        val start = Rules.initial(PEN)
        val e = ring[0]
        val fenced = start.tap(e)
        assertEquals(Mark.FENCE, fenced.marks[e])
        val crossed = fenced.tap(e)
        assertEquals(Mark.CROSS, crossed.marks[e])
        assertEquals(Mark.EMPTY, crossed.tap(e).marks[e])
        assertEquals(MoveResult.Ignored, Rules.tap(start, -1))
    }

    @Test
    fun `un trace cloture tout - puis gomme en repassant`() {
        val start = Rules.initial(PEN)
        val half = start.fence(ring.take(2))
        assertEquals(2, half.fences)
        val erased = (Rules.stroke(half, ring.take(1)) as MoveResult.Moved).state
        assertEquals(1, erased.fences)
        assertEquals(MoveResult.Ignored, Rules.stroke(start, emptyList()))
        assertEquals(MoveResult.Ignored, Rules.stroke(half, listOf(999)))
        assertEquals(3, (Rules.stroke(half, listOf(ring[2], ring[2], 999)) as MoveResult.Moved).state.fences)
    }

    @Test
    fun `fermer la bonne boucle gagne`() {
        val move = Rules.stroke(Rules.initial(PEN), ring)
        val moved = assertIs<MoveResult.Moved>(move)
        assertEquals(Status.WON, moved.state.status)
        assertTrue(moved.closed)
        assertEquals(4, moved.changes.size)
        assertTrue(Rules.faults(moved.state).isEmpty())
        // Plus rien ne bouge une fois gagné.
        assertEquals(MoveResult.Ignored, Rules.tap(moved.state, ring[0]))
    }

    @Test
    fun `un chiffre exact est signale`() {
        val solution = SMALL.solutionEdges()
        val state = Rules.initial(SMALL)
        val moved = assertIs<MoveResult.Moved>(Rules.stroke(state, solution))
        assertEquals(Status.WON, moved.state.status)
        assertEquals(listOf(2, 6, 7), moved.met)
        assertTrue(moved.state.clueMet(2))
    }

    @Test
    fun `les fautes sont lues sur le plateau`() {
        val level = Level.parse("M1", "..")
        val start = Rules.initial(level)
        // Trois bouts à un même piquet.
        val v = level.grid.vertex(1, 1)
        val fork = start.fence(level.grid.edgesAt(v).take(3))
        assertTrue(Rules.faults(fork).any { it is Fault.Fork && it.vertex == v })
        // Trop de clôture autour du 1.
        val crowded = start.fence(listOf(level.top(1, 0), level.left(1, 0)))
        assertTrue(Fault.Crowded(1) in Rules.faults(crowded))
        // Une boucle fermée autour de la case du 1 : le mouton reste dehors, le 1 déborde.
        val wrongLoop = start.fence(level.grid.sidesOf(1).toList())
        val faults = Rules.faults(wrongLoop)
        assertTrue(Fault.SheepOut(0) in faults)
        assertTrue(Fault.Crowded(1) in faults)
        // Une boucle et un bout qui traîne.
        val stray = wrongLoop.tap(level.top(0, 2))
        assertIs<Fault.Stray>(Rules.faults(stray).last())
    }

    @Test
    fun `un loup enferme ou un chiffre trop court sont expliques`() {
        val level = Level.parse("ML", "3.")
        val border = Loops.fencesOf(level.grid, BooleanArray(4) { true })
        val all = Rules.initial(level).fence(border.indices.filter { border[it] })
        val faults = Rules.faults(all)
        assertTrue(Fault.WolfIn(1) in faults)
        assertTrue(Fault.ClueShort(2) in faults)
        assertFalse(Rules.isSolved(all))
    }

    @Test
    fun `le dedans se lit par la parite des clotures`() {
        val state = Rules.initial(PEN).fence(ring)
        val inside = Loops.inside(state)
        assertEquals(listOf(4), inside.indices.filter { inside[it] })
        val pieces = Loops.pieces(state)
        assertEquals(1, pieces.size)
        assertTrue(Loops.isClosed(state, pieces[0]))
        val walk = Loops.walk(PEN.grid, pieces[0])
        assertEquals(5, walk.size)
        assertEquals(walk.first(), walk.last())
        assertEquals(emptyList(), Loops.walk(PEN.grid, emptyList()))
        assertFalse(Loops.isClosed(state, pieces[0].take(2)))
    }
}
