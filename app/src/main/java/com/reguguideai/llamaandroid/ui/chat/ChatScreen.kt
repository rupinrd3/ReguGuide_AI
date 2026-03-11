    package com.reguchatai.llamaandroid.ui.chat

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue    
import com.reguchatai.llamaandroid.ui.components.*
import com.reguchatai.llamaandroid.llm.model.ModelState
import com.reguchatai.llamaandroid.ui.theme.LlamaAndroidTheme
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.material.icons.filled.Help
import com.reguchatai.llamaandroid.ui.components.InstructionsDialog
import androidx.compose.foundation.layout.heightIn
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.ui.theme.UserMessageLight
import com.reguchatai.llamaandroid.ui.theme.UserMessageDark
import com.reguchatai.llamaandroid.ui.theme.UserMessageTextLight
import com.reguchatai.llamaandroid.ui.theme.UserMessageTextDark
import com.reguchatai.llamaandroid.ui.theme.isLight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Delete
import com.reguchatai.llamaandroid.ui.components.MarkdownText
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.imePadding




private object AnimationDefaults {
    const val TYPING_ANIMATION_DURATION = 600
    const val MESSAGE_ANIMATION_DURATION = 300
    const val FADE_IN_DURATION = 150
    const val FADE_OUT_DURATION = 150
    const val EXPAND_DURATION = 300
    const val SLIDE_DURATION = 300
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onBackPressed: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    var showInstructionsDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var selectedMessageForReport: ChatMessage? by remember { mutableStateOf(null) }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            LlamaTopBar(
                title = "Chat",
                onBackPressed = onBackPressed,
                actions = {
                    AnimatedVisibility(
                        visible = uiState.isGenerating && ModelConfig.SHOW_TOKEN_GENERATION_SPEED,
                        enter = fadeIn(animationSpec = tween(AnimationDefaults.FADE_IN_DURATION)) + 
                               expandHorizontally(animationSpec = tween(AnimationDefaults.EXPAND_DURATION)),
                        exit = fadeOut(animationSpec = tween(AnimationDefaults.FADE_OUT_DURATION)) + 
                               shrinkHorizontally(animationSpec = tween(AnimationDefaults.EXPAND_DURATION))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = "Generation speed",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${String.format("%.1f", uiState.generationSpeed.coerceAtLeast(0f))} t/s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            
                            IconButton(
                                onClick = { viewModel.stopGeneration() },
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.error
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "Stop generation",
                                        modifier = Modifier
                                            .size(24.dp)
                                            .padding(4.dp),
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }

                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options"
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Clear Chat") },
                            leadingIcon = {
                                Icon(Icons.Default.Delete, contentDescription = null)
                            },
                            onClick = {
                                viewModel.clearCurrentChat()
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Instructions") },
                            leadingIcon = {
                                Icon(Icons.Default.Help, contentDescription = null)
                            },
                            onClick = {
                                showInstructionsDialog = true
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Terms of Use") },
                            leadingIcon = {
                                Icon(Icons.Default.Description, contentDescription = null)
                            },
                            onClick = {
                                showTermsDialog = true
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Report Content") },
                            leadingIcon = {
                                Icon(Icons.Default.Flag, contentDescription = null)
                            },
                            onClick = {
                                // Select the last non-user message before showing dialog
                                selectedMessageForReport = uiState.messages
                                    .filterNot { it.isUser }
                                    .maxByOrNull { it.timestamp }
                                showReportDialog = true
                                showMenu = false
                            }
                        )
                    }
                }
            )
        },
        modifier = Modifier.windowInsetsPadding(
            WindowInsets.ime.only(WindowInsetsSides.Bottom)
        )
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        ) {
            when {
                uiState.downloadProgress != null -> {   
                    DownloadProgressBar(
                        progress = uiState.downloadProgress!!.progress,
                        bytesDownloaded = uiState.downloadProgress!!.bytesDownloaded,
                        totalBytes = uiState.downloadProgress!!.totalBytes,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.error != null -> {
                    ErrorView(
                        message = uiState.error ?: "",
                        onRetry = { viewModel.retryModelInitialization() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.modelState == ModelState.NotInstalled -> {
                    LoadingIndicator(
                        message = "Preparing model...",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ChatContent(
                            uiState = uiState,
                            onMessageSent = { message ->
                                if (message.isNotBlank()) {
                                    viewModel.onInputTextChanged("")  // Clear input immediately
                                    viewModel.onMessageSent(message)
                                    keyboardController?.hide()
                                }
                            },
                            onInputChanged = viewModel::onInputTextChanged,
                            listState = listState,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (uiState.isProcessing && !uiState.isGenerating) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                            )
                        }
                        if (showInstructionsDialog) {
                            InstructionsDialog(
                                onDismiss = { showInstructionsDialog = false }
                            )
                        }
                        if (showTermsDialog) {
                            TermsOfUseDialog(
                                onDismiss = { showTermsDialog = false },  // Note the comma here
                                showAcceptButtons = false
                            )
                        }
                        if (showReportDialog) {
                            ReportDialog(
                                onDismiss = { showReportDialog = false },
                                onSubmit = { reportType, comments ->
                                    viewModel.submitReport(reportType, comments, selectedMessageForReport)
                                },
                                reportedMessage = selectedMessageForReport
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatContent(
    uiState: ChatUiState,
    onMessageSent: (String) -> Unit,
    onInputChanged: (String) -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    // Automatically scroll to bottom whenever messages list changes
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    // Use a Box with windowInsetsPadding to handle the keyboard insets
    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.ime)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp),
                    reverseLayout = false,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(
                        items = uiState.messages.sortedBy { 
                            it.timestamp * 10 + (if (it.isUser) 0 else 1)
                        },
                        key = { it.id }
                    ) { message ->
                        AnimatedMessageEntry(message)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            ChatInputField(
                value = uiState.inputText,
                onValueChange = onInputChanged,
                onSendClick = { onMessageSent(uiState.inputText) },
                enabled = !uiState.isProcessing && !uiState.isGenerating,
                focusRequester = focusRequester,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


@Composable
private fun ChatInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onSendClick: () -> Unit,
    enabled: Boolean,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    // Remove imePadding from here too
    Surface(
        modifier = modifier,
        tonalElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    ),
                enabled = enabled,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                placeholder = {
                    Text(
                        text = if (enabled) "Type a message..." else "Generating response...",
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                shape = RoundedCornerShape(24.dp),
                maxLines = 5
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Button(
                onClick = onSendClick,
                enabled = enabled && value.isNotBlank(),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send message"
                )
            }
        }
    }
}

@Composable
private fun AnimatedMessageEntry(
    message: ChatMessage,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(
            animationSpec = tween(AnimationDefaults.MESSAGE_ANIMATION_DURATION)
        ) + expandVertically(
            animationSpec = tween(AnimationDefaults.MESSAGE_ANIMATION_DURATION),
            expandFrom = Alignment.Top
        ),
        modifier = modifier
    ) {
        ChatMessageItem(message)
    }
}

@Composable
private fun ChatMessageItem(
    message: ChatMessage,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (message.isUser)
            Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (message.isUser) {
                if (MaterialTheme.colorScheme.isLight()) UserMessageLight else UserMessageDark
            } else MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.widthIn(max = 340.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                MarkdownText(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (message.isUser) {
                        if (MaterialTheme.colorScheme.isLight()) UserMessageTextLight else UserMessageTextDark
                    } else MaterialTheme.colorScheme.onSecondaryContainer
                )

                if (message.isGenerating) {
                    TypingIndicator(
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else {
                    Text(
                        text = formatTimestamp(message.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (message.isUser) {
                            if (MaterialTheme.colorScheme.isLight()) UserMessageTextLight.copy(alpha = 0.7f) 
                            else UserMessageTextDark.copy(alpha = 0.7f)
                        } else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingIndicator(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        repeat(3) { index ->
            val infiniteTransition = rememberInfiniteTransition()
            val scale by infiniteTransition.animateFloat(
                initialValue = 0.8f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = AnimationDefaults.TYPING_ANIMATION_DURATION,
                        delayMillis = index * 100,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                )
            )

            Surface(
                modifier = Modifier
                    .size(8.dp)
                    .scale(scale),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
            ) {}
        }
    }
}

@Composable
private fun DownloadProgressBar(
    progress: DownloadProgress,
    modifier: Modifier = Modifier
) {
    val safeProgress = progress
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(progress = safeProgress.progress)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Downloading model...",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${formatBytes(safeProgress.bytesDownloaded)} / ${formatBytes(safeProgress.totalBytes)}",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    return formatter.format(timestamp)
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
        else -> "${bytes / (1024 * 1024 * 1024)} GB"
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatScreenPreview() {
    val previewMessages = listOf(
        ChatMessage(
            id = "1",
            text = "Hello! How can I help you?",
            isUser = false,
            timestamp = System.currentTimeMillis() - 5000
        ),
        ChatMessage(
            id = "2",
            text = "Can you explain how this works?",
            isUser = true,
            timestamp = System.currentTimeMillis()
        )
    )

    LlamaAndroidTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            ChatContent(
                uiState = ChatUiState(
                    messages = previewMessages,
                    inputText = "",
                    isProcessing = false,
                    modelState = ModelState.Ready("preview_path"),
                    isModelInitialized = true
                ),
                onMessageSent = {},
                onInputChanged = {},
                listState = rememberLazyListState()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatMessagePreview() {
    LlamaAndroidTheme {
        Surface(
            color = MaterialTheme.colorScheme.background
        ) {
            ChatMessageItem(
                message = ChatMessage(
                    id = "preview",
                    text = "This is a preview message that might be a bit longer to see how it wraps.",
                    isUser = true,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DownloadProgressPreview() {
    LlamaAndroidTheme {
        Surface(
            color = MaterialTheme.colorScheme.background
        ) {
            DownloadProgressBar(
                progress = DownloadProgress(
                    progress = 0.65f,
                    bytesDownloaded = 650_000_000,
                    totalBytes = 1_000_000_000
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TypingIndicatorPreview() {
    LlamaAndroidTheme {
        Surface(
            color = MaterialTheme.colorScheme.background
        ) {
            TypingIndicator()
        }
    }
}

// @Composable
// private fun TokenSpeedIndicator(
//     speed: Float,
//     modifier: Modifier = Modifier
// ) {
//     Surface(
//         color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
//         shape = RoundedCornerShape(8.dp),
//         modifier = modifier.padding(8.dp)
//     ) {
//         Row(
//             modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
//             verticalAlignment = Alignment.CenterVertically,
//             horizontalArrangement = Arrangement.spacedBy(4.dp)
//         ) {
//             Icon(
//                 imageVector = Icons.Default.Speed,
//                 contentDescription = "Generation speed",
//                 tint = MaterialTheme.colorScheme.onPrimaryContainer,
//                 modifier = Modifier.size(16.dp)
//             )
//             Text(
//                 text = "${String.format("%.1f", speed)} tokens/s",
//                 style = MaterialTheme.typography.bodyMedium,
//                 color = MaterialTheme.colorScheme.onPrimaryContainer,
//                 fontWeight = FontWeight.Bold
//             )
//         }
//     }
// }