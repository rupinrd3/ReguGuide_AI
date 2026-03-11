package com.reguchatai.llamaandroid.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.luminance

// Dark Theme Colors
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

// Light Theme Colors 
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71) 
val Pink40 = Color(0xFF7D5260)

// Message Colors
val UserMessageLight = Color(0xFFD1C4E9)  // Slightly darker shade of grayish secondaryContainer
val UserMessageTextLight = Color(0xFF1F1F1F)  // Dark text for contrast
val UserMessageDark = Color(0xFFD1C4E9)  // Darker shade in dark theme
val UserMessageTextDark = Color(0xFF1F1F1F)  // Light text for dark theme
// val UserMessageLight = Color(0xFFB39DDB)
val BotMessageLight = Color(0xFFF5F5F5)
// val UserMessageDark = Color(0xFF1A237E)
val BotMessageDark = Color(0xFF424242)
// val UserMessageLight = Color(0xFFE3F2FD)
// val BotMessageLight = Color(0xFFF5F5F5)
// val UserMessageDark = Color(0xFF1A237E)
// val BotMessageDark = Color(0xFF424242)


// Add this extension function
fun ColorScheme.isLight(): Boolean = this.background.luminance() > 0.5f