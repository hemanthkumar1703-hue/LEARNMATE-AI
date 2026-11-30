package com.learnmate.ai.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.learnmate.ai.core.database.entity.LearningPreferencesEntity
import com.learnmate.ai.core.database.entity.LearningProgressEntity
import com.learnmate.ai.core.database.entity.StudentProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentProfileDao {
    @Query("SELECT * FROM student_profiles WHERE id = :studentId LIMIT 1")
    fun observeById(studentId: Long): Flow<StudentProfileEntity?>

    @Query("SELECT * FROM student_profiles ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<StudentProfileEntity>>

    @Query("SELECT * FROM student_profiles WHERE id = :studentId LIMIT 1")
    suspend fun getById(studentId: Long): StudentProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: StudentProfileEntity): Long

    @Query("UPDATE student_profiles SET preferredLanguageTag = :languageTag, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :studentId")
    suspend fun updatePreferredLanguage(studentId: Long, languageTag: String, updatedAtEpochMs: Long)

    @Query("UPDATE student_profiles SET xp = xp + :xpDelta, streakDays = :streakDays, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :studentId")
    suspend fun updateProgressStats(studentId: Long, xpDelta: Int, streakDays: Int, updatedAtEpochMs: Long)

    @Query("DELETE FROM student_profiles WHERE id = :studentId")
    suspend fun deleteById(studentId: Long)
}

@Dao
interface LearningPreferencesDao {
    @Query("SELECT * FROM learning_preferences WHERE studentId = :studentId LIMIT 1")
    fun observeForStudent(studentId: Long): Flow<LearningPreferencesEntity?>

    @Query("SELECT * FROM learning_preferences WHERE studentId = :studentId LIMIT 1")
    suspend fun getForStudent(studentId: Long): LearningPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preferences: LearningPreferencesEntity)
}

@Dao
interface LearningProgressDao {
    @Query("SELECT * FROM learning_progress WHERE studentId = :studentId ORDER BY lastStudiedEpochMs DESC")
    fun observeForStudent(studentId: Long): Flow<List<LearningProgressEntity>>

    @Query("SELECT * FROM learning_progress WHERE studentId = :studentId ORDER BY lastStudiedEpochMs DESC LIMIT 1")
    fun observeMostRecent(studentId: Long): Flow<LearningProgressEntity?>

    @Query("SELECT * FROM learning_progress WHERE id = :id AND studentId = :studentId LIMIT 1")
    suspend fun getById(id: String, studentId: Long): LearningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<LearningProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LearningProgressEntity)
}
