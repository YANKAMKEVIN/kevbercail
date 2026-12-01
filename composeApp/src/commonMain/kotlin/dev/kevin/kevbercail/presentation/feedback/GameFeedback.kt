package dev.kevin.kevbercail.presentation.feedback

import dev.kevin.kevbercail.domain.model.GameSettings
import dev.kevin.kevbercail.game.BoardFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    const val ISLAND_STEPS = 6
    const val MUSIC = "musique"
    const val REMOVE = "retrait"
    const val BLOCKED = "bloque"
    const val UNDO = "annuler"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val CHEST = "coffre"

    /** Premier (1) ou second (2) pont posé. */
    fun bridge(step: Int) = "pont_${step.coerceIn(1, 2)}"

    fun island(step: Int) = "ile_$step"

    fun star(i: Int) = "etoile_$i"

    val ALL: List<String> =
        listOf(bridge(1), bridge(2)) +
            (0 until ISLAND_STEPS).map(::island) +
            listOf(MUSIC, REMOVE, BLOCKED, UNDO, HINT, UI, VICTORY, CHEST) +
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

    override fun build(step: Int) {
        sounds.play(Sounds.bridge(step), sfx)
        if (hapticsOn) haptics.click()
    }

    override fun remove() {
        sounds.play(Sounds.REMOVE, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Chaque île servie joue une note plus haute que la précédente. */
    override fun complete(step: Int) {
        sounds.play(Sounds.island((step - 1).coerceIn(0, Sounds.ISLAND_STEPS - 1)), sfx)
        if (hapticsOn) haptics.thud(COMPLETE_THUD)
    }

    override fun blocked() {
        sounds.play(Sounds.BLOCKED, sfx)
        if (hapticsOn) haptics.thud(BLOCKED_THUD)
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
        const val BLOCKED_THUD = 0.8f
    }
}
