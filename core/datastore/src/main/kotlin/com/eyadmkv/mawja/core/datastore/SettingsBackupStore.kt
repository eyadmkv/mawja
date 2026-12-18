package com.eyadmkv.mawja.core.datastore

import com.eyadmkv.mawja.core.data.BackupSettings
import com.eyadmkv.mawja.core.data.BackupSettingsStore
import com.eyadmkv.mawja.core.model.LayoutMode
import com.eyadmkv.mawja.core.model.ThemeMode
import kotlinx.coroutines.flow.first

/**
 * The four settings a backup carries, read from and written to the stores that own them.
 *
 * A value the backup does not carry, or one this build cannot parse, is left as it is rather than
 * reset to a default: a restore adds what the file knows and does not invent the rest.
 */
class SettingsBackupStore(
    private val countryStore: CountryStore,
    private val themeStore: ThemeStore,
    private val layoutStore: LayoutStore,
    private val downloadsStore: DownloadsStore,
) : BackupSettingsStore {

    override suspend fun read(): BackupSettings = BackupSettings(
        countryCode = countryStore.countryCode.first(),
        themeMode = themeStore.themeMode.first().name,
        layoutMode = layoutStore.layoutMode.first().name,
        downloadsOverMobileData = downloadsStore.overMobileData.first(),
    )

    override suspend fun write(settings: BackupSettings) {
        settings.countryCode?.let { countryStore.setCountry(it) }
        settings.themeMode
            ?.let { stored -> runCatching { ThemeMode.valueOf(stored) }.getOrNull() }
            ?.let { themeStore.setThemeMode(it) }
        settings.layoutMode
            ?.let { stored -> runCatching { LayoutMode.valueOf(stored) }.getOrNull() }
            ?.let { layoutStore.setLayoutMode(it) }
        settings.downloadsOverMobileData?.let { downloadsStore.setOverMobileData(it) }
    }
}
