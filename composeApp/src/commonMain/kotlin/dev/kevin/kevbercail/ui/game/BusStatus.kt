package dev.kevin.kevbercail.ui.game

import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.bus_advised
import dev.kevin.kevbercail.resources.bus_blocked
import dev.kevin.kevbercail.resources.bus_free
import org.jetbrains.compose.resources.StringResource

/** État d'un minibus garé, annoncé par les lecteurs d'écran. */
enum class BusStatus(
    val label: StringResource,
) {
    FREE(Res.string.bus_free),
    BLOCKED(Res.string.bus_blocked),
    ADVISED(Res.string.bus_advised),
}
