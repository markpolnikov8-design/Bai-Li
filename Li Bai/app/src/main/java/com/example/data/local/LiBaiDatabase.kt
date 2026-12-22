package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ListWordCrossRef
import com.example.data.local.entity.WordEntity
import com.example.data.local.entity.WordListEntity

@Database(
    entities = [
        WordEntity::class,
        CategoryEntity::class,
        WordListEntity::class,
        ListWordCrossRef::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(LiBaiTypeConverters::class)
abstract class LiBaiDatabase : RoomDatabase() {
    abstract fun liBaiDao(): LiBaiDao

    companion object {
        @Volatile
        private var INSTANCE: LiBaiDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE list_word_cross_ref ADD COLUMN nextReviewAt INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE list_word_cross_ref ADD COLUMN intervalDays REAL NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE list_word_cross_ref ADD COLUMN easeFactor REAL NOT NULL DEFAULT 2.5"
                )
            }
        }

        fun getInstance(context: Context): LiBaiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LiBaiDatabase::class.java,
                    "li_bai_lexicon.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
