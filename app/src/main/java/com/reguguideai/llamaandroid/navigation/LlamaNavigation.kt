package com.reguchatai.llamaandroid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.reguchatai.llamaandroid.ui.chat.ChatScreen
import com.reguchatai.llamaandroid.ui.chat.ChatViewModel
import com.reguchatai.llamaandroid.ui.conversations.ConversationListScreen
import com.reguchatai.llamaandroid.settings.SettingsScreen
import com.reguchatai.llamaandroid.settings.SettingsViewModel
import com.reguchatai.llamaandroid.ui.conversations.ConversationListViewModel


object NavArguments {
    object ChatId {
        const val key = "chatId"
    }
}

@Composable
fun LlamaNavigation(
    navController: NavHostController,
    chatViewModel: ChatViewModel,
    conversationListViewModel: ConversationListViewModel, // Add this
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    startDestination: String = NavDestination.Conversations.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(route = NavRoutes.Conversations.route) {
            ConversationListScreen(
                viewModel = conversationListViewModel, // Updated
                onChatClick = { chatId ->
                    navController.navigate(NavRoutes.Chat.createRoute(chatId))
                },
                onNewChatClick = {
                    chatViewModel.createChat { chatId ->
                        navController.navigate(NavRoutes.Chat.createRoute(chatId))
                    }
                },
                onSettingsClick = {
                    navController.navigate(NavRoutes.Settings.route)
                }
            )
        }

        // Chat Screen
        composable(
            route = NavRoutes.Chat.route,
            arguments = listOf(
                navArgument(NavArguments.ChatId.key) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getString(NavArguments.ChatId.key)
            requireNotNull(chatId) { "Chat ID is required" }
            
            ChatScreen(
                viewModel = chatViewModel,
                onBackPressed = {
                    navController.navigateUp()
                },
                onSettingsClick = {
                    navController.navigate(NavRoutes.Settings.route)
                }
            )
            
            // Set current chat ID
            chatViewModel.onCurrentChatIdRestored(chatId)
        }

        // Settings Screen
        composable(route = NavRoutes.Settings.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onBackPressed = {
                    navController.navigateUp()
                }
            )
        }
    }
}

// Extension function to help with navigation
fun NavHostController.navigateSingleTop(route: String) {
    this.navigate(route) {
        // Pop up to the start destination of the graph to avoid stacking destinations
        popUpTo(graph.startDestinationId) {
            saveState = true
        }
        // Avoid multiple copies of the same destination when reselecting the same item
        launchSingleTop = true
        // Restore state when reselecting a previously selected item
        restoreState = true
    }
}