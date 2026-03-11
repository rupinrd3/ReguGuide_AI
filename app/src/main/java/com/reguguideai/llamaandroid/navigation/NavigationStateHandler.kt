package com.reguchatai.llamaandroid.navigation

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.StateFlow

class NavigationStateHandler(
    private val savedStateHandle: SavedStateHandle
) {
    companion object {
        private const val KEY_NAVIGATION_STATE = "navigation_state"
        private const val KEY_CURRENT_CONVERSATION = "current_conversation"
    }

    val currentNavigationState: NavigationState?
        get() = savedStateHandle.get<NavigationState>(KEY_NAVIGATION_STATE)

    val currentConversationId: StateFlow<String?> =
        savedStateHandle.getStateFlow<String?>(KEY_CURRENT_CONVERSATION, null)

    fun saveNavigationState(state: NavigationState) {
        savedStateHandle[KEY_NAVIGATION_STATE] = state
    }

    fun saveConversationId(conversationId: String?) {
        savedStateHandle[KEY_CURRENT_CONVERSATION] = conversationId
    }

    fun clearNavigationState() {
        savedStateHandle.remove<NavigationState>(KEY_NAVIGATION_STATE)
        savedStateHandle.remove<String>(KEY_CURRENT_CONVERSATION)
    }

    fun getSavedNavigationState(): NavigationState? {
        return savedStateHandle.get<NavigationState>(KEY_NAVIGATION_STATE)
    }
}