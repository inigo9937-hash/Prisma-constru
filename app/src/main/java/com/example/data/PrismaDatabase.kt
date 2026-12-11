package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StudyInfoEntity::class,
        CohortEntity::class,
        TaskEntity::class,
        SurveyEntity::class,
        TechnicalEvalEntity::class,
        RootCauseEntity::class,
        ActionPlanEntity::class,
        LicenseEntity::class,
        SecurityEventEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class PrismaDatabase : RoomDatabase() {
    abstract fun prismaDao(): PrismaDao

    companion object {
        @Volatile
        private var INSTANCE: PrismaDatabase? = null

        fun getInstance(context: Context): PrismaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PrismaDatabase::class.java,
                    "prisma_ergo_construction.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
