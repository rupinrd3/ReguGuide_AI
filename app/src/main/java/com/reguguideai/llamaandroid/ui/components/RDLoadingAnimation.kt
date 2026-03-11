package com.reguchatai.llamaandroid.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue

@Composable
fun RDLoadingAnimation(
    modifier: Modifier = Modifier
) {
    val navyBlue = Color(0xFF00008B)
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        repeat(3) { index ->
            val infiniteTransition = rememberInfiniteTransition(label = "ripple")
            val rippleDelay = index * 500
            
            val scale by infiniteTransition.animateFloat(
                initialValue = 0.8f,
                targetValue = 2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 2000,
                        delayMillis = rippleDelay,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "scale"
            )
            
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.7f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 2000,
                        delayMillis = rippleDelay,
                        easing = LinearEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ),
                label = "alpha"
            )
            
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .scale(scale)
                    .alpha(alpha)
                    .background(
                        color = navyBlue.copy(alpha = 0.3f),
                        shape = CircleShape
                    )
            )
        }
        
        Text(
            text = "RD",
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = navyBlue,
            modifier = Modifier.alpha(1f)
        )
    }
}