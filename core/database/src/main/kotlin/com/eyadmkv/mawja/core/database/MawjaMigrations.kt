package com.eyadmkv.mawja.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema changes, written out rather than dropped.
 *
 * The builder still has a destructive fallback for a database that cannot be migrated at all, but
 * that fallback costs the user their favourites, so every version that ships with a real change gets
 * a migration here first.
 */
object MawjaMigrations {

    /**
     * 4 -> 5: a station can be typed in by hand.
     *
     * The column is added with a default of 0, so every station already cached stays a directory
     * station and nothing else changes. No table is rebuilt and no row is touched.
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE stations ADD COLUMN isCustom INTEGER NOT NULL DEFAULT 0")
        }
    }

    /** 5 -> 6: listening history. A new table only, so favourites and stations are untouched. */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS history (id TEXT NOT NULL, isEpisode INTEGER NOT NULL, " +
                    "title TEXT NOT NULL, url TEXT NOT NULL, logoUrl TEXT, countryCode TEXT, city TEXT, " +
                    "isCustom INTEGER NOT NULL, showId TEXT, showTitle TEXT, " +
                    "lastPlayedAt INTEGER NOT NULL, PRIMARY KEY(id))",
            )
        }
    }

    /** 6 -> 7: quality survives the cache. Both columns are nullable, so no row needs a value. */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Quality, carried through the cache so a station read back from Room still knows it.
            db.execSQL("ALTER TABLE stations ADD COLUMN codec TEXT")
            db.execSQL("ALTER TABLE stations ADD COLUMN bitrate INTEGER")
            // History gains a count and a resume position. Both are NOT NULL, so they are added
            // with a default: an existing row has been played at least never, and starts at zero.
            db.execSQL("ALTER TABLE history ADD COLUMN playCount INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE history ADD COLUMN lastPositionMs INTEGER NOT NULL DEFAULT 0")
            // Recents is "the newest N", which is a full scan without this.
            db.execSQL("CREATE INDEX IF NOT EXISTS index_history_lastPlayedAt ON history (lastPlayedAt)")
        }
    }

    val all: Array<Migration> = arrayOf(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
}
