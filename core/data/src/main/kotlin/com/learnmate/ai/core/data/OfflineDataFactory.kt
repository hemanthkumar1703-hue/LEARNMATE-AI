package com.learnmate.ai.core.data

import android.content.Context
import com.learnmate.ai.core.ai.AIEngine
import com.learnmate.ai.core.ai.AndroidDeviceCapabilityProfiler
import com.learnmate.ai.core.ai.ExecuTorchModelLoader
import com.learnmate.ai.core.ai.LlamaInferenceEngine
import com.learnmate.ai.core.ai.ModelManager
import com.learnmate.ai.core.database.LearnMateDatabase
import com.learnmate.ai.core.datastore.DataStorePreferencesSource

object OfflineDataFactory {
    fun createStudentRepository(context: Context): StudentRepository {
        val appContext = context.applicationContext
        val database = LearnMateDatabase.create(appContext)
        val preferencesDataSource = DataStorePreferencesSource.create(appContext)
        return OfflineFirstStudentRepository(
            database = database,
            preferencesDataSource = preferencesDataSource
        )
    }

    fun createAiEngine(context: Context): AIEngine {
        val profiler = AndroidDeviceCapabilityProfiler(context.applicationContext)
        return LlamaInferenceEngine(
            capabilityProfiler = profiler,
            modelLoader = ExecuTorchModelLoader()
        )
    }

    fun createTutorRepository(
        context: Context,
        studentRepository: StudentRepository,
        aiEngine: AIEngine
    ): TutorRepository {
        val appContext = context.applicationContext
        val profiler = AndroidDeviceCapabilityProfiler(appContext)
        val modelManager = ModelManager(appContext, profiler)
        return OfflineTutorRepository(
            studentRepository = studentRepository,
            aiEngine = aiEngine,
            modelManager = modelManager
        )
    }
}
