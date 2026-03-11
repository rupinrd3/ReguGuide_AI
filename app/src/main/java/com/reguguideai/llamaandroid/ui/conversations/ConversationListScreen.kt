package com.reguchatai.llamaandroid.ui.conversations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reguchatai.llamaandroid.data.db.entity.Chat
import com.reguchatai.llamaandroid.ui.components.LlamaTopBar
import com.reguchatai.llamaandroid.ui.components.ErrorView
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationListScreen(
    viewModel: ConversationListViewModel,
    onChatClick: (String) -> Unit,
    onNewChatClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            LlamaTopBar(
                title = "Conversations",
                actions = {
                    IconButton(onClick = onNewChatClick) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New conversation"
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (uiState.error != null) {
                ErrorView(
                    message = uiState.error ?: "",
                    onRetry = { viewModel.loadChats() },
                    onDismiss = { viewModel.clearError() }
                )
            } else {
                ConversationListContent(
                    chats = uiState.chats,
                    onChatClick = onChatClick,
                    onNewChatClick = onNewChatClick,
                    onDeleteClick = { chatId -> showDeleteDialog = chatId }
                )
            }

            // Delete Confirmation Dialog
            showDeleteDialog?.let { chatId ->
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = null },
                    title = { Text("Delete Conversation") },
                    text = { Text("Are you sure you want to delete this conversation?") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteChat(chatId)
                                showDeleteDialog = null
                            }
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = null }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ColorScheme.isLight() = this.background.luminance() > 0.5f

@Composable
private fun ConversationListContent(
    chats: List<Chat>,
    onChatClick: (String) -> Unit,
    onNewChatClick: () -> Unit,
    onDeleteClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        if (chats.isEmpty()) {
            EmptyConversationsMessage(
                onNewChat = onNewChatClick,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = chats,
                    key = { it.id }
                ) { chat ->
                    ConversationItem(
                        chat = chat,
                        onClick = { onChatClick(chat.id) },
                        onDelete = { onDeleteClick(chat.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationItem(
    chat: Chat,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // First row: Query preview from chat.title.
                // chat.title should have been set when the first user message was saved.
                val queryPreview = if (chat.title.isNotEmpty()) {
                    if (chat.title.length > 50)
                        chat.title.take(50) + "..."
                    else
                        chat.title
                } else {
                    "New Chat"
                }
                Text(
                    text = queryPreview,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Second row: Assistant response preview.
                // Show it only if a response has been received—that is, if chat.lastMessage is nonempty
                // and is different from chat.title.
                val responsePreview = if (chat.lastMessage.isNotEmpty() && chat.lastMessage != chat.title) {
                    if (chat.lastMessage.length > 100)
                        chat.lastMessage.take(100) + "..."
                    else
                        chat.lastMessage
                } else {
                    ""  // Leave blank if no assistant response is present.
                }
                Text(
                    text = responsePreview,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.heightIn(min = 24.dp)
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Third row: Timestamp (using the chat timestamp).
                Text(
                    text = formatTimestamp(chat.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete conversation",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}



@Composable 
private fun EmptyConversationsMessage(
    onNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No conversations yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Start a new conversation",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onNewChat,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("New Conversation")
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val date = Date(timestamp)
    
    return when {
        isToday(timestamp) -> timeFormatter.format(date)
        isThisWeek(timestamp) -> dayFormatter.format(date)
        isThisYear(timestamp) -> monthFormatter.format(date)
        else -> fullFormatter.format(date)
    }
}

private fun isToday(timestamp: Long): Boolean {
    val calendar = Calendar.getInstance()
    val todayCalendar = Calendar.getInstance()
    calendar.timeInMillis = timestamp
    
    return calendar.get(Calendar.YEAR) == todayCalendar.get(Calendar.YEAR) &&
           calendar.get(Calendar.DAY_OF_YEAR) == todayCalendar.get(Calendar.DAY_OF_YEAR)
}

private fun isThisWeek(timestamp: Long): Boolean {
    val calendar = Calendar.getInstance()
    val todayCalendar = Calendar.getInstance()
    calendar.timeInMillis = timestamp
    
    return calendar.get(Calendar.YEAR) == todayCalendar.get(Calendar.YEAR) &&
           calendar.get(Calendar.WEEK_OF_YEAR) == todayCalendar.get(Calendar.WEEK_OF_YEAR)
}

private fun isThisYear(timestamp: Long): Boolean {
    val calendar = Calendar.getInstance()
    val todayCalendar = Calendar.getInstance()
    calendar.timeInMillis = timestamp
    
    return calendar.get(Calendar.YEAR) == todayCalendar.get(Calendar.YEAR)
}

private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
private val dayFormatter = SimpleDateFormat("EEE HH:mm", Locale.getDefault())
private val monthFormatter = SimpleDateFormat("MMM d", Locale.getDefault())
private val fullFormatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())