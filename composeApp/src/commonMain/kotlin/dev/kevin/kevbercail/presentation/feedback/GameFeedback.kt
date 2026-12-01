package dev.kevin.kevbercail.presentation.feedback

import dev.kevin.kevbercail.domain.model.GameSettings
import dev.kevin.kevbercail.game.BoardFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    /** Notes de la gamme jouées par les piquets d'un tracé, puis par les chiffres complétés. */
    const val STEPS = 6
    const val MUSIC = "musique"
    const val CROSS = "croix"
    const val REMOVE = "retrait"
    const val CLOSE = "ferme"
    const val FAULT = "faute"
    const val UNDO = "annuler"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val CHEST = "coffre"

    /** Un piquet planté : la note monte le long du tracé. */
    fun fence(step: Int) = "piquet_${step % STEPS}"

    fun clue(step: Int) = "chiffre_$step"

    fun star(i: Int) = "etoile_$i"

    val ALL: List<String> =
        (0 until STEPS).map(::fence) +
            (0 until STEPS).map(::clue) +
            listOf(MUSIC, CROSS, REMOVE, CLOSE, FAULT, UNDO, HINT, UI, VICTORY, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : BoardFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    override fun fence(step: Int) {
        sounds.play(Sounds.fence(step), sfx)
        if (hapticsOn) haptics.click()
    }

    override fun cross() {
        sounds.play(Sounds.CROSS, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun remove() {
        sounds.play(Sounds.REMOVE, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Chaque chiffre complété joue une note plus haute que le précédent. */
    override fun complete(step: Int) {
        sounds.play(Sounds.clue((step - 1).coerceIn(0, Sounds.STEPS - 1)), sfx)
        if (hapticsOn) haptics.thud(COMPLETE_THUD)
    }

    /** La boucle se ferme : le loquet de la barrière claque. */
    override fun close() {
        sounds.play(Sounds.CLOSE, sfx)
        if (hapticsOn) haptics.thud(CLOSE_THUD)
    }

    override fun fault() {
        sounds.play(Sounds.FAULT, sfx)
        if (hapticsOn) haptics.thud(FAULT_THUD)
    }

    override fun undo() {
        sounds.play(Sounds.UNDO, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val COMPLETE_THUD = 0.4f
        const val CLOSE_THUD = 0.6f
        const val FAULT_THUD = 0.8f
    }
}
