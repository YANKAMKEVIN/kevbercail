package dev.kevin.kevbercail.game

import dev.kevin.kevbercail.domain.campaign.Feature
import dev.kevin.kevbercail.domain.campaign.Lesson
import dev.kevin.kevbercail.domain.model.Fault
import dev.kevin.kevbercail.domain.model.GameState
import dev.kevin.kevbercail.domain.session.Hint

/** Ce qu'on joue : un niveau de la transhumance, ou le pré du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Longueur de la clôture et moutons à l'abri : la phrase de victoire les nomme. */
        val fences: Int,
        val sheep: Int,
        val hints: Int,
        /** Vrai si aucun bout de clôture n'a été retiré ni annulé. */
        val clean: Boolean,
        /** Niveaux restants avant le prochain coffre (transhumance seulement). */
        val toChest: Int,
        /** Pâturage dont le coffre vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce pré du jour, ou 0 sur la transhumance. */
        val streak: Int,
    ) : Overlay
}

/** Le geste que montre la main du tutoriel : suivre ces piquets du doigt (deux piquets : un seul côté à toucher). */
data class Pointer(
    val path: List<Int>,
)

data class GameUiState(
    val mode: GameMode,
    val game: GameState,
    /** Longueur de la clôture à poser : le compteur en haut de l'écran. */
    val total: Int = 0,
    val canUndo: Boolean = false,
    /** Règles enfreintes en ce moment, expliquées sous le bandeau et montrées sur le plateau. */
    val faults: List<Fault> = emptyList(),
    val hint: Hint? = null,
    val lesson: Lesson? = null,
    /** Geste montré par la main du tutoriel. */
    val pointAt: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la transhumance, annoncée sous le plateau. */
    val upcoming: Feature? = null,
) {
    /** Bouts de clôture posés (le compteur ne dépasse pas la longueur à poser). */
    val done: Int get() = game.fences.coerceAtMost(total)
}

sealed interface GameEvent {
    /** Toucher un côté : clôture, croix, vide. */
    data class EdgeTapped(
        val edge: Int,
    ) : GameEvent

    /** Un tracé du doigt le long des piquets, lâché : ses côtés, dans l'ordre. */
    data class Stroke(
        val edges: List<Int>,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    /** Un bout de clôture se plante ; [step] est son rang dans le tracé, pour faire monter la note. */
    fun fence(step: Int)

    fun cross()

    fun remove()

    /** Un chiffre a son compte ; [step] est le nombre de chiffres exacts. */
    fun complete(step: Int)

    /** La boucle vient de se fermer. */
    fun close()

    /** Une règle vient d'être enfreinte. */
    fun fault()

    fun undo()

    fun hint()

    fun win()

    object Silent : BoardFeedback {
        override fun fence(step: Int) = Unit

        override fun cross() = Unit

        override fun remove() = Unit

        override fun complete(step: Int) = Unit

        override fun close() = Unit

        override fun fault() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit
    }
}
