package com.reguchatai.llamaandroid.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reguchatai.llamaandroid.config.ModelConfig
import com.reguchatai.llamaandroid.ui.components.LlamaTopBar
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selectableGroup

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            LlamaTopBar(
                title = "Settings",
                onBackPressed = onBackPressed,
                actions = {
                    IconButton(onClick = { showResetDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = "Reset Settings"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // App Settings Section - Moved to the top
            AppSettingsSection(
                settings = settings,
                onSettingChanged = viewModel::handleEvent
            )
            
            Divider(modifier = Modifier.padding(vertical = 16.dp))
            
            // Model Settings Section - Now appears after App Settings
            ModelSettingsSection(
                settings = settings,
                onSettingChanged = viewModel::handleEvent
            )

            Divider(modifier = Modifier.padding(vertical = 16.dp))

            PerformanceSettingsSection(
                settings = settings,
                onSettingChanged = viewModel::handleEvent
            )
        }
        
        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = { Text("Reset Settings") },
                text = { Text("This will reset all settings to their default values. Continue?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.handleEvent(SettingsEvent.ResetToDefaults)
                            showResetDialog = false
                        }
                    ) {
                        Text("Reset")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun AppSettingsSection(
    settings: LlamaSettings,
    onSettingChanged: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = "App Settings",
            style = MaterialTheme.typography.titleMedium
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        SwitchSetting(
            title = "Dark Mode",
            subtitle = "Use dark theme",
            checked = settings.isDarkMode,
            onCheckedChange = { onSettingChanged(SettingsEvent.UpdateDarkMode(it)) }
        )
        
        // SwitchSetting(
        //     title = "Save Chat History",
        //     subtitle = "Store conversations locally",
        //     checked = settings.saveChatHistory,
        //     onCheckedChange = { onSettingChanged(SettingsEvent.UpdateSaveChatHistory(it)) }
        // )
    }
}

@Composable
private fun ModelSettingsSection(
    settings: LlamaSettings,
    onSettingChanged: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = "Model Settings",
            style = MaterialTheme.typography.titleMedium
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // System Role Input
        var systemRoleText by remember { mutableStateOf(settings.systemRole) }

        OutlinedTextField(
            value = systemRoleText,
            onValueChange = { newValue ->
                systemRoleText = newValue
                onSettingChanged(SettingsEvent.UpdateSystemRole(newValue))
            },
            label = { Text("System Role") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            shape = RoundedCornerShape(8.dp),
            minLines = 3,
            maxLines = 5
        )

        Spacer(modifier = Modifier.height(16.dp))
        
        // Temperature Slider
        SliderSetting(
            title = "Temperature",
            subtitle = "Controls randomness in responses",
            value = settings.temperature,
            onValueChange = { onSettingChanged(SettingsEvent.UpdateTemperature(it)) },
            valueRange = 0f..1f,
            steps = 20,
            valueDisplay = { "${(it * 100).toInt()}%" }
        )
        
        // Max Tokens Slider
        SliderSetting(
            title = "Max Response Length",
            subtitle = "Maximum number of tokens in response",
            value = settings.maxTokens.toFloat(),
            onValueChange = { onSettingChanged(SettingsEvent.UpdateMaxTokens(it.toInt())) },
            valueRange = ModelConfig.MIN_RESPONSE_TOKENS.toFloat()..ModelConfig.MAX_RESPONSE_TOKENS.toFloat(),
            steps = 50,
            valueDisplay = { "${it.toInt()} tokens" }
        )

        // Top P Slider
        SliderSetting(
            title = "Top P",
            subtitle = "Controls diversity in responses",
            value = settings.topP,
            onValueChange = { onSettingChanged(SettingsEvent.UpdateTopP(it)) },
            valueRange = 0f..1f,
            steps = 20,
            valueDisplay = { "${(it * 100).toInt()}%" }
        )

        // Add Top-K Radio Buttons
        Text(
            text = "Top-K Sampling Mode",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Controls token selection strategy",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { selectableGroup() }
            ) {
                RadioButton(
                    selected = settings.useDynamicTopK,
                    onClick = { onSettingChanged(SettingsEvent.UpdateUseDynamicTopK(true)) }
                )
                Text(
                    text = "Dynamic Top-K (Adjusts with temperature)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { selectableGroup() }
            ) {
                RadioButton(
                    selected = !settings.useDynamicTopK,
                    onClick = { onSettingChanged(SettingsEvent.UpdateUseDynamicTopK(false)) }
                )
                Text(
                    text = "Static Top-K (Value: 45)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PerformanceSettingsSection(
    settings: LlamaSettings,
    onSettingChanged: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    // Column(modifier = modifier.padding(16.dp)) {
    //     Text(
    //         text = "Performance Settings",
    //         style = MaterialTheme.typography.titleMedium
    //     )
        
    //     Spacer(modifier = Modifier.height(16.dp))
        
    //     SwitchSetting(
    //         title = "Use Vulkan",
    //         subtitle = "Enable GPU acceleration (requires restart)",
    //         checked = settings.useVulkan,
    //         onCheckedChange = { onSettingChanged(SettingsEvent.UpdateUseVulkan(it)) }
    //     )
    // }
}

@Composable
private fun SliderSetting(
    title: String,
    subtitle: String? = null,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueDisplay: (Float) -> String = { String.format("%.2f", it) },
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = "$title: ${valueDisplay(value)}",
            style = MaterialTheme.typography.bodyLarge
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}