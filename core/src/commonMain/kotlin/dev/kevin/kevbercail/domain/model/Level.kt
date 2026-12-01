package dev.kevin.kevbercail.domain.model

/** Ce qui broute sur une case : rien, un mouton (toujours dans l'enclos) ou un loup (toujours dehors). */
enum class Animal { NONE, SHEEP, WOLF }

/**
 * Un niveau : le pré ([width] x [height]), un chiffre éventuel par case ([clues], [NO_CLUE] sinon :
 * combien de ses quatre côtés portent la clôture) et les bêtes ([animals]). Une case porte un
 * chiffre ou une bête, jamais les deux.
 */
class Level(
    val width: Int,
    val height: Int,
    val clues: List<Int>,
    val animals: List<Animal>,
) {
    val grid: Grid = Grid(width, height)

    init {
        require(clues.size == grid.cells && animals.size == grid.cells) { "Une valeur par case" }
        require(clues.all { it == NO_CLUE || it in 0..MAX_CLUE }) { "Chiffre impossible" }
        require(clues.indices.none { clues[it] != NO_CLUE && animals[it] != Animal.NONE }) { "Chiffre et bête sur la même case" }
    }

    val sheep: List<Int> = animals.indices.filter { animals[it] == Animal.SHEEP }

    val wolves: List<Int> = animals.indices.filter { animals[it] == Animal.WOLF }

    /** Cases qui portent un chiffre. */
    val clueCells: List<Int> = clues.indices.filter { clues[it] != NO_CLUE }

    fun clue(cell: Int): Int = clues[cell]

    fun hasClue(cell: Int): Boolean = clues[cell] != NO_CLUE

    /** Le niveau écrit ligne à ligne (voir [parse]). */
    fun rows(): List<String> =
        (0 until height).map { y ->
            (0 until width)
                .map { x ->
                    val c = grid.cell(x, y)
                    when {
                        animals[c] == Animal.SHEEP -> SHEEP_CHAR
                        animals[c] == Animal.WOLF -> WOLF_CHAR
                        clues[c] != NO_CLUE -> '0' + clues[c]
                        else -> EMPTY_CHAR
                    }
                }.joinToString("")
        }

    override fun equals(other: Any?): Boolean =
        other is Level && width == other.width && height == other.height && clues == other.clues && animals == other.animals

    override fun hashCode(): Int = (grid.hashCode() * PRIME + clues.hashCode()) * PRIME + animals.hashCode()

    override fun toString(): String = "Level(${rows().joinToString("/")})"

    companion object {
        const val NO_CLUE = -1
        const val MAX_CLUE = 3
        private const val PRIME = 31
        const val SHEEP_CHAR = 'M'
        const val WOLF_CHAR = 'L'
        const val EMPTY_CHAR = '.'

        /**
         * Lit un pré écrit ligne à ligne : `M` mouton, `L` loup, `0` à `3` chiffre, `.` herbe.
         * Exemple : `parse("M.L", "1..")`.
         */
        fun parse(vararg rows: String): Level {
            require(rows.isNotEmpty() && rows.all { it.length == rows[0].length }) { "Lignes de même longueur" }
            val chars = rows.joinToString("")
            return Level(
                rows[0].length,
                rows.size,
                chars.map { if (it.isDigit()) it - '0' else NO_CLUE },
                chars.map {
                    when (it) {
                        SHEEP_CHAR -> Animal.SHEEP
                        WOLF_CHAR -> Animal.WOLF
                        else -> Animal.NONE
                    }
                },
            )
        }
    }
}
