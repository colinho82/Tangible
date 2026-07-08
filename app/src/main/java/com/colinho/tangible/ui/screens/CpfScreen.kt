package com.colinho.tangible.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colinho.tangible.ui.money
import com.colinho.tangible.ui.parseMoney
import com.colinho.tangible.ui.theme.JadeDeep
import com.colinho.tangible.ui.theme.Paper

private data class CpfAcct(
    val code: String,
    val label: String,
    val locked: Boolean,
    val pillBg: Color,
    val pillFg: Color
)

private val cpfAccounts = listOf(
    CpfAcct("OA", "Ordinary Account · liquid", false, Color(0xFFDCEBE5), Color(0xFF2F6F5E)),
    CpfAcct("SA", "Special Account · locked", true, Color(0xFFF2E7CF), Color(0xFFB6883E)),
    CpfAcct("MA", "MediSave · locked", true, Color(0xFFF1DDD6), Color(0xFFB1543B))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CpfScreen(
    initial: Map<String, Double>,
    onBack: () -> Unit,
    onSave: (Map<String, Double?>) -> Unit
) {
    var oa by remember { mutableStateOf(initial["OA"]?.let { money(it) } ?: "") }
    var sa by remember { mutableStateOf(initial["SA"]?.let { money(it) } ?: "") }
    var ma by remember { mutableStateOf(initial["MA"]?.let { money(it) } ?: "") }
    val isEdit = initial.isNotEmpty()

    fun amt(s: String): Double = parseMoney(s)
    val total = amt(oa) + amt(sa) + amt(ma)
    val locked = amt(sa) + amt(ma)
    val canSave = total > 0 || isEdit  // editing allows clearing all to delete

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit CPF" else "Add CPF", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper)
            )
        }
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF2E7CF), RoundedCornerShape(11.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "Enter the balances you have. All three accounts save together — leave any blank to skip it.",
                    fontSize = 12.5.sp, color = Color(0xFF7A5D24)
                )
            }
            Spacer(Modifier.height(16.dp))

            CpfRow(cpfAccounts[0], oa) { oa = it }
            CpfRow(cpfAccounts[1], sa) { sa = it }
            CpfRow(cpfAccounts[2], ma) { ma = it }

            if (total > 0) {
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(JadeDeep, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text("CPF TOTAL", color = Paper.copy(alpha = 0.78f), fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Text(money(total), color = Paper, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column {
                            Text("LIQUID (OA)", color = Paper.copy(alpha = 0.75f), fontSize = 10.sp)
                            Text(money(amt(oa)), color = Paper, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column {
                            Text("LOCKED (SA+MA)", color = Paper.copy(alpha = 0.75f), fontSize = 10.sp)
                            Text(money(locked), color = Paper, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(
                        mapOf(
                            "OA" to oa.takeIf { it.isNotBlank() }?.let { amt(it) },
                            "SA" to sa.takeIf { it.isNotBlank() }?.let { amt(it) },
                            "MA" to ma.takeIf { it.isNotBlank() }?.let { amt(it) }
                        )
                    )
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = JadeDeep, contentColor = Paper),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (isEdit) "Update CPF" else "Save CPF", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CpfRow(acct: CpfAcct, value: String, onChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(54.dp)
                .background(acct.pillBg, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(acct.code, color = acct.pillFg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Spacer(Modifier.size(12.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(acct.label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f)
        )
    }
}
