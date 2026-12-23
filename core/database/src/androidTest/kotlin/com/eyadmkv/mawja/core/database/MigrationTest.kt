package com.eyadmkv.mawja.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The upgrade path a phone will actually take: 5 → 6 → 7, in one run.
 *
 * This app ships with `fallbackToDestructiveMigration(dropAllTables = true)`, so a migration that
 * does not match its entity does not fail loudly on a real phone: it drops the database and the
 * user's favourites with it. That makes this the one test worth having on a device, and the reason
 * it asserts on the rows that already existed rather than only on the schema.
 *
 * Runs on a device or emulator: `./gradlew :core:database:connectedDebugAndroidTest`. The schema
 * JSONs it validates against are the ones exported into `core/database/schemas`.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MawjaDatabase::class.java,
    )

    @Test
    fun migrate5to8KeepsFavouritesAndAddsHistoryQualityAndCollections() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            db.execSQL(
                "INSERT INTO stations (id, name, streamUrl, countryCode, logoUrl, clickCount, " +
                    "cachedCountry, city, isCustom) " +
                    "VALUES ('station-1', 'البرنامج العام', 'https://example.invalid/stream', 'EG', " +
                    "NULL, 42, 'EG', 'القاهرة', 0)",
            )
            db.execSQL("INSERT INTO favorites (stationId, savedAt, position) VALUES ('station-1', 1, 0)")
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            8,
            true,
            MawjaMigrations.MIGRATION_5_6,
            MawjaMigrations.MIGRATION_6_7,
            MawjaMigrations.MIGRATION_7_8,
        ).use { db ->
            // The favourite survived the two schema changes: this is what the destructive fallback
            // would have taken.
            db.query("SELECT stationId FROM favorites").use { cursor ->
                assertTrue("favourites were dropped by a migration", cursor.moveToFirst())
                assertEquals("station-1", cursor.getString(0))
                assertEquals(1, cursor.count)
            }

            // 6 -> 7 adds quality, nullable, so the row that existed before it reads as unknown
            // rather than as a made-up bitrate.
            db.query("SELECT codec, bitrate FROM stations WHERE id = 'station-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue("codec should be null on a row that predates the column", cursor.isNull(0))
                assertTrue("bitrate should be null on a row that predates the column", cursor.isNull(1))
            }

            // 7 -> 8 adds what a station says about itself, absent until the directory is asked.
            db.query("SELECT description, homepage FROM stations WHERE id = 'station-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue("description should be null on a row that predates the column", cursor.isNull(0))
                assertTrue("homepage should be null on a row that predates the column", cursor.isNull(1))
            }
            db.query("SELECT COUNT(*) FROM collections").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM collection_items").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }

            // 5 -> 6 adds history, empty on an upgraded install.
            db.query("SELECT COUNT(*) FROM history").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
