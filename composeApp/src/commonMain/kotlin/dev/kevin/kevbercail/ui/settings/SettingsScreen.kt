package dev.kevin.kevbercail.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevbercail.presentation.settings.SettingsEvent
import dev.kevin.kevbercail.presentation.settings.SettingsUiState
import dev.kevin.kevbercail.presentation.settings.SettingsViewModel
import dev.kevin.kevbercail.resources.Res
import dev.kevin.kevbercail.resources.back
import dev.kevin.kevbercail.resources.how_1
import dev.kevin.kevbercail.resources.how_2
import dev.kevin.kevbercail.resources.how_3
import dev.kevin.kevbercail.resources.how_4
import dev.kevin.kevbercail.resources.how_title
import dev.kevin.kevbercail.resources.language_device
import dev.kevin.kevbercail.resources.settings_fair
import dev.kevin.kevbercail.resources.settings_haptics
import dev.kevin.kevbercail.resources.settings_language
import dev.kevin.kevbercail.resources.settings_music
import dev.kevin.kevbercail.resources.settings_reset
import dev.kevin.kevbercail.resources.settings_reset_confirm
import dev.kevin.kevbercail.resources.settings_sfx
import dev.kevin.kevbercail.resources.settings_title
import dev.kevin.kevbercail.resources.settings_version
import dev.kevin.kevbercail.ui.components.AppButton
import dev.kevin.kevbercail.ui.components.MenuScaffold
import dev.kevin.kevbercail.ui.components.Panel
import dev.kevin.kevbercail.ui.theme.BercailColors
import dev.kevin.kevbercail.ui.theme.BercailTheme
import dev.kevin.kevbercail.ui.theme.Spacing
import dev.kevin.kit.ui.i18n.LanguageChoices
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreenContent(state, viewModel::onEvent)
}

@Composable
fun SettingsScreenContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    MenuScaffold(stringResource(Res.string.settings_title), stringResource(Res.string.back), {
        onEvent(SettingsEvent.BackClicked)
    }, "ecran-reglages") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Panel(Modifier.fillMaxWidth()) {
                Volume(stringResource(Res.string.settings_music), state.music, "musique") { onEvent(SettingsEvent.MusicChanged(it)) }
                Volume(stringResource(Res.string.settings_sfx), state.sfx, "bruitages") { onEvent(SettingsEvent.SfxChanged(it)) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(state.haptics, role = Role.Switch) { onEvent(SettingsEvent.HapticsToggled) }
                        .testTag("vibrations"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.settings_haptics), style = BercailTheme.type.bodyStrong, modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.haptics,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(checkedTrackColor = BercailColors.Action, checkedThumbColor = BercailColors.White),
                    )
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(Res.string.settings_language),
                    style = BercailTheme.type.heading,
                    modifier = Modifier.semantics { heading() },
                )
                LanguageChoices(stringResource(Res.string.language_device), BercailTheme.type.bodyStrong, BercailColors.Action)
            }
            Panel(Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.how_title), style = BercailTheme.type.heading, modifier = Modifier.semantics { heading() })
                listOf(Res.string.how_1, Res.string.how_2, Res.string.how_3, Res.string.how_4).forEach {
                    Text(stringResource(it), style = BercailTheme.type.body)
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.settings_fair), style = BercailTheme.type.body)
            }
            AppButton(
                stringResource(if (state.isResetArmed) Res.string.settings_reset_confirm else Res.string.settings_reset),
                { onEvent(SettingsEvent.ResetClicked) },
                Modifier.fillMaxWidth().testTag("effacer"),
                small = true,
            )
            Text(
                stringResource(Res.string.settings_version, state.version),
                style = BercailTheme.type.caption,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Volume(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit,
) {
    Text(label, style = BercailTheme.type.bodyStrong)
    Slider(
        value = value,
        onValueChange = onChange,
        colors =
            SliderDefaults.colors(
                thumbColor = BercailColors.Action,
                activeTrackColor = BercailColors.Action,
                inactiveTrackColor = BercailColors.CreamLine,
            ),
        modifier = Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
    )
}
