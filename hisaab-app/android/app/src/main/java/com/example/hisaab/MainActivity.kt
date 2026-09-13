package com.example.hisaab

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Palette matching the paper-receipt web design
private val Paper = Color(0xFFF7F3E8)
private val PaperDark = Color(0xFFEFE9D9)
private val PageBg = Color(0xFFDCD5C4)
private val Ink = Color(0xFF232320)
private val InkFaded = Color(0xFF8A8271)
private val Green = Color(0xFF3F6B4F)
private val Red = Color(0xFFA63D2F)
private val Rust = Color(0xFFC4622D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                HisaabScreen(
                    onOpenNotificationSettings = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                )
            }
        }
    }
}

@Composable
fun HisaabScreen(onOpenNotificationSettings: () -> Unit) {
    var budget by remember { mutableStateOf(6000.0) }
    var transactions by remember { mutableStateOf(listOf<ApiClient.Transaction>()) }
    var amountInput by remember { mutableStateOf("") }
    var merchantInput by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf(listOf<String>()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        ApiClient.fetchTransactions(
            onResult = { transactions = it },
            onError = { error = "Couldn't load transactions — is the backend running?" }
        )
    }

    LaunchedEffect(Unit) { refresh() }

    val totalSpent = transactions.sumOf { it.amount }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBg)
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Paper, RoundedCornerShape(2.dp))
                .padding(24.dp)
        ) {
            Text("Hisaab", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink, fontFamily = FontFamily.Serif)
            Text(
                "your UPI, itemised — no faltu allowed",
                fontSize = 12.sp,
                color = InkFaded,
                modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)
            )

            Text("Monthly budget (₹)", fontSize = 11.sp, color = InkFaded)
            OutlinedTextField(
                value = if (budget == 0.0) "" else budget.toString(),
                onValueChange = { budget = it.toDoubleOrNull() ?: 0.0 },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            val pct = if (budget > 0) (totalSpent / budget).coerceIn(0.0, 1.0) else 0.0
            val over = totalSpent > budget
            LinearProgressIndicator(
                progress = pct.toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .height(10.dp),
                color = if (over) Red else Green,
                trackColor = PaperDark
            )
            Text(
                "₹${totalSpent.toInt()} of ₹${budget.toInt()} spent${if (over) " — over budget" else ""}",
                fontSize = 11.sp,
                color = InkFaded
            )

            Divider(modifier = Modifier.padding(vertical = 16.dp), color = InkFaded.copy(alpha = 0.3f))

            Text("Add a spend", fontSize = 11.sp, color = InkFaded)
            Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    placeholder = { Text("₹") },
                    modifier = Modifier.width(90.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = merchantInput,
                    onValueChange = { merchantInput = it },
                    placeholder = { Text("what for?") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: return@Button
                        ApiClient.addTransaction(
                            amount = amt,
                            merchant = merchantInput.ifBlank { "Unlabelled" },
                            onDone = {
                                amountInput = ""
                                merchantInput = ""
                                refresh()
                            },
                            onError = { error = "Couldn't add — check backend connection" }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Ink)
                ) { Text("Add") }
            }

            Divider(modifier = Modifier.padding(vertical = 16.dp), color = InkFaded.copy(alpha = 0.3f))

            Text("Transactions (${transactions.size})", fontSize = 11.sp, color = InkFaded)

            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                items(transactions) { tx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.merchant, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
                            if (tx.category != null) {
                                Text("${tx.category} — ${tx.reason ?: ""}", fontSize = 10.sp, color = InkFaded)
                                val isFaltu = tx.flag == "faltu"
                                Text(
                                    text = if (isFaltu) "FALTU" else "ZAROORI",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFaltu) Red else Green,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .border(1.dp, if (isFaltu) Red else Green, RoundedCornerShape(2.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("₹${tx.amount.toInt()}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
                            TextButton(onClick = { ApiClient.deleteTransaction(tx.id) { refresh() } }) {
                                Text("✕", color = InkFaded)
                            }
                        }
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp), color = Ink, thickness = 2.dp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("₹${totalSpent.toInt()}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Button(
                onClick = {
                    loading = true
                    error = null
                    ApiClient.analyze(
                        budget = budget,
                        onResult = {
                            summary = it.summary
                            suggestions = it.suggestions
                            loading = false
                            refresh() // re-fetch so categories/flags show on each line item
                        },
                        onError = {
                            error = "AI analysis failed — check backend and API key"
                            loading = false
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Rust),
                enabled = !loading
            ) {
                Text(if (loading) "reading your spends..." else "Analyze with AI")
            }

            error?.let {
                Text(it, color = Red, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }

            summary?.let {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .background(PaperDark, RoundedCornerShape(4.dp))
                        .padding(14.dp)
                ) {
                    Text("Statement", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(it, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    suggestions.forEach { s ->
                        Text("— $s", fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = onOpenNotificationSettings,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enable notification access (for auto-tracking)", fontSize = 12.sp)
            }
            Text(
                "Hisaab reads payment notifications from GPay/PhonePe/Paytm to auto-track spends. It never sees PINs or passwords.",
                fontSize = 10.sp,
                color = InkFaded,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
