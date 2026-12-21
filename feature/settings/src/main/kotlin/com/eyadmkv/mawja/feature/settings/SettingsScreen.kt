package com.eyadmkv.mawja.feature.settings

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.eyadmkv.mawja.core.model.ThemeMode
import com.eyadmkv.mawja.core.ui.R as UiR
import com.eyadmkv.mawja.core.ui.mirroredInRtl
import com.eyadmkv.mawja.core.ui.component.ChoiceSheet
import com.eyadmkv.mawja.core.ui.component.SettingsRow
import com.eyadmkv.mawja.core.ui.component.SettingsSection
import com.eyadmkv.mawja.core.ui.component.SettingsSwitchRow
import com.eyadmkv.mawja.core.ui.component.CountryFlag
import com.eyadmkv.mawja.core.ui.component.CountrySheet
import com.eyadmkv.mawja.core.ui.icon.MawjaIcon
import com.eyadmkv.mawja.core.ui.theme.MawjaSpacing

/**
 * Settings, in the order the mockup was approved: what plays, what it plays, how it looks, and
 * what this is. Every row that leads somewhere says where it leads with a chevron, and the two
 * pickers (market and theme) open as sheets.
 */
@Composable
fun SettingsScreen(
    countryCode: String,
    countryLabel: String,
    favoritesCount: Int,
    versionName: String,
    sleepTimerValue: String,
    themeMode: ThemeMode,
    onCountrySelected: (String) -> Unit,
    onFavorites: () -> Unit,
    onSleepTimer: () -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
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
    // Android 13 owns the per-app language, so the row is a shortcut to its own screen rather than a
    // picker of the app's: the app stores no language of its own and the system still decides.
    val context = LocalContext.current
    val languageSettings = remember(context) { perAppLanguageSettings(context) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MawjaSpacing.xSmall, end = MawjaSpacing.large, top = MawjaSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                MawjaIcon(
                    icon = UiR.drawable.ic_arrow_back,
                    contentDescription = stringResource(R.string.settings_back),
                    // the glyph points left, and is mirrored only when the layout reads right to left
                    modifier = mirroredInRtl(),
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(start = MawjaSpacing.xSmall)
                    .semantics { heading() },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SettingsSection(stringResource(R.string.settings_section_playback)) {
                SettingsRow(
                    title = stringResource(R.string.settings_sleep_timer),
                    subtitle = stringResource(R.string.settings_sleep_timer_hint),
                    value = sleepTimerValue,
                    onClick = onSleepTimer,
                )
            }

            SettingsSection(stringResource(R.string.settings_section_content)) {
                SettingsRow(
                    title = stringResource(R.string.settings_country),
                    subtitle = stringResource(R.string.settings_country_hint),
                    value = countryLabel,
                    leading = { CountryFlag(countryCode = countryCode) },
                    onClick = { countrySheet = true },
                )
                SettingsRow(
                    title = stringResource(R.string.settings_favorites),
                    value = pluralStringResource(R.plurals.settings_favorites_count, favoritesCount, favoritesCount.toString()),
                    onClick = onFavorites,
                )
                SettingsRow(
                    title = stringResource(R.string.settings_custom_stations),
                    subtitle = stringResource(R.string.settings_custom_stations_hint),
                    value = pluralStringResource(
                        R.plurals.settings_favorites_count,
                        customStationsCount,
                        customStationsCount.toString(),
                    ),
                    onClick = onCustomStations,
                )
            }

            SettingsSection(stringResource(R.string.settings_section_downloads)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_downloads_mobile_data),
                    subtitle = stringResource(R.string.settings_downloads_mobile_data_hint),
                    checked = downloadsOverMobileData,
                    onCheckedChange = onDownloadsOverMobileData,
                )
            }

            SettingsSection(stringResource(R.string.settings_section_look)) {
                if (languageSettings != null) {
                    SettingsRow(
                        title = stringResource(R.string.settings_language),
                        subtitle = stringResource(R.string.settings_language_hint),
                        onClick = { runCatching { context.startActivity(languageSettings) } },
                    )
                } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    // Nothing to open on this Android, so the row explains where the language comes
                    // from instead of doing nothing when tapped.
                    SettingsRow(
                        title = stringResource(R.string.settings_language),
                        subtitle = stringResource(R.string.settings_language_follows_phone),
                    )
                }
                SettingsRow(
                    title = stringResource(R.string.settings_theme),
                    value = stringResource(themeMode.label()),
                    onClick = { themeSheet = true },
                )
            }

            SettingsSection(stringResource(R.string.settings_section_backup)) {
                SettingsRow(
                    title = stringResource(R.string.settings_backup_export),
                    subtitle = stringResource(R.string.settings_backup_export_hint),
                    onClick = onExportBackup,
                )
                SettingsRow(
                    title = stringResource(R.string.settings_backup_import),
                    subtitle = stringResource(R.string.settings_backup_import_hint),
                    onClick = onImportBackup,
                )
                // What the last export or restore did, right under the rows that did it. A live
                // region, so TalkBack says it when it appears instead of leaving it to be found.
                backupMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .semantics { liveRegion = LiveRegionMode.Polite }
                            .padding(
                                start = MawjaSpacing.large,
                                end = MawjaSpacing.large,
                                top = MawjaSpacing.small,
                                bottom = MawjaSpacing.medium,
                            ),
                    )
                }
            }

            SettingsSection(stringResource(R.string.settings_section_about)) {
                SettingsRow(
                    title = stringResource(R.string.settings_app_name),
                    subtitle = stringResource(R.string.settings_app_hint),
                    value = versionName,
                )
                // Both stores ask for the policy inside the app, not only in the listing. One page
                // on the web serves both languages, so this opens it rather than keeping a second
                // copy here that could drift from the published one.
                SettingsRow(
                    title = stringResource(R.string.settings_privacy),
                    subtitle = stringResource(R.string.settings_privacy_hint),
                    onClick = { openPrivacyPolicy(context) },
                )
            }

            // Room to scroll the last row clear of the gesture bar, whatever height that bar is.
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            Spacer(modifier = Modifier.height(MawjaSpacing.xLarge))
        }
    }

    if (themeSheet) {
        ChoiceSheet(
            options = ThemeMode.entries.toList(),
            optionKey = { it },
            isSelected = { it == themeMode },
            onChoose = onThemeSelected,
            onDismiss = { themeSheet = false },
        ) { mode ->
            Text(
                text = stringResource(mode.label()),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (countrySheet) {
        CountrySheet(
            title = stringResource(R.string.settings_country),
            selected = countryCode,
            onSelect = onCountrySelected,
            onDismiss = { countrySheet = false },
        )
    }
}

private fun ThemeMode.label(): Int = when (this) {
    ThemeMode.System -> R.string.settings_theme_system
    ThemeMode.Light -> R.string.settings_theme_light
    ThemeMode.Dark -> R.string.settings_theme_dark
    ThemeMode.Amoled -> R.string.settings_theme_amoled
}

/**
 * The system's per-app language screen for this app, or null where there is none: below Android 13
 * the platform has no such setting, and a build without it (or a device that does not answer the
 * intent) must not show a row that goes nowhere.
 */
private fun perAppLanguageSettings(context: android.content.Context): android.content.Intent? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    val intent = android.content.Intent(
        android.provider.Settings.ACTION_APP_LOCALE_SETTINGS,
        android.net.Uri.fromParts("package", context.packageName, null),
    )
    return intent.takeIf { it.resolveActivity(context.packageManager) != null }
}

/**
 * Opens the privacy policy in the browser. The page is the app's own and covers both languages, so
 * the app keeps no copy of the text; a device with nothing to open a web page is the only case
 * where the link has to say the address instead of following it.
 */
private fun openPrivacyPolicy(context: android.content.Context) {
    val url = context.getString(R.string.settings_privacy_url)
    val intent = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse(url),
    )
    if (intent.resolveActivity(context.packageManager) == null) {
        android.widget.Toast.makeText(context, url, android.widget.Toast.LENGTH_LONG).show()
        return
    }
    context.startActivity(intent)
}
