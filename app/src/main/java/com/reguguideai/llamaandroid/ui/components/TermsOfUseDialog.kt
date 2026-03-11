package com.reguchatai.llamaandroid.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.ExperimentalMaterial3Api

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsOfUseDialog(
    onDismiss: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showAcceptButtons: Boolean = true
) {
    Dialog(
        onDismissRequest = { onDismiss(false) },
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
                    text = "Terms of Use",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                
                Text(
                    text = "Effective Date: 25th February 2025",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Welcome to ReguGuide AI app! This app is a free, research-based chatbot focused on Indian banking and RBI regulations. By using this app, you agree to these Terms of Use.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Section(
                    title = "1. About This App",
                    items = listOf(
                        "The ReguGuide AI app is a free AI chatbot designed for research and educational purposes related to Indian banking regulations.",
                        "It runs locally on your device, ensuring that your conversations are not sent to external servers.",
                        "The chatbot is powered by a Llama 3.2 model developed by Meta Platforms, Inc., and fine-tuned by Rupin Desai using publicly available documents from RBI and other sources.",
                        "Some training data includes Large Language Models (LLM) generated responses."
                    )
                )

                Section(
                    title = "2. License and Attribution",
                    items = listOf(
                        "The chatbot is built with Llama, an AI model by Meta.",
                        "Llama 3.2 is licensed under the Llama 3.2 Community License and is copyrighted by Meta Platforms, Inc.",
                        "This app follows all required license conditions set by Meta."
                    )
                )

                Section(
                    title = "3. Permitted Use",
                    subtitle = "This app is free to use for research purposes only. You cannot:",
                    items = listOf(
                        "Use it for commercial purposes.",
                        "Use it for harmful, illegal, or misleading activities.",
                        "Modify or redistribute the chatbot without permission."
                    )
                )

                Section(
                    title = "4. Disclaimer & Liability Waiver",
                    items = listOf(
                        "This chatbot is an AI-based system, and its responses may not always be accurate, complete, or up-to-date. It may occasionally generate responses that are inconsistent, illogical, or factually incorrect (referred to as \"hallucinations\").",
                        "It does not provide financial, legal, or regulatory advice.",
                        "Users should always verify banking and financial information from official sources like RBI, banks, or financial professionals before making any decisions.",
                        "The app owner, developers, and Meta are not liable for any losses, damages, or decisions made based on the chatbot's responses."
                    )
                )

                Section(
                    title = "5. Changes to Terms",
                    items = listOf(
                        "We may update these terms from time to time. Any updates will be displayed in the app."
                    )
                )

                Section(
                    title = "6. Content Reporting",
                    items = listOf(
                        "This app allows you to report potentially problematic content generated by the AI.",
                        "You can report offensive, harmful, misleading, or inappropriate content through the Report option in the menu.",
                        "Your feedback helps us identify and address potential issues with the AI's responses."
                    )
                )

                Text(
                    text = "By using this app, you agree to these terms. If you do not agree, please stop using the app.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                if (showAcceptButtons) {
                    // Only show Accept/Decline buttons when specified
                    Row(
                        modifier = Modifier.align(androidx.compose.ui.Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = { onDismiss(false) }) {
                            Text("Decline")
                        }
                        TextButton(onClick = { onDismiss(true) }) {
                            Text("Accept")
                        }
                    }
                } else {
                    // In Chat screen, only show Close button
                    Row(
                        modifier = Modifier.align(androidx.compose.ui.Alignment.End),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = { onDismiss(false) }) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    items: List<String>,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        
        items.forEach { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp)
            ) {
                Text("•")
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}