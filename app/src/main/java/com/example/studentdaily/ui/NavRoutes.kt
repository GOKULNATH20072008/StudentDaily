package com.example.studentdaily.ui

sealed class NavRoutes(val route: String) {
    object Home : NavRoutes("home")
    object Planner : NavRoutes("planner") {
        const val routeDefinition = "planner?mode={mode}"
        fun createRoute(mode: String?) = if (mode != null) "planner?mode=$mode" else "planner"
    }
    object Mess : NavRoutes("mess")
    object Expenses : NavRoutes("expenses")
    object Academic : NavRoutes("academic")
    
    object AddClass : NavRoutes("add_class")
    object AddMenu : NavRoutes("add_menu")
    object AddExpense : NavRoutes("add_expense")
    object WeekMenuForm : NavRoutes("week_menu_form")
    object Settings : NavRoutes("settings")

    companion object {
        val validStartDestinations = setOf(
            "home",
            "planner?mode=timetable",
            "planner?mode=weekly",
            "planner?mode=daily",
            "mess",
            "expenses",
            "academic"
        )

        fun resolveStartDestination(raw: String?): Pair<String, String?> {
            return when (raw) {
                "planner?mode=timetable" -> Planner.routeDefinition to "timetable"
                "planner?mode=weekly" -> Planner.routeDefinition to "weekly"
                "planner?mode=daily" -> Planner.routeDefinition to "daily"
                Mess.route -> Mess.route to null
                Expenses.route -> Expenses.route to null
                Academic.route -> Academic.route to null
                else -> Home.route to null
            }
        }
    }
}
