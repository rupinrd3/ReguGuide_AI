package com.reguchatai.llamaandroid.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

@Composable
fun rippleEffect(
    color: Color = MaterialTheme.colorScheme.primary,
    alpha: Float = 0.2f
): Color {
    return remember(color, alpha) {
        color.copy(alpha = alpha).compositeOver(Color.Transparent)
    }
}