package dev.kevin.kevbercail.ui.text

import dev.kevin.kevbercail.domain.campaign.Feature
import dev.kevin.kevbercail.domain.campaign.Lesson
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.feature_big_field
import dev.kevin.kevbercail.resources.feature_lone_sheep
import dev.kevin.kevbercail.resources.feature_long_chain
import dev.kevin.kevbercail.resources.lesson_count
import dev.kevin.kevbercail.resources.lesson_cross
import dev.kevin.kevbercail.resources.lesson_drag
import dev.kevin.kevbercail.resources.lesson_wolf
import dev.kevin.kevbercail.resources.stage_0
import dev.kevin.kevbercail.resources.stage_1
import dev.kevin.kevbercail.resources.stage_2
import dev.kevin.kevbercail.resources.stage_3
import dev.kevin.kevbercail.resources.stage_4
import dev.kevin.kevbercail.resources.stage_5
import dev.kevin.kevbercail.resources.win_title_0
import dev.kevin.kevbercail.resources.win_title_1
import dev.kevin.kevbercail.resources.win_title_2
import dev.kevin.kevbercail.resources.win_title_3
import dev.kevin.kevbercail.resources.win_title_4
import dev.kevin.kevbercail.resources.win_title_5
import dev.kevin.kevbercail.resources.win_title_6
import dev.kevin.kevbercail.resources.win_title_7
import org.jetbrains.compose.resources.StringResource

/** Nom d'un pâturage de la transhumance. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la transhumance. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.BIG_FIELD -> Res.string.feature_big_field
            Feature.LONE_SHEEP -> Res.string.feature_lone_sheep
            Feature.LONG_CHAIN -> Res.string.feature_long_chain
        }

/** La règle qu'apprend un niveau du tutoriel, une à la fois. */
val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.DRAG -> Res.string.lesson_drag
            Lesson.WOLF -> Res.string.lesson_wolf
            Lesson.COUNT -> Res.string.lesson_count
            Lesson.CROSS -> Res.string.lesson_cross
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
