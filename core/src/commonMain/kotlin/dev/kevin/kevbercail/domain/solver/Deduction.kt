package dev.kevin.kevbercail.domain.solver

import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.Grid
import dev.kevin.kevbercail.domain.model.Level

/**
 * La déduction, sans jamais deviner. On raisonne sur les cases (dedans ou dehors) plutôt que sur les
 * côtés : un côté porte la clôture exactement quand ses deux cases sont de part et d'autre.
 *  - Un mouton est dedans, un loup dehors.
 *  - Un chiffre compte ses voisines de l'autre côté de la clôture (le dehors du pré compte comme dehors).
 *  - Autour d'un piquet, les quatre cases ne font jamais damier (la clôture s'y croiserait).
 * Chaque règle est appliquée par cohérence locale : on essaie toutes les façons de répartir ses
 * quelques cases, et ce qui est vrai dans toutes devient une certitude.
 */
class Deduction(
    val level: Level,
) {
    private val grid: Grid = level.grid
    private val outside: Int = grid.cells

    /** Pour chaque chiffre : la case puis ses quatre voisines (le dehors au-delà du bord). */
    private val clueNodes: List<IntArray> =
        level.clueCells.map { c -> intArrayOf(c) + grid.neighboursOf(c).map { if (it == Grid.OUTSIDE) outside else it } }
    private val clueValues: IntArray = level.clueCells.map { level.clue(it) }.toIntArray()

    /** Pour chaque piquet intérieur : les quatre cases autour (haut gauche, haut droite, bas gauche, bas droite). */
    private val blocks: List<IntArray> =
        (1 until grid.height).flatMap { y ->
            (1 until grid.width).map { x ->
                intArrayOf(grid.cell(x - 1, y - 1), grid.cell(x, y - 1), grid.cell(x - 1, y), grid.cell(x, y))
            }
        }

    /** Tours de déduction faits par le dernier [propagate]. */
    var passes: Int = 0
        private set

    /** Relations de départ : les bêtes sont placées. Renvoie `null` si c'est déjà contradictoire. */
    fun start(): Relations? {
        val rel = Relations(grid.cells + 1)
        for (cell in 0 until grid.cells) {
            val relation =
                when (level.animals[cell]) {
                    Animal.SHEEP -> Relations.DIFFERENT
                    Animal.WOLF -> Relations.SAME
                    Animal.NONE -> continue
                }
            if (rel.link(cell, outside, relation) == Relations.Link.CONFLICT) return null
        }
        return rel
    }

    /** Applique toutes les règles jusqu'au point fixe. Renvoie faux si la position est contradictoire. */
    fun propagate(rel: Relations): Boolean {
        passes = 0
        var changed = true
        while (changed) {
            changed = false
            passes++
            for (i in clueNodes.indices) {
                when (enforce(rel, clueNodes[i], clueValues[i])) {
                    Step.CONFLICT -> return false
                    Step.CHANGED -> changed = true
                    Step.SAME -> Unit
                }
            }
            for (block in blocks) {
                when (enforce(rel, block, BLOCK)) {
                    Step.CONFLICT -> return false
                    Step.CHANGED -> changed = true
                    Step.SAME -> Unit
                }
            }
        }
        return true
    }

    /**
     * Vrai si l'enclos peut encore être d'un seul tenant : les cases sûres du dedans se rejoignent
     * par des cases qui ne sont pas sûres du dehors, et chaque case sûre du dehors rejoint le bord
     * sans traverser le dedans.
     */
    fun connectable(rel: Relations): Boolean {
        val state =
            IntArray(grid.cells) { c ->
                rel.inside(c).let {
                    if (it == null) {
                        UNSURE
                    } else if (it) {
                        IN
                    } else {
                        OUT
                    }
                }
            }
        val firstIn = state.indexOfFirst { it == IN }
        if (firstIn >= 0) {
            val reached = flood(listOf(firstIn), state, blocked = OUT)
            if ((0 until grid.cells).any { state[it] == IN && !reached[it] }) return false
        }
        val border = (0 until grid.cells).filter { c -> state[c] != IN && grid.neighboursOf(c).any { it == Grid.OUTSIDE } }
        val reached = flood(border, state, blocked = IN)
        return (0 until grid.cells).none { state[it] == OUT && !reached[it] }
    }

    /** Les cases dans l'enclos, une fois toutes fixées ; `null` s'il en reste d'incertaines. */
    fun inside(rel: Relations): BooleanArray? {
        val inside = BooleanArray(grid.cells)
        for (c in 0 until grid.cells) inside[c] = rel.inside(c) ?: return null
        return inside
    }

    private fun flood(
        starts: List<Int>,
        state: IntArray,
        blocked: Int,
    ): BooleanArray {
        val seen = BooleanArray(grid.cells)
        val stack = ArrayDeque<Int>()
        for (s in starts) {
            if (!seen[s]) {
                seen[s] = true
                stack += s
            }
        }
        while (stack.isNotEmpty()) {
            val c = stack.removeLast()
            for (n in grid.neighboursOf(c)) {
                if (n != Grid.OUTSIDE && !seen[n] && state[n] != blocked) {
                    seen[n] = true
                    stack += n
                }
            }
        }
        return seen
    }

    /**
     * Cohérence locale sur quelques nœuds : [rule] vaut [BLOCK] (pas de damier) ou un chiffre (nombre de
     * voisines de l'autre côté que la première case). Toutes les répartitions permises par ce qu'on sait
     * sont essayées ; une relation commune à toutes est ajoutée.
     */
    private fun enforce(
        rel: Relations,
        nodes: IntArray,
        rule: Int,
    ): Step {
        val count = nodes.size
        val roots = IntArray(count)
        val parities = IntArray(count)
        val index = IntArray(count)
        var distinct = 0
        for (j in 0 until count) {
            val r = rel.root(nodes[j])
            parities[j] = rel.parityToRoot(nodes[j])
            var k = 0
            while (k < distinct && roots[k] != r) k++
            if (k == distinct) roots[distinct++] = r
            index[j] = k
        }
        val common = common(index, parities, distinct, rule) ?: return Step.CONFLICT
        var step = Step.SAME
        for (a in 0 until distinct) {
            for (b in a + 1 until distinct) {
                val p = common[a * distinct + b]
                if (p < 0) continue
                when (rel.link(roots[a], roots[b], p)) {
                    Relations.Link.ADDED -> step = Step.CHANGED
                    Relations.Link.CONFLICT -> return Step.CONFLICT
                    Relations.Link.KNOWN -> Unit
                }
            }
        }
        return step
    }

    /**
     * Pour chaque paire de racines, la parité commune à toutes les répartitions permises, ou -1 si
     * elle varie ; `null` si aucune répartition n'est permise.
     */
    private fun common(
        index: IntArray,
        parities: IntArray,
        distinct: Int,
        rule: Int,
    ): IntArray? {
        val values = IntArray(index.size)
        val common = IntArray(distinct * distinct) { NEVER }
        var valid = 0
        for (mask in 0 until (1 shl (distinct - 1))) {
            for (j in index.indices) values[j] = rootValue(mask, index[j]) xor parities[j]
            if (!allowed(values, rule)) continue
            valid++
            for (a in 0 until distinct) {
                for (b in a + 1 until distinct) {
                    val p = rootValue(mask, a) xor rootValue(mask, b)
                    val slot = a * distinct + b
                    common[slot] = if (common[slot] == NEVER || common[slot] == p) p else VARIES
                }
            }
        }
        return common.takeIf { valid > 0 }
    }

    /** Valeur de la racine [k] dans la répartition [mask] (la première racine vaut toujours 0). */
    private fun rootValue(
        mask: Int,
        k: Int,
    ): Int = if (k == 0) 0 else (mask shr (k - 1)) and 1

    private fun allowed(
        v: IntArray,
        rule: Int,
    ): Boolean =
        if (rule == BLOCK) {
            !(v[0] == v[3] && v[1] == v[2] && v[0] != v[1])
        } else {
            var differ = 0
            for (j in 1 until v.size) if (v[j] != v[0]) differ++
            differ == rule
        }

    private enum class Step { SAME, CHANGED, CONFLICT }

    private companion object {
        const val BLOCK = -1
        const val NEVER = -2
        const val VARIES = -1
        const val UNSURE = 0
        const val IN = 1
        const val OUT = 2
    }
}
