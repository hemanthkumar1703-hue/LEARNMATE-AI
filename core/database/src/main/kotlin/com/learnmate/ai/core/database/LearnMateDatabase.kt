package com.learnmate.ai.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.learnmate.ai.core.database.converter.LearnMateConverters
import com.learnmate.ai.core.database.dao.LearningPreferencesDao
import com.learnmate.ai.core.database.dao.LearningProgressDao
import com.learnmate.ai.core.database.dao.StudentProfileDao
import com.learnmate.ai.core.database.entity.LearningPreferencesEntity
import com.learnmate.ai.core.database.entity.LearningProgressEntity
import com.learnmate.ai.core.database.entity.StudentProfileEntity

@Database(
    entities = [
        StudentProfileEntity::class,
        LearningPreferencesEntity::class,
        LearningProgressEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(LearnMateConverters::class)
abstract class LearnMateDatabase : RoomDatabase() {
    abstract fun studentProfileDao(): StudentProfileDao
    abstract fun learningPreferencesDao(): LearningPreferencesDao
    abstract fun learningProgressDao(): LearningProgressDao

    companion object {
        const val DATABASE_NAME = "learnmate_offline.db"

        fun create(context: Context): LearnMateDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                LearnMateDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*LearnMateMigrations.ALL)
                .build()
    }
}

object LearnMateMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `student_profiles` ADD COLUMN `learningGoalFocus` TEXT NOT NULL DEFAULT 'Concept clarity'"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `learning_progress` (
                    `id` TEXT NOT NULL,
                    `studentId` INTEGER NOT NULL,
                    `subject` TEXT NOT NULL,
                    `topicTitle` TEXT NOT NULL,
                    `completedLessons` INTEGER NOT NULL,
                    `totalLessons` INTEGER NOT NULL,
                    `masteryPercent` INTEGER NOT NULL,
                    `lastStudiedEpochMs` INTEGER NOT NULL,
                    PRIMARY KEY(`id`, `studentId`),
                    FOREIGN KEY(`studentId`) REFERENCES `student_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_learning_progress_studentId` ON `learning_progress` (`studentId`)"
            )
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
