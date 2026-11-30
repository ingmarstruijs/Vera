package net.moonbaseone.vera.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import net.moonbaseone.vera.shared.i18n.AppLocale
import net.moonbaseone.vera.shared.i18n.LocaleController
import net.moonbaseone.vera.shared.i18n.StringCatalog
import net.moonbaseone.vera.shared.theme.ThemeChoice
import net.moonbaseone.vera.shared.theme.ThemeController
import net.moonbaseone.vera.shared.ui.UiCopy
import net.moonbaseone.vera.ui.common.VeraCard
import org.koin.compose.koinInject

@Composable
fun SettingsScreen(
    localeController: LocaleController = koinInject(),
    themeController: ThemeController = koinInject(),
) {
    val activeLocale by StringCatalog.activeLocaleFlow.collectAsState()
    val themeChoice by themeController.choice.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            UiCopy.SETTINGS_LANGUAGE_LABEL,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        VeraCard {
            AppLocale.entries.forEachIndexed { index, locale ->
                if (index > 0) {
                    HorizontalDivider()
                }
                SettingsChoice(
                    label = locale.displayName,
                    selected = locale == activeLocale,
                    onSelect = { localeController.select(locale) },
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            UiCopy.SETTINGS_THEME_LABEL,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        VeraCard {
            themeOptions.forEachIndexed { index, option ->
                if (index > 0) {
                    HorizontalDivider()
                }
                SettingsChoice(
                    label = option.label(),
                    selected = themeChoice == option.choice,
                    onSelect = { themeController.select(option.choice) },
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

private data class ThemeOption(
    val choice: ThemeChoice,
    val label: @Composable () -> String,
)

private val themeOptions = listOf(
    ThemeOption(ThemeChoice.System) { UiCopy.SETTINGS_THEME_SYSTEM },
    ThemeOption(ThemeChoice.Light) { UiCopy.SETTINGS_THEME_LIGHT },
    ThemeOption(ThemeChoice.Dark) { UiCopy.SETTINGS_THEME_DARK },
)

@Composable
private fun SettingsChoice(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
