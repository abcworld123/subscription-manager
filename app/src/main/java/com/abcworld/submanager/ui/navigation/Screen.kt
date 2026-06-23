package com.abcworld.submanager.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Dashboard : Screen("dashboard")
    data object AddSubscription : Screen("add_subscription")
    data class EditSubscription(val id: Long = 0L) : Screen("edit_subscription/{id}") {
        companion object {
            const val ROUTE = "edit_subscription/{id}"
            fun createRoute(id: Long) = "edit_subscription/$id"
        }
    }
}
