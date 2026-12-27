package com.example.studentdaily

import com.example.studentdaily.ui.NavRoutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationRouteTest {
    @Test
    fun academicRouteIsStartDestinationCompatible() {
        val resolved = NavRoutes.resolveStartDestination(NavRoutes.Academic.route)

        assertEquals(NavRoutes.Academic.route, resolved.first)
        assertEquals(null, resolved.second)
        assertTrue(NavRoutes.validStartDestinations.contains(NavRoutes.Academic.route))
    }

    @Test
    fun plannerRoutePreservesSelectedMode() {
        val route = NavRoutes.Planner.createRoute("daily")
        val resolved = NavRoutes.resolveStartDestination(route)

        assertEquals(NavRoutes.Planner.routeDefinition, resolved.first)
        assertEquals("daily", resolved.second)
    }
}
