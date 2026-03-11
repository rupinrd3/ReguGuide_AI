package com.reguchatai.llamaandroid.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reguchatai.llamaandroid.ui.chat.ChatMessage

// Enum class for report types moved into the same file
enum class ReportType(val displayName: String) {
    OFFENSIVE_CONTENT("Offensive or inappropriate content"),
    HARMFUL_INFORMATION("Harmful or dangerous information"),
    MISINFORMATION("Incorrect or misleading information"),
    PERSONAL_DATA("Contains personal or private data"),
    OTHER("Other issue")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (ReportType, String) -> Unit,
    reportedMessage: ChatMessage?,
    modifier: Modifier = Modifier
) {
    var selectedReportType by remember { mutableStateOf(ReportType.OFFENSIVE_CONTENT) }
    var additionalComments by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 600.dp),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Report Content",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                
                Text(
                    text = "Why are you reporting this content?",
                    style = MaterialTheme.typography.titleMedium
                )
                
                // Report type selection
                Column {
                    ReportType.values().forEach { reportType ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = selectedReportType == reportType,
                                onClick = { selectedReportType = reportType }
                            )
                            Text(
                                text = reportType.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
                
                Divider()
                
                // Reported message preview
                reportedMessage?.let {
                    Column {
                        Text(
                            text = "Content being reported:",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(
                                text = it.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                
                // Additional comments
                OutlinedTextField(
                    value = additionalComments,
                    onValueChange = { additionalComments = it },
                    label = { Text("Additional comments (optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp),
                    minLines = 3
                )
                
                // Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = { 
                            onSubmit(selectedReportType, additionalComments)
                            onDismiss()
                        }
                    ) {
                        Text("Submit Report")
                    }
                }
            }
        }
    }
}