package com.reguchatai.llamaandroid.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel responsible for managing navigation state and interaction with NavController.
 */
class NavigationViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val navigationStateHandler = NavigationStateHandler(savedStateHandle)

    private val _currentRoute = MutableStateFlow<String?>(null)
    val currentRoute: StateFlow<String?> = _currentRoute.asStateFlow()

    private val _navigationState = MutableStateFlow<NavigationState?>(null)
    val navigationState: StateFlow<NavigationState?> = _navigationState.asStateFlow()

    /**
     * Updates the current route based on navigation changes.
     */
    fun updateCurrentRoute(route: String?) {
        viewModelScope.launch {
            _currentRoute.value = route
        }
    }

    /**
     * Saves the current navigation state, including back stack routes.
     */
    fun saveNavigationState(navController: NavController) {
        val currentDestination = navController.currentDestination?.route ?: return
        val backStackRoutes = navController.currentBackStackEntry?.destination?.route?.let { route ->
            listOf(route)
        } ?: emptyList()
        
        val conversationId = when {
            currentDestination.startsWith("chat/") -> 
                currentDestination.substringAfter("chat/") 
            else -> null
        }

        navigationStateHandler.saveNavigationState(
            NavigationState(
                currentRoute = currentDestination,
                conversationId = conversationId,
                backStackRoutes = backStackRoutes
            )
        )

        navigationStateHandler.saveConversationId(conversationId)
    }

    /**
     * Restores the saved navigation state.
     */
    fun restoreNavigationState(navController: NavController) {
        val savedState = navigationStateHandler.getSavedNavigationState()
        savedState?.let { state ->
            navController.navigate(state.currentRoute)
            state.backStackRoutes.reversed().forEach<String> { route ->
                navController.navigate(route)
            }
        }
    }

    /**
     * Clears the saved navigation state.
     */
    fun clearNavigationState() {
        viewModelScope.launch {
            navigationStateHandler.clearNavigationState()
            _navigationState.value = null
        }
    }

    /**
     * Observes and updates navigation state on any changes.
     */
    fun observeNavigationState(navController: NavController) {
        viewModelScope.launch {
            navController.currentBackStackEntryFlow.collect { backStackEntry ->
                val route = backStackEntry.destination.route
                _currentRoute.value = route
            }
        }
    }
}