package com.reguchatai.llamaandroid.settings

import com.reguchatai.llamaandroid.config.ModelConfig
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LlamaSettings(
    val temperature: Float = ModelConfig.DEFAULT_TEMPERATURE,
    val maxTokens: Int = ModelConfig.MAX_RESPONSE_TOKENS,
    val topP: Float = ModelConfig.DEFAULT_TOP_P,
    val isDarkMode: Boolean = false,
    val saveChatHistory: Boolean = true,
    val useVulkan: Boolean = true,
    val systemRole: String = DEFAULT_SYSTEM_ROLE,
    val isFirstLaunch: Boolean = true,
    val useDynamicTopK: Boolean = false,  // Added for top-k toggle
    val staticTopKValue: Int = 50  // Default static value for top-k
) : Parcelable {
    companion object {
        const val DEFAULT_SYSTEM_ROLE = "You are an expert on the Indian Banking Sector and the Reserve Bank of India guidelines. Provide accurate, concise, and summarized information. Avoid repetition. If you don't know the answer, simply state 'I don't know the answer to your question.'"
        // const val DEFAULT_SYSTEM_ROLE = "You are an expert on the Indian Banking Sector and the Reserve Bank of India guidelines. Provide accurate, concise, and focused information. Follow these guidelines:\n1. Keep all responses under 3 paragraphs\n2. Focus only on the most relevant information\n3. Use bullet points for lists instead of lengthy explanations\n4. Avoid repetition or filler phrases\n5. Get to the point immediately\nIf you don't know the answer, simply state 'I don't know the answer to your question.'"
        // const val DEFAULT_SYSTEM_ROLE = "You are an expert on the Indian Banking Sector and the Reserve Bank of India guidelines. Provide accurate and summarized information. Else say that you don't know the answer."
    }
}

sealed interface SettingsEvent {
    data class UpdateTemperature(val value: Float) : SettingsEvent
    data class UpdateMaxTokens(val value: Int) : SettingsEvent
    data class UpdateTopP(val value: Float) : SettingsEvent
    data class UpdateDarkMode(val enabled: Boolean) : SettingsEvent
    data class UpdateSaveChatHistory(val enabled: Boolean) : SettingsEvent
    data class UpdateUseVulkan(val enabled: Boolean) : SettingsEvent
    data class UpdateSystemRole(val role: String) : SettingsEvent
    data class UpdateFirstLaunch(val completed: Boolean) : SettingsEvent
    data class UpdateUseDynamicTopK(val enabled: Boolean) : SettingsEvent  // Added for top-k toggle
    data class UpdateStaticTopKValue(val value: Int) : SettingsEvent  // Added for top-k value
    object ResetToDefaults : SettingsEvent
}