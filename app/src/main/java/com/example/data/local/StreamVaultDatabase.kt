package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CountryEntity::class,
        ChannelEntity::class,
        FavouriteEntity::class,
        LastWatchedEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class StreamVaultDatabase : RoomDatabase() {
    abstract fun dao(): StreamVaultDao

    companion object {
        @Volatile
        private var INSTANCE: StreamVaultDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE channels ADD COLUMN normalizedName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE channels ADD COLUMN fallbackStreamUrlsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE channels ADD COLUMN youtubeVideoId TEXT")
                db.execSQL("ALTER TABLE channels ADD COLUMN youtubeChannelId TEXT")
                db.execSQL("ALTER TABLE channels ADD COLUMN youtubePageUrl TEXT")
                db.execSQL("ALTER TABLE channels ADD COLUMN sourceFlags TEXT NOT NULL DEFAULT 'iptv-org'")

                db.execSQL("ALTER TABLE favourites ADD COLUMN youtubeVideoId TEXT")
                db.execSQL("ALTER TABLE favourites ADD COLUMN youtubeChannelId TEXT")
                db.execSQL("ALTER TABLE favourites ADD COLUMN youtubePageUrl TEXT")

                db.execSQL("ALTER TABLE last_watched ADD COLUMN youtubeVideoId TEXT")
                db.execSQL("ALTER TABLE last_watched ADD COLUMN youtubeChannelId TEXT")
                db.execSQL("ALTER TABLE last_watched ADD COLUMN youtubePageUrl TEXT")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE countries SET channelsLastUpdated = 0")
            }
        }

        fun getInstance(context: Context): StreamVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StreamVaultDatabase::class.java,
                    "streamvault_live.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
