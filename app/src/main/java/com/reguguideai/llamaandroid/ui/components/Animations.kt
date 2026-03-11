package com.reguchatai.llamaandroid.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text

object AnimationDefaults {
    const val CONTENT_ANIMATION_DURATION = 300
    const val LOADING_ANIMATION_DURATION = 1000
    const val TYPING_ANIMATION_DURATION = 300
}

@Composable
fun LoadingDots(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition()
    val dotScale by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(AnimationDefaults.LOADING_ANIMATION_DURATION),
            repeatMode = RepeatMode.Reverse
        )
    )

    Text(
        text = "...",
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = dotScale)
    )
}

@Composable
fun AnimatedVisibilityFade(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(AnimationDefaults.CONTENT_ANIMATION_DURATION)
        ),
        exit = fadeOut(
            animationSpec = tween(AnimationDefaults.CONTENT_ANIMATION_DURATION)
        ),
        content = content
    )
}

@Composable
fun AnimatedVisibilitySlide(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = tween(AnimationDefaults.CONTENT_ANIMATION_DURATION)
        ) + fadeIn(
            animationSpec = tween(AnimationDefaults.CONTENT_ANIMATION_DURATION)
        ),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(AnimationDefaults.CONTENT_ANIMATION_DURATION)
        ) + fadeOut(
            animationSpec = tween(AnimationDefaults.CONTENT_ANIMATION_DURATION)
        ),
        content = content
    )
}