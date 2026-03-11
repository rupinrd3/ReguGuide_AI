package com.reguchatai.llamaandroid.navigation

sealed class NavDestination(val route: String) {
    object Conversations : NavDestination("conversations")
    
    object Chat : NavDestination("chat/{chatId}") {
        const val ARG_CHAT_ID = "chatId"
        fun createRoute(chatId: String) = "chat/$chatId"
    }
    
    object Settings : NavDestination("settings")
}

sealed class NavRoutes {
    object Root : NavRoutes() {
        const val route = ""
    }
    
    object Conversations : NavRoutes() {
        const val route = "conversations"
    }
    
    object Chat : NavRoutes() {
        const val route = "chat/{${NavDestination.Chat.ARG_CHAT_ID}}"
        fun createRoute(chatId: String) = "chat/$chatId"
    }
    
    object Settings : NavRoutes() {
        const val route = "settings"
    }
}