package com.learnmate.ai.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "student_profiles")
data class StudentProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val displayName: String,
    val educationTrack: String,
    val educationCategory: String,
    val academicLevel: String,
    val selectedSubjects: List<String>,
    val preferredLanguageTag: String,
    val learningStyles: List<String>,
    val dailyGoalMinutes: Int,
    @ColumnInfo(defaultValue = "Concept clarity")
    val learningGoalFocus: String = "Concept clarity",
    val xp: Int,
    val streakDays: Int,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "learning_preferences",
    foreignKeys = [
        ForeignKey(
            entity = StudentProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["studentId"], unique = true)]
)
data class LearningPreferencesEntity(
    @PrimaryKey
    val studentId: Long,
    val preferredLanguageTag: String,
    val learningStyles: List<String>,
    val dailyGoalMinutes: Int,
    val preferredDifficulty: String,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "learning_progress",
    primaryKeys = ["id", "studentId"],
    foreignKeys = [
        ForeignKey(
            entity = StudentProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["studentId"])]
)
data class LearningProgressEntity(
    val id: String,
    val studentId: Long,
    val subject: String,
    val topicTitle: String,
    val completedLessons: Int,
    val totalLessons: Int,
    val masteryPercent: Int,
    val lastStudiedEpochMs: Long
)
