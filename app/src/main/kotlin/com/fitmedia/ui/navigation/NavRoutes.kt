package com.fitmedia.ui.navigation

sealed class NavRoutes(val route: String) {
    object Queue : NavRoutes("queue")
    object Result : NavRoutes("result")
    object Settings : NavRoutes("settings")
}
