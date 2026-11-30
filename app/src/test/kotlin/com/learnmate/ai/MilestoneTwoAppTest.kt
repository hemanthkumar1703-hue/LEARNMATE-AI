package com.learnmate.ai

import com.learnmate.ai.navigation.LearnMateRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MilestoneTwoAppTest {

    @Test
    fun `top level navigation tabs cover core student surfaces without onboarding`() {
        assertEquals(5, LearnMateRoute.topLevelTabs.size)
        assertFalse(LearnMateRoute.topLevelTabs.contains(LearnMateRoute.ONBOARDING))
        assertEquals("home", LearnMateRoute.HOME.route)
        assertEquals("tutor", LearnMateRoute.TUTOR.route)
    }
}
