package dev.kevin.kevbercail.ui.text

import dev.kevin.kevbercail.domain.campaign.Feature
import dev.kevin.kevbercail.domain.campaign.Lesson
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.feature_big_pond
import dev.kevin.kevbercail.resources.feature_deep_water
import dev.kevin.kevbercail.resources.feature_hungry
import dev.kevin.kevbercail.resources.lesson_count
import dev.kevin.kevbercail.resources.lesson_crossing
import dev.kevin.kevbercail.resources.lesson_double
import dev.kevin.kevbercail.resources.lesson_drag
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

/** Nom d'un étang de la rivière. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la rivière. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.BIG_POND -> Res.string.feature_big_pond
            Feature.HUNGRY_ISLANDS -> Res.string.feature_hungry
            Feature.DEEP_WATER -> Res.string.feature_deep_water
        }

/** La règle qu'apprend un niveau du tutoriel, une à la fois. */
val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.DRAG -> Res.string.lesson_drag
            Lesson.DOUBLE -> Res.string.lesson_double
            Lesson.COUNT -> Res.string.lesson_count
            Lesson.CROSSING -> Res.string.lesson_crossing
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
