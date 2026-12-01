package dev.kevin.kevbercail.domain.campaign

import dev.kevin.kevbercail.domain.generator.GenParams
import dev.kevin.kevbercail.domain.generator.LevelGenerator
import dev.kevin.kevbercail.domain.model.Level

/** Le pré du jour : un niveau par jour, le même pour tout le monde (la graine est le jour). */
object Daily {
    private val PARAMS = GenParams(6, 7, fill = 0.5, wiggle = 0.6, sheep = 2, wolves = 2, target = 66)

    fun level(day: Long): Level = LevelGenerator.generate(PARAMS, DAY_SEED + day)

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
}
