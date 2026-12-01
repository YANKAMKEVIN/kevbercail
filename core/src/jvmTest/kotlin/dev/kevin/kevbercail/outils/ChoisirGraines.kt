package dev.kevin.kevbercail.outils

import dev.kevin.kevbercail.domain.campaign.Campaign
import dev.kevin.kevbercail.domain.campaign.Daily
import dev.kevin.kevbercail.domain.generator.Difficulty
import dev.kevin.kevbercail.domain.model.Level
import dev.kevin.kevbercail.domain.solver.Solver
import kotlin.test.Test

/**
 * Outil de réglage, pas un test : avec `KEV_GRAINES=1`, il génère la transhumance et quelques prés du
 * jour, et imprime pour chacun taille, chiffres, bêtes, paris, difficulté, durée et le pré lui-même.
 * Sert à régler `Campaign.params` et `Campaign.target`.
 *
 * KEV_GRAINES=1 CI=1 ./gradlew --no-daemon :core:jvmTest --tests '*ChoisirGraines*'
 * puis lire core/build/test-results/jvmTest/TEST-dev.kevin.kevbercail.outils.ChoisirGraines.xml
 */
class ChoisirGraines {
    @Test
    fun explorer() {
        if (System.getenv("KEV_GRAINES") == null) return
        for (number in 1..Campaign.LEVELS + 2) describe("niveau $number cible ${Campaign.target(number)}") { Campaign.level(number) }
        for (day in 20_000L..20_013L) describe("jour $day") { Daily.level(day) }
    }

    private fun describe(
        name: String,
        make: () -> Level,
    ) {
        val start = System.nanoTime()
        val level = make()
        val ms = (System.nanoTime() - start) / NANOS
        val solution = Solver.solve(level)
        println(
            "$name ${level.width}x${level.height} chiffres ${level.clueCells.size} moutons ${level.sheep.size} " +
                "loups ${level.wolves.size} paris ${solution.guesses} tours ${solution.passes} unique ${solution.isUnique} " +
                "difficulté ${Difficulty.score(level)} ${ms}ms ${level.rows().joinToString("/")}",
        )
    }

    private companion object {
        const val NANOS = 1_000_000
    }
}
