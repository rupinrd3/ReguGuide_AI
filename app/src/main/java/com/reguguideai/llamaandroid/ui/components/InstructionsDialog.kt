package com.reguchatai.llamaandroid.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstructionsDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "How to Get the Best Responses",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                // Best Practices Section
                SectionTitle(text = "Best Practices")
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("1. Ask General Questions")
                    BulletPoint("Focus on broad topics and conceptual understanding")
                    BulletPoint("Ask about frameworks, principles, and general guidelines")
                    BulletPoint("Request explanations of regulatory approaches and objectives")
                }

                Text("2. Provide Helpful Context")
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BulletPoint("Mention the banking product or service you're interested in")
                    BulletPoint("Clarify if you're looking for basic understanding or compliance aspects")
                    BulletPoint("Specify the area of regulation (e.g., capital adequacy, KYC, payments)")
                }

                Text("3. What Works Best")
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BulletPoint("Asking for explanations and summaries of guidelines")
                    BulletPoint("Requesting high-level overviews of regulatory frameworks")
                    BulletPoint("Questions about general requirements and approaches")
                }

                // Questions Section with selectable text
                SectionTitle(text = "Questions That Work Well")
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SelectableQuestion("✓ Explain RBI's approach to Basel III regulatory framework")
                    SelectableQuestion("✓ What are the key guidelines for digital lending in India?")
                    SelectableQuestion("✓ How does RBI regulate cross-border remittance services?")
                    SelectableQuestion("✓ Summarize RBI's current KYC requirements for banks")
                    SelectableQuestion("✓ What is the purpose of RBI's KYC guidelines?")
                    SelectableQuestion("✓ Explain the key components of Basel III framework in India")
                    SelectableQuestion("✓ How has digital banking evolved under RBI regulations?")
                    SelectableQuestion("✓ What are the main types of banking licenses issued by RBI?")
                    SelectableQuestion("✓ How does RBI regulate payment systems in India?")
                    SelectableQuestion("✓ What are the objectives of RBI's priority sector lending norms?")
                    SelectableQuestion("✓ Explain RBI's liquidity coverage ratio requirements")
                    SelectableQuestion("✓ What is the role of RBI in regulating NBFCs?")
                    SelectableQuestion("✓ How does RBI monitor foreign exchange transactions?")
                    SelectableQuestion("✓ What are the main compliance requirements for UPI services?")
                    SelectableQuestion("✓ Explain RBI's approach to bank branch expansion guidelines")
                    SelectableQuestion("✓ What is RBI's framework for resolution of stressed assets?")
                    SelectableQuestion("✓ How does RBI promote financial inclusion?")
                    SelectableQuestion("✓ What are the key regulations for microfinance institutions?")
                    SelectableQuestion("✓ Explain RBI's guidelines for customer protection in electronic banking")
                    SelectableQuestion("✓ What is RBI's approach to regulating cryptocurrency in India?")
                    SelectableQuestion("✓ How does the Monetary Policy Committee make decisions?")
                    SelectableQuestion("✓ What are the main guidelines for housing finance companies?")
                    SelectableQuestion("✓ Explain the regulatory sandbox approach of RBI")
                    SelectableQuestion("✓ How has RBI's regulatory framework evolved over the past decade?")
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun BulletPoint(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(start = 16.dp)
    ) {
        Text("•")
        Text(text)
    }
}

@Composable
private fun SelectableQuestion(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(start = 8.dp, bottom = 2.dp)
    ) {
        SelectionContainer {
            Text(text)
        }
    }
}