package com.eyadmkv.mawja.core.database

import android.database.Cursor
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * What a real database at version 6 keeps when it is migrated to 8.
 *
 * The other migration test asserts the schema that shipped, which is a different claim: a migration
 * can produce the right columns and still lose the rows. This one builds the database a 1.1.0
 * install would have, fills it with the rows a listener would have, runs the real migration objects
 * and reads the rows back.
 *
 * The fixture is built from the exported schema, not from a copy of the DDL kept here: the version 5
 * schema comes out of `5.json`, and the step to version 6 is [MawjaMigrations.MIGRATION_5_6] itself.
 * Room then opens the file and runs 6 -> 7 and 7 -> 8 through the same objects the app uses, and its
 * own identity check fails the test if the result is not the schema the database declares.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MigrationPreservesDataTest {

    private lateinit var file: File

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        file = context.getDatabasePath("migration-preserves-data.db")
        file.parentFile?.mkdirs()
        file.delete()
    }

    @After
    fun tearDown() {
        file.delete()
    }

    @Test
    fun `favourites, stations and history survive six to eight`() {
        seedVersion6()

        val db = Room.databaseBuilder(
            RuntimeEnvironment.getApplication(),
            MawjaDatabase::class.java,
            file.absolutePath,
        )
            .addMigrations(MawjaMigrations.MIGRATION_6_7, MawjaMigrations.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()

        try {
            val raw = db.openHelper.writableDatabase
            assertEquals("the file should be at the version the database declares", 8, int(raw, "PRAGMA user_version"))

            // Favourites: the rows, their order and their timestamps.
            raw.query("SELECT stationId, savedAt, position FROM favorites ORDER BY position").use { cursor ->
                assertEquals(2, cursor.count)
                cursor.moveToFirst()
                assertEquals(FAVOURITE_A, cursor.getString(0))
                assertEquals(1_700_000_000_000L, cursor.getLong(1))
                assertEquals(0, cursor.getInt(2))
                cursor.moveToNext()
                assertEquals(FAVOURITE_B, cursor.getString(0))
                assertEquals(1, cursor.getInt(2))
            }

            // Stations: what was there stays, and the columns 7 and 8 add are empty rather than
            // invented. A cached station has no codec or description until the directory is asked.
            raw.query(
                "SELECT name, streamUrl, clickCount, city, codec, bitrate, description, homepage " +
                    "FROM stations WHERE id = ?",
                arrayOf(FAVOURITE_A),
            ).use { cursor ->
                assertTrue("the favourite's station should still be cached", cursor.moveToFirst())
                assertEquals("إذاعة القرآن الكريم من القاهرة", cursor.getString(0))
                assertEquals("http://n12.radiojar.com/8s5u5tpdtwzuv", cursor.getString(1))
                assertEquals(41, cursor.getInt(2))
                assertEquals("القاهرة", cursor.getString(3))
                assertNull("codec is added by 7 and was never set", cursor.getString(4))
                assertNull("bitrate is added by 7 and was never set", cursor.getString(5))
                assertNull("description is added by 8 and was never set", cursor.getString(6))
                assertNull("homepage is added by 8 and was never set", cursor.getString(7))
            }

            // History: the two new columns are NOT NULL, so a migration that forgets their default
            // either fails here or leaves a row that cannot be read back.
            raw.query(
                "SELECT id, title, url, lastPlayedAt, playCount, lastPositionMs FROM history " +
                    "ORDER BY lastPlayedAt DESC",
            ).use { cursor ->
                assertEquals("both history rows should survive", 2, cursor.count)
                cursor.moveToFirst()
                assertEquals("episode-1", cursor.getString(0))
                assertEquals("الحلقة الأولى", cursor.getString(1))
                assertEquals("https://example.net/ep1.mp3", cursor.getString(2))
                assertEquals(1_700_000_500_000L, cursor.getLong(3))
                assertEquals("a row that was never counted starts at zero", 0, cursor.getInt(4))
                assertEquals("a row that was never resumed starts at zero", 0, cursor.getInt(5))
                cursor.moveToNext()
                assertEquals(FAVOURITE_A, cursor.getString(0))
                assertEquals(1_700_000_400_000L, cursor.getLong(3))
            }

            // The index 7 adds, and the tables 8 adds.
            assertTrue("index_history_lastPlayedAt should exist", exists(raw, "index_history_lastPlayedAt", "index"))
            assertTrue("collections should exist", exists(raw, "collections", "table"))
            assertTrue("collection_items should exist", exists(raw, "collection_items", "table"))

            // And the rows can be written again, which is what a working migration has to allow:
            // a NOT NULL column added without a default would fail this insert.
            raw.execSQL(
                "INSERT INTO history (id, isEpisode, title, url, logoUrl, countryCode, city, isCustom, " +
                    "showId, showTitle, lastPlayedAt, playCount, lastPositionMs) " +
                    "VALUES ('after', 0, 'بعد الترحيل', 'https://example.net/x.mp3', NULL, 'EG', NULL, 0, " +
                    "NULL, NULL, 1700000900000, 3, 12000)",
            )
        } finally {
            db.close()
        }
    }

    /**
     * The database a 1.1.0 install has: the exported version 5 schema, then the real 5 -> 6
     * migration, then rows. Version 6 never had its schema exported, so this is how it is
     * reconstructed - out of the shipped schema and the shipped migration, not out of a guess.
     */
    private fun seedVersion6() {
        val schema = File(
            "schemas/com.eyadmkv.mawja.core.database.MawjaDatabase/5.json",
        ).readText()
        // A support database on the same file Room will open: the migrations take this type, and
        // the platform SQLite underneath it is the one the app uses on a phone.
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(RuntimeEnvironment.getApplication())
                .name(file.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        val db = helper.writableDatabase
        try {
            val entities = JSONObject(schema).getJSONObject("database").getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (position in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(position).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }

            // The real migration, so the fixture is the schema that shipped as version 6.
            MawjaMigrations.MIGRATION_5_6.migrate(db)
            db.execSQL("PRAGMA user_version = 6")

            db.execSQL(
                "INSERT INTO stations (id, name, streamUrl, countryCode, logoUrl, clickCount, " +
                    "cachedCountry, city, isCustom) VALUES " +
                    "('$FAVOURITE_A', 'إذاعة القرآن الكريم من القاهرة', " +
                    "'http://n12.radiojar.com/8s5u5tpdtwzuv', 'EG', NULL, 41, 'EG', 'القاهرة', 0)",
            )
            db.execSQL(
                "INSERT INTO favorites (stationId, savedAt, position) VALUES " +
                    "('$FAVOURITE_A', 1700000000000, 0), ('$FAVOURITE_B', 1700000100000, 1)",
            )
            db.execSQL(
                "INSERT INTO history (id, isEpisode, title, url, logoUrl, countryCode, city, isCustom, " +
                    "showId, showTitle, lastPlayedAt) VALUES " +
                    "('episode-1', 1, 'الحلقة الأولى', 'https://example.net/ep1.mp3', NULL, NULL, NULL, 0, " +
                    "'show-1', 'برنامج', 1700000500000), " +
                    "('$FAVOURITE_A', 0, 'إذاعة القرآن الكريم من القاهرة', " +
                    "'http://n12.radiojar.com/8s5u5tpdtwzuv', NULL, 'EG', 'القاهرة', 0, NULL, NULL, 1700000400000)",
            )
        } finally {
            helper.close()
        }
    }

    private fun int(db: androidx.sqlite.db.SupportSQLiteDatabase, sql: String): Int =
        db.query(sql).use { cursor: Cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else -1 }

    private fun exists(db: androidx.sqlite.db.SupportSQLiteDatabase, name: String, type: String): Boolean =
        db.query("SELECT name FROM sqlite_master WHERE name = ? AND type = ?", arrayOf(name, type))
            .use { cursor -> cursor.count > 0 }

    private companion object {
        const val FAVOURITE_A = "8e63e8b6-4e70-4bc0-9f5d-07e8477a4480"
        const val FAVOURITE_B = "d241e555-1111-2222-3333-444455556666"
    }
}
