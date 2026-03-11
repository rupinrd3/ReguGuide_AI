package com.reguchatai.llamaandroid.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Welcome to ReguGuide AI - Your RBI Guidelines Assistant",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Your AI companion for navigating RBI regulatory guidelines and policies.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "⚠️ OFFICIAL DISCLAIMER",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "This app is NOT affiliated with or endorsed by the Reserve Bank of India (RBI) or any government entity. It is an independent educational tool that provides information about banking regulations.",
                    fontWeight = FontWeight.Medium
                )
            }
        }        

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "This app helps you:",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("• Find specific RBI guidelines on any banking topic")
                Text("• Understand regulatory requirements for banking processes")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "How to Get the Best Results:",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("1. Be specific in your queries about RBI guidelines")
                Text("2. Mention the banking area or department you're inquiring about")
                Text("3. Avoid using Abbreviations")
                Text("4. Include relevant context like product type or process")
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Sample Questions:",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("• What are the RBI guidelines for Know Your Customer (KYC) verification?")
                Text("• What regulatory requirements should I consider when setting up a new mobile banking service?")
                Text("• Show me RBI guidelines related to credit card issuance")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onGetStarted,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Get Started")
        }
    }
}