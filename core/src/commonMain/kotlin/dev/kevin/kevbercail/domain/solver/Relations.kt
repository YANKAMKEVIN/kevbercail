package dev.kevin.kevbercail.domain.solver

/**
 * Ce qu'on sait des cases deux à deux : « du même côté de la clôture » ou « de part et d'autre ».
 * Union-find avec parité : chaque nœud connaît sa parité vis-à-vis de la racine de son groupe.
 * Le nœud [outside] représente le dehors du pré ; une case reliée à lui est fixée (dedans ou dehors).
 */
class Relations private constructor(
    private val parent: IntArray,
    private val parity: IntArray,
    private val size: IntArray,
) {
    constructor(nodes: Int) : this(IntArray(nodes) { it }, IntArray(nodes), IntArray(nodes) { 1 })

    val nodes: Int get() = parent.size

    /** Le dernier nœud : le dehors. */
    val outside: Int get() = parent.size - 1

    fun copy(): Relations = Relations(parent.copyOf(), parity.copyOf(), size.copyOf())

    fun root(node: Int): Int {
        var r = node
        while (parent[r] != r) r = parent[r]
        compress(node, r)
        return r
    }

    /** Parité du nœud vis-à-vis de sa racine (0 : même côté). */
    fun parityToRoot(node: Int): Int {
        root(node)
        return if (parent[node] == node) 0 else parity[node]
    }

    /** [SAME], [DIFFERENT] ou [UNKNOWN]. */
    fun relation(
        a: Int,
        b: Int,
    ): Int = if (root(a) != root(b)) UNKNOWN else parityToRoot(a) xor parityToRoot(b)

    /** Vrai si la case est dans l'enclos, faux si dehors, `null` si on ne sait pas encore. */
    fun inside(cell: Int): Boolean? =
        when (relation(cell, outside)) {
            DIFFERENT -> true
            SAME -> false
            else -> null
        }

    /**
     * Lie [a] et [b] par la parité [relation]. Renvoie [Link.CONFLICT] si c'est contraire à ce qu'on
     * sait, [Link.KNOWN] si on le savait déjà, [Link.ADDED] sinon.
     */
    fun link(
        a: Int,
        b: Int,
        relation: Int,
    ): Link {
        val ra = root(a)
        val rb = root(b)
        val pa = parityToRoot(a)
        val pb = parityToRoot(b)
        if (ra == rb) return if ((pa xor pb) == relation) Link.KNOWN else Link.CONFLICT
        val (big, small) = if (size[ra] >= size[rb]) ra to rb else rb to ra
        parent[small] = big
        parity[small] = pa xor pb xor relation
        size[big] += size[small]
        return Link.ADDED
    }

    private fun compress(
        node: Int,
        root: Int,
    ) {
        // Parité cumulée du chemin, puis raccourci : chaque nœud du chemin pointe vers la racine.
        var total = 0
        var n = node
        while (parent[n] != n) {
            total = total xor parity[n]
            n = parent[n]
        }
        n = node
        while (parent[n] != n) {
            val next = parent[n]
            val own = parity[n]
            parent[n] = root
            parity[n] = total
            total = total xor own
            n = next
        }
    }

    enum class Link { ADDED, KNOWN, CONFLICT }

    companion object {
        const val SAME = 0
        const val DIFFERENT = 1
        const val UNKNOWN = -1
    }
}
