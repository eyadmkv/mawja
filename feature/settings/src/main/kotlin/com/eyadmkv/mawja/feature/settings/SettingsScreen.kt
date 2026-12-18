package com.eyadmkv.mawja.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eyadmkv.mawja.core.model.Countries
import com.eyadmkv.mawja.core.ui.component.CountryFlag
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.Containers
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

/**
 * Settings, in the order the mockup was approved: what plays, what it plays, how it looks, and
 * what this is. Every row that leads somewhere says where it leads with a chevron; the theme row
 * is deliberately inert because the dark scheme is still being designed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    countryCode: String,
    countryLabel: String,
    favoritesCount: Int,
    versionName: String,
    sleepTimerValue: String,
    themeMode: com.eyadmkv.mawja.core.model.ThemeMode,
    onCountrySelected: (String) -> Unit,
    onFavorites: () -> Unit,
    onSleepTimer: () -> Unit,
    onThemeSelected: (com.eyadmkv.mawja.core.model.ThemeMode) -> Unit,
    downloadsOverMobileData: Boolean,
    onDownloadsOverMobileData: (Boolean) -> Unit,
    customStationsCount: Int,
    onCustomStations: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    backupMessage: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var countrySheet by remember { mutableStateOf(false) }
    var themeSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MawjaSpacing.xSmall, end = MawjaSpacing.large, top = MawjaSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.settings_back),
                    // the glyph points left; RTL needs it pointing right
                    modifier = Modifier.graphicsLayer { scaleX = -1f },
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = MawjaSpacing.xSmall),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = MawjaSpacing.xxLarge * 3),
        ) {
            Section(stringResource(R.string.settings_section_playback)) {
                SettingRow(
                    title = stringResource(R.string.settings_sleep_timer),
                    subtitle = stringResource(R.string.settings_sleep_timer_hint),
                    value = sleepTimerValue,
                    onClick = onSleepTimer,
                )
            }

            Section(stringResource(R.string.settings_section_content)) {
                SettingRow(
                    title = stringResource(R.string.settings_country),
                    subtitle = stringResource(R.string.settings_country_hint),
                    value = countryLabel,
                    leading = { CountryFlag(countryCode = countryCode) },
                    onClick = { countrySheet = true },
                )
                SettingRow(
                    title = stringResource(R.string.settings_favorites),
                    value = stringResource(R.string.settings_favorites_count, favoritesCount),
                    onClick = onFavorites,
                )
                SettingRow(
                    title = stringResource(R.string.settings_custom_stations),
                    subtitle = stringResource(R.string.settings_custom_stations_hint),
                    value = stringResource(R.string.settings_favorites_count, customStationsCount),
                    onClick = onCustomStations,
                )
            }

            Section(stringResource(R.string.settings_section_downloads)) {
                SettingSwitchRow(
                    title = stringResource(R.string.settings_downloads_mobile_data),
                    subtitle = stringResource(R.string.settings_downloads_mobile_data_hint),
                    checked = downloadsOverMobileData,
                    onCheckedChange = onDownloadsOverMobileData,
                )
            }

            Section(stringResource(R.string.settings_section_look)) {
                SettingRow(
                    title = stringResource(R.string.settings_theme),
                    value = stringResource(themeMode.label()),
                    onClick = { themeSheet = true },
                )
            }

            Section(stringResource(R.string.settings_section_backup)) {
                SettingRow(
                    title = stringResource(R.string.settings_backup_export),
                    subtitle = stringResource(R.string.settings_backup_export_hint),
                    value = "",
                    onClick = onExportBackup,
                )
                SettingRow(
                    title = stringResource(R.string.settings_backup_import),
                    subtitle = stringResource(R.string.settings_backup_import_hint),
                    value = "",
                    onClick = onImportBackup,
                )
                // What the last export or restore did, right under the rows that did it.
                backupMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(
                            start = MawjaSpacing.large,
                            end = MawjaSpacing.large,
                            top = MawjaSpacing.small,
                            bottom = MawjaSpacing.medium,
                        ),
                    )
                }
            }

            Section(stringResource(R.string.settings_section_about)) {
                SettingRow(
                    title = stringResource(R.string.settings_app_name),
                    subtitle = stringResource(R.string.settings_app_hint),
                    value = versionName,
                )
            }
        }
    }

    if (themeSheet) {
        ModalBottomSheet(
            onDismissRequest = { themeSheet = false },
            sheetState = sheetState,
            containerColor = Containers.listFill(),
        ) {
            Column(modifier = Modifier.padding(bottom = MawjaSpacing.xLarge)) {
                com.eyadmkv.mawja.core.model.ThemeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onThemeSelected(mode)
                                themeSheet = false
                            }
                            .padding(horizontal = MawjaSpacing.xLarge, vertical = MawjaSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(mode.label()),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (mode == themeMode) {
                            MawjaIcon(
                                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (countrySheet) {
        ModalBottomSheet(
            onDismissRequest = { countrySheet = false },
            sheetState = sheetState,
            containerColor = Containers.listFill(),
        ) {
            Column(modifier = Modifier.padding(bottom = MawjaSpacing.xLarge)) {
                Countries.all.forEach { country ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCountrySelected(country.code)
                                countrySheet = false
                            }
                            .padding(horizontal = MawjaSpacing.xLarge, vertical = MawjaSpacing.medium),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CountryFlag(countryCode = country.code)
                        Text(
                            text = country.arabicName,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = MawjaSpacing.medium),
                        )
                        if (country.code == countryCode) {
                            MawjaIcon(
                                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(top = MawjaSpacing.large)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = MawjaSpacing.large, vertical = MawjaSpacing.small),
        )
        // One container per group: related settings read as one thing rather than a stack of cards.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MawjaSpacing.large)
                .clip(MaterialTheme.shapes.large)
                .background(Containers.listFill()),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Containers.listFill())
            // The whole row toggles, so the switch is not the only place a thumb can land.
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = MawjaSpacing.large, vertical = MawjaSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = MawjaSpacing.large, vertical = MawjaSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (leading != null) {
            leading()
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = MawjaSpacing.medium),
        )
        if (onClick != null) {
            MawjaIcon(
                icon = com.eyadmkv.mawja.core.ui.R.drawable.ic_chevron_down,
                contentDescription = null,
                // points the way the app reads: left, because RTL reads right to left
                modifier = Modifier
                    .padding(start = MawjaSpacing.small)
                    .graphicsLayer { rotationZ = 90f },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun com.eyadmkv.mawja.core.model.ThemeMode.label(): Int = when (this) {
    com.eyadmkv.mawja.core.model.ThemeMode.System -> R.string.settings_theme_system
    com.eyadmkv.mawja.core.model.ThemeMode.Light -> R.string.settings_theme_light
    com.eyadmkv.mawja.core.model.ThemeMode.Dark -> R.string.settings_theme_dark
    com.eyadmkv.mawja.core.model.ThemeMode.Amoled -> R.string.settings_theme_amoled
}
