package com.learnmate.ai

import android.content.Context
import com.learnmate.ai.core.ai.AIEngine
import com.learnmate.ai.core.data.OfflineDataFactory
import com.learnmate.ai.core.data.StudentRepository
import com.learnmate.ai.core.data.TutorRepository

interface AppContainer {
    val studentRepository: StudentRepository
    val aiEngine: AIEngine
    val tutorRepository: TutorRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val studentRepository: StudentRepository by lazy {
        OfflineDataFactory.createStudentRepository(appContext)
    }

    override val aiEngine: AIEngine by lazy {
        OfflineDataFactory.createAiEngine(appContext)
    }

    override val tutorRepository: TutorRepository by lazy {
        OfflineDataFactory.createTutorRepository(
            context = appContext,
            studentRepository = studentRepository,
            aiEngine = aiEngine
        )
    }
}
