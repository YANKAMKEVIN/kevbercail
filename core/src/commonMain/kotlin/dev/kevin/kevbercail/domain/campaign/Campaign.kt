package dev.kevin.kevbercail.domain.campaign

import dev.kevin.kevbercail.domain.generator.GenParams
import dev.kevin.kevbercail.domain.generator.LevelGenerator
import dev.kevin.kevbercail.domain.model.Level

/** Une nouveauté de la transhumance, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    /** Des prés plus grands. */
    BIG_FIELD(11),

    /** Un seul mouton par pré : les chiffres disent presque tout. */
    LONE_SHEEP(21),

    /** Des prés où il faut enchaîner de longues déductions. */
    LONG_CHAIN(41),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson {
    /** Glisser le long des piquets trace la clôture ; elle doit faire le tour des moutons. */
    DRAG,

    /** Les loups restent dehors. */
    WOLF,

    /** Un chiffre dit combien de ses côtés portent la clôture. */
    COUNT,

    /** Toucher deux fois un côté y pose une croix : la clôture ne passe pas là. */
    CROSS,
}

/**
 * La transhumance : 60 niveaux en 6 pâturages de 10. Les quatre premiers sont faits main (ils
 * apprennent les règles), les autres sortent du générateur avec une graine fixe par niveau. Tous ont
 * une solution et une seule. Après le niveau 60, le chemin continue sans fin : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        HANDMADE.getOrNull(number - 1)?.let { return it }
        return LevelGenerator.generate(params(number), seed(number))
    }

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Pâturage (0..5) du niveau ; au-delà de la campagne, le dernier. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque pâturage. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long = SEED_BASE + number * SEED_STEP

    /** Paramètres du générateur : le pré grandit de pâturage en pâturage, et d'une rangée sur les niveaux corsés. */
    fun params(number: Int): GenParams {
        val stage = stage(number)
        val base = STAGE_PARAMS[stage]
        val lone = number >= Feature.LONE_SHEEP.level && number % 2 == 1
        val hard = (isHard(number) || number > LEVELS) && stage > 0
        return base.copy(
            height = base.height + if (hard) 1 else 0,
            sheep = if (lone) 1 else base.sheep,
            target = target(number),
        )
    }

    /**
     * Difficulté visée : elle monte d'un cran par niveau, bondit sur les niveaux corsés et redescend
     * juste après (le répit), pour une courbe en dents de scie qui grimpe.
     */
    fun target(number: Int): Int {
        val stage = stage(number)
        val step = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE
        val bonus =
            when {
                isHard(number) || number > LEVELS -> HARD_BONUS
                isHard(number - 1) -> -BREATHER
                else -> 0
            }
        return STAGE_TARGET[stage] + step * STEP_TARGET[stage] + bonus
    }

    private const val HARD_BONUS = 8
    private const val BREATHER = 4
    private const val SEED_BASE = 31_000L
    private const val SEED_STEP = 97L

    private val STAGE_PARAMS =
        listOf(
            GenParams(4, 5, fill = 0.5, wiggle = 0.4, sheep = 2, wolves = 2),
            GenParams(5, 5, fill = 0.5, wiggle = 0.5, sheep = 2, wolves = 2),
            GenParams(5, 6, fill = 0.5, wiggle = 0.55, sheep = 2, wolves = 2),
            GenParams(6, 6, fill = 0.5, wiggle = 0.6, sheep = 2, wolves = 2),
            GenParams(6, 7, fill = 0.5, wiggle = 0.6, sheep = 2, wolves = 2),
            GenParams(7, 8, fill = 0.5, wiggle = 0.65, sheep = 2, wolves = 2),
        )

    private val STAGE_TARGET = listOf(22, 34, 44, 52, 62, 84)
    private val STEP_TARGET = listOf(1, 1, 2, 2, 2, 2)

    /** Niveaux faits main : tracer autour des moutons, laisser les loups dehors, compter, poser des croix. */
    private val HANDMADE: List<Level> =
        listOf(
            Level.parse("MMM", "MMM"),
            Level.parse("MML", "M.M", "LMM"),
            Level.parse("M.1", "...", "110"),
            Level.parse("0..0", ".M2.", ".22.", "0..0"),
        )
}
