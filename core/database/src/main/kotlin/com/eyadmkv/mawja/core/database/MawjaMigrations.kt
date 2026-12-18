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

    val all: Array<Migration> = arrayOf(MIGRATION_4_5)
}
