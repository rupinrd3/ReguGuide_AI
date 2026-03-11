package com.reguchatai.llamaandroid.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatConfig(
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val maxTokens: Int = 2048,
    val repetitionPenalty: Float = 1.1f,
    val presencePenalty: Float = 0.0f,
    val frequencyPenalty: Float = 0.0f,
    val stopSequences: List<String> = emptyList()
) {
    fun validate(): ChatConfig = copy(
        temperature = temperature.coerceIn(0f, 1f),
        topP = topP.coerceIn(0f, 1f),
        maxTokens = maxTokens.coerceIn(1, 4096),
        repetitionPenalty = repetitionPenalty.coerceIn(1f, 2f),
        presencePenalty = presencePenalty.coerceIn(-2f, 2f),
        frequencyPenalty = frequencyPenalty.coerceIn(-2f, 2f)
    )
}