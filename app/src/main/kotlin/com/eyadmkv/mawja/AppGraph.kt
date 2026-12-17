package com.eyadmkv.mawja

import android.content.Context
import androidx.room.Room
import com.eyadmkv.mawja.core.data.StationRepository
import com.eyadmkv.mawja.core.database.MawjaDatabase
import com.eyadmkv.mawja.core.datastore.CountryStore
import com.eyadmkv.mawja.core.datastore.LayoutStore
import com.eyadmkv.mawja.core.datastore.ThemeStore
import com.eyadmkv.mawja.core.network.RadioBrowserClient

/**
 * The app's object graph, built once in the Application.
 *
 * Small and explicit on purpose: it is one database, one directory client and one repository.
 * When the screens grow their own ViewModels with Hilt, this becomes the modules that feed them.
 */
class AppGraph(context: Context) {

    private val database: MawjaDatabase = Room.databaseBuilder(
        context.applicationContext,
        MawjaDatabase::class.java,
        MawjaDatabase.NAME,
    ).fallbackToDestructiveMigration(dropAllTables = true).build()

    private val directory = RadioBrowserClient(userAgent = "Mawja/${BuildConfig.VERSION_NAME}")

    val countryStore = CountryStore(context.applicationContext)

    val layoutStore = LayoutStore(context.applicationContext)

    val themeStore = ThemeStore(context.applicationContext)

    val stationRepository: StationRepository = StationRepository(
        client = directory,
        stationDao = database.stationDao(),
    )
}
