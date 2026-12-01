package dev.kevin.kevbercail.domain.model

/**
 * La géométrie d'un pré de [width] x [height] cases : ses cases, ses côtés (les arêtes où l'on plante
 * la clôture) et ses piquets (les sommets). Tout est numéroté une fois pour toutes :
 *  - case (x, y) : `y * width + x` ;
 *  - côtés horizontaux d'abord (`y * width + x`, y de 0 à height), puis verticaux
 *    (`horizontal + y * (width + 1) + x`, x de 0 à width) ;
 *  - piquet (x, y) : `y * (width + 1) + x`.
 */
class Grid(
    val width: Int,
    val height: Int,
) {
    init {
        require(width in 1..MAX_SIDE && height in 1..MAX_SIDE) { "Pré de taille impossible : $width x $height" }
    }

    val cells: Int = width * height

    /** Nombre de côtés horizontaux ; les verticaux suivent. */
    val horizontal: Int = width * (height + 1)

    val edges: Int = horizontal + (width + 1) * height

    val vertices: Int = (width + 1) * (height + 1)

    /** Les quatre côtés de chaque case : haut, droite, bas, gauche. */
    private val sides: Array<IntArray> =
        Array(cells) { c ->
            val x = c % width
            val y = c / width
            intArrayOf(hEdge(x, y), vEdge(x + 1, y), hEdge(x, y + 1), vEdge(x, y))
        }

    /** Les cases de part et d'autre de chaque côté ([OUTSIDE] au bord du pré). */
    private val banks: Array<IntArray> = Array(edges) { e -> computeBanks(e) }

    /** Les deux piquets de chaque côté. */
    private val ends: Array<IntArray> = Array(edges) { e -> computeEnds(e) }

    /** Les côtés qui partent de chaque piquet (2 à 4). */
    private val star: Array<IntArray> = Array(vertices) { v -> computeStar(v) }

    /** Les voisines de chaque case (haut, droite, bas, gauche), [OUTSIDE] au-delà du bord. */
    private val around: Array<IntArray> = Array(cells) { c -> IntArray(SIDES) { i -> other(sides[c][i], c) } }

    fun cell(
        x: Int,
        y: Int,
    ): Int = y * width + x

    fun cellX(cell: Int): Int = cell % width

    fun cellY(cell: Int): Int = cell / width

    fun hEdge(
        x: Int,
        y: Int,
    ): Int = y * width + x

    fun vEdge(
        x: Int,
        y: Int,
    ): Int = horizontal + y * (width + 1) + x

    fun isHorizontal(edge: Int): Boolean = edge < horizontal

    fun vertex(
        x: Int,
        y: Int,
    ): Int = y * (width + 1) + x

    fun vertexX(vertex: Int): Int = vertex % (width + 1)

    fun vertexY(vertex: Int): Int = vertex / (width + 1)

    fun sidesOf(cell: Int): IntArray = sides[cell]

    fun neighboursOf(cell: Int): IntArray = around[cell]

    /** Les deux cases que sépare le côté : en haut (ou à gauche) puis en bas (ou à droite). */
    fun banksOf(edge: Int): IntArray = banks[edge]

    fun endsOf(edge: Int): IntArray = ends[edge]

    fun edgesAt(vertex: Int): IntArray = star[vertex]

    /** La case de l'autre côté de [edge] vue depuis [cell]. */
    fun other(
        edge: Int,
        cell: Int,
    ): Int = banks[edge].let { if (it[0] == cell) it[1] else it[0] }

    /** Le côté entre deux piquets voisins, s'il existe. */
    fun edgeBetween(
        first: Int,
        second: Int,
    ): Int? = star[first].firstOrNull { e -> ends[e].let { (it[0] == first && it[1] == second) || (it[1] == first && it[0] == second) } }

    /** Le piquet à l'autre bout du côté [edge]. */
    fun across(
        edge: Int,
        vertex: Int,
    ): Int = ends[edge].let { if (it[0] == vertex) it[1] else it[0] }

    /** Vrai si le côté longe le bord du pré. */
    fun onBorder(edge: Int): Boolean = OUTSIDE in banks[edge]

    private fun computeBanks(e: Int): IntArray =
        if (isHorizontal(e)) {
            val x = e % width
            val y = e / width
            intArrayOf(if (y > 0) cell(x, y - 1) else OUTSIDE, if (y < height) cell(x, y) else OUTSIDE)
        } else {
            val r = e - horizontal
            val x = r % (width + 1)
            val y = r / (width + 1)
            intArrayOf(if (x > 0) cell(x - 1, y) else OUTSIDE, if (x < width) cell(x, y) else OUTSIDE)
        }

    private fun computeEnds(e: Int): IntArray =
        if (isHorizontal(e)) {
            val x = e % width
            val y = e / width
            intArrayOf(vertex(x, y), vertex(x + 1, y))
        } else {
            val r = e - horizontal
            val x = r % (width + 1)
            val y = r / (width + 1)
            intArrayOf(vertex(x, y), vertex(x, y + 1))
        }

    private fun computeStar(v: Int): IntArray {
        val x = vertexX(v)
        val y = vertexY(v)
        val found = ArrayList<Int>(SIDES)
        if (y > 0) found += vEdge(x, y - 1)
        if (x < width) found += hEdge(x, y)
        if (y < height) found += vEdge(x, y)
        if (x > 0) found += hEdge(x - 1, y)
        return found.toIntArray()
    }

    override fun equals(other: Any?): Boolean = other is Grid && width == other.width && height == other.height

    override fun hashCode(): Int = width * MAX_SIDE + height

    override fun toString(): String = "Grid($width x $height)"

    companion object {
        /** Au-delà du bord du pré. */
        const val OUTSIDE = -1
        const val SIDES = 4
        const val MAX_SIDE = 16
    }
}
