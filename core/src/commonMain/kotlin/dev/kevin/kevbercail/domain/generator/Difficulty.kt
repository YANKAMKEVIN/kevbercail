package dev.kevin.kevbercail.domain.generator

import dev.kevin.kevbercail.domain.model.Animal
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.solver.Solution
import dev.kevin.kevbercail.domain.solver.Solver

/**
 * Mesure de difficulté d'un pré, pour régler la courbe de la campagne : sa taille, les cases muettes
 * (ni chiffre ni bête), la longueur de la chaîne de déductions et les paris nécessaires au solveur.
 */
object Difficulty {
    private const val SILENT = 2
    private const val PASS = 3
    private const val GUESS = 15
    private const val SIZE_DIV = 2

    fun score(level: Level): Int = score(level, Solver.solve(level))

    fun score(
        level: Level,
        solution: Solution,
    ): Int {
        val silent = level.clues.indices.count { !level.hasClue(it) && level.animals[it] == Animal.NONE }
        return level.grid.cells / SIZE_DIV + SILENT * silent + PASS * solution.passes + GUESS * solution.guesses
    }
}
