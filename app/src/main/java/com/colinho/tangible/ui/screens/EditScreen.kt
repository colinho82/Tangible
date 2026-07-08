package com.colinho.tangible.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colinho.tangible.data.Category
import com.colinho.tangible.data.Record
import com.colinho.tangible.ui.money
import com.colinho.tangible.ui.parseMoney
import com.colinho.tangible.ui.theme.Clay
import com.colinho.tangible.ui.theme.Jade
import com.colinho.tangible.ui.theme.JadeDeep
import com.colinho.tangible.ui.theme.Line
import com.colinho.tangible.ui.theme.Paper
import com.colinho.tangible.ui.theme.Slate

private val invTypes = listOf("SSB", "Stock / ETF", "Unit trust", "Gold")
private val cashTypes = listOf("Savings", "Current", "Fixed deposit", "SRS cash", "Cash on hand")
private val insTypes = listOf("Endowment", "Whole life", "ILP", "Term", "Health/Shield")
private val propTypes = listOf("Residential", "Investment", "Overseas")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    existing: Record?,
    startCategory: Category,
    netWorth: Double,
    onBack: () -> Unit,
    onSave: (Record) -> Unit,
    onDelete: (Record) -> Unit,
    onCpfSelected: () -> Unit
) {
    var category by remember { mutableStateOf(existing?.category ?: startCategory) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var value by remember { mutableStateOf(existing?.value?.takeIf { it > 0 }?.let { money(it) } ?: "") }
    var subType by remember { mutableStateOf(existing?.subType ?: defaultSubType(category)) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var accountNo by remember { mutableStateOf(existing?.accountNo ?: "") }
    var holder by remember { mutableStateOf(existing?.holder ?: "") }
    var shares by remember { mutableStateOf(existing?.shares?.let { trimNum(it) } ?: "") }
    var invested by remember { mutableStateOf(existing?.investedCost?.let { money(it) } ?: "") }
    var cashValue by remember { mutableStateOf(existing?.cashValue?.let { money(it) } ?: "") }
    var sumAssured by remember { mutableStateOf(existing?.sumAssured?.let { money(it) } ?: "") }
    var premium by remember { mutableStateOf(existing?.premium ?: "") }
    var mortgage by remember { mutableStateOf(existing?.mortgage?.let { money(it) } ?: "") }

    val isEdit = existing != null

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit record" else "Add record", fontWeight = FontWeight.SemiBold) },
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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            FieldLabel("Category")
            ChipRow(
                options = Category.entries.map { it.label },
                selectedIndex = Category.entries.indexOf(category),
                onSelect = { idx ->
                    val picked = Category.entries[idx]
                    if (picked == Category.CPF) {
                        onCpfSelected()
                    } else {
                        category = picked
                        subType = defaultSubType(category)
                    }
                }
            )

            when (category) {
                Category.CASH -> {
                    TypeChips(cashTypes, subType) { subType = it }
                    Labeled("Account name", name) { name = it }
                    MoneyField("Amount (SGD)", value) { value = it }
                    Labeled("Account no. (optional)", accountNo) { accountNo = it }
                    Labeled("Holder (optional)", holder) { holder = it }
                }

                Category.CPF -> {
                    // CPF is handled by the dedicated CpfScreen; this branch is unreachable
                    // but kept so the `when` stays exhaustive.
                    Note("Opening CPF screen…")
                }

                Category.INVESTMENT -> {
                    TypeChips(invTypes, subType) { subType = it }
                    Labeled(if (subType == "SSB") "Bond ID" else "Name / counter", name) { name = it }

                    if (subType == "Stock / ETF") {
                        Labeled("No. of shares", shares, KeyboardType.Decimal) { shares = it }
                        ValueCalculator(shares = shares) { computed -> value = money(computed) }
                    }
                    MoneyField("Current value (SGD)", value) { value = it }

                    if (subType == "Stock / ETF") {
                        CostCalculator(shares = shares) { computed -> invested = money(computed) }
                    }
                    MoneyField("Invested / cost (optional)", invested) { invested = it }
                    Labeled("Account / broker (optional)", accountNo) { accountNo = it }
                    Labeled("Note (optional)", note) { note = it }
                }

                Category.INSURANCE -> {
                    Note("Only cash / surrender value counts toward net worth. Sum assured is protection, not added.")
                    TypeChips(insTypes, subType) { subType = it }
                    Labeled("Policy name", name) { name = it }
                    MoneyField("Cash / surrender value (SGD)", cashValue) { cashValue = it }
                    MoneyField("Sum assured (protection)", sumAssured) { sumAssured = it }
                    Labeled("Premium (e.g. 3021.95 Annually)", premium) { premium = it }
                    Labeled("Policy no. (optional)", accountNo) { accountNo = it }
                }

                Category.PROPERTY -> {
                    Note("Net equity = valuation − outstanding mortgage. Add one record per property.")
                    TypeChips(propTypes, subType) { subType = it }
                    Labeled("Property name", name) { name = it }
                    MoneyField("Valuation (est SGD)", value) { value = it }
                    MoneyField("Outstanding mortgage (0 if paid)", mortgage) { mortgage = it }
                    val equity = parseMoney(value) - parseMoney(mortgage)
                    Text("Net equity: ${money(equity)}", color = Jade, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
                    Labeled("Holder (optional)", holder) { holder = it }
                }
            }

            Spacer(Modifier.height(12.dp))
            val canSave = when (category) {
                Category.CPF -> parseMoney(value) > 0
                Category.INSURANCE -> name.isNotBlank()
                else -> name.isNotBlank()
            }
            Button(
                onClick = {
                    val finalName = if (category == Category.CPF && name.isBlank())
                        "CPF ${subType.ifEmpty { "OA" }}" else name
                    onSave(
                        buildRecord(
                            existing, category, finalName, value, subType.ifEmpty { defaultSubType(category) },
                            note, accountNo, holder,
                            shares, invested, cashValue, sumAssured, premium, mortgage
                        )
                    )
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = JadeDeep, contentColor = Paper),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (isEdit) "Update record" else "Save record", fontWeight = FontWeight.Bold)
            }

            if (isEdit) {
                TextButton(
                    onClick = { onDelete(existing!!) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = Clay)
                    Spacer(Modifier.width(6.dp))
                    Text("Delete this record", color = Clay)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun defaultSubType(c: Category): String = when (c) {
    Category.CASH -> "Savings"
    Category.CPF -> "OA"
    Category.INVESTMENT -> "Stock / ETF"
    Category.INSURANCE -> "Endowment"
    Category.PROPERTY -> "Residential"
}

private fun trimNum(d: Double): String =
    if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()

private fun buildRecord(
    existing: Record?,
    category: Category, name: String, value: String, subType: String, note: String,
    accountNo: String, holder: String, shares: String, invested: String,
    cashValue: String, sumAssured: String, premium: String, mortgage: String
): Record {
    val base = existing ?: Record(category = category, name = name)
    return base.copy(
        category = category,
        name = name.trim(),
        value = parseMoney(value),
        subType = subType,
        note = note.trim(),
        accountNo = accountNo.trim(),
        holder = holder.trim(),
        shares = shares.replace(",", "").toDoubleOrNull(),
        investedCost = parseMoney(invested).takeIf { it > 0 },
        cashValue = parseMoney(cashValue).takeIf { category == Category.INSURANCE },
        sumAssured = parseMoney(sumAssured).takeIf { it > 0 },
        premium = premium.trim(),
        mortgage = parseMoney(mortgage).takeIf { category == Category.PROPERTY }
    )
}

@Composable
private fun FieldLabel(text: String) {
    Text(text.uppercase(), color = Slate, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
private fun Labeled(label: String, value: String, keyboard: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}

@Composable
private fun MoneyField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}

@Composable
private fun Note(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(androidx.compose.ui.graphics.Color(0xFFF2E7CF), RoundedCornerShape(11.dp))
            .padding(12.dp)
    ) {
        Text(text, fontSize = 12.sp, color = androidx.compose.ui.graphics.Color(0xFF7A5D24))
    }
}

@Composable
private fun TypeChips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    FieldLabel("Type")
    ChipRow(options, options.indexOf(selected).coerceAtLeast(0)) { onSelect(options[it]) }
}

@Composable
private fun ChipRow(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val scroll = rememberScrollState()
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selectedIndex
            Box(
                Modifier
                    .background(if (on) Jade else androidx.compose.ui.graphics.Color(0xFFFBF9F3), RoundedCornerShape(11.dp))
                    .border(1.dp, if (on) Jade else Line, RoundedCornerShape(11.dp))
                    .clickable { onSelect(i) }
                    .padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Text(label, color = if (on) Paper else Slate, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CalcBox(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(androidx.compose.ui.graphics.Color(0xFFEEF4F1), RoundedCornerShape(14.dp))
            .border(1.dp, androidx.compose.ui.graphics.Color(0xFFCFE0D8), RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(title.uppercase(), color = Jade, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun CurrencyToggle(usd: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Color(0xFFDDE9E3), RoundedCornerShape(10.dp))
            .padding(3.dp)
    ) {
        listOf("SGD" to false, "USD" to true).forEach { (lbl, isUsd) ->
            val on = usd == isUsd
            Box(
                Modifier
                    .weight(1f)
                    .background(if (on) Paper else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(8.dp))
                    .clickable { onChange(isUsd) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(lbl, color = if (on) JadeDeep else Jade, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

/** value = shares × price × rate */
@Composable
private fun ValueCalculator(shares: String, onComputed: (Double) -> Unit) {
    var usd by remember { mutableStateOf(false) }
    var price by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("1") }

    CalcBox("Current value calculator") {
        CurrencyToggle(usd) { usd = it; if (!it) rate = "1" }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(price, { price = it }, label = { Text("Share price") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            OutlinedTextField(rate, { rate = it }, label = { Text("Rate →SGD") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val s = shares.replace(",", "").toDoubleOrNull() ?: 0.0
                val p = price.replace(",", "").toDoubleOrNull() ?: 0.0
                val r = rate.replace(",", "").toDoubleOrNull() ?: 1.0
                onComputed(s * p * r)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Jade, contentColor = Paper),
            shape = RoundedCornerShape(11.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("= Calculate value", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
    }
}

/** cost = (shares × buyPrice × rate) + fees */
@Composable
private fun CostCalculator(shares: String, onComputed: (Double) -> Unit) {
    var usd by remember { mutableStateOf(false) }
    var buy by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("1") }
    var fees by remember { mutableStateOf("0") }

    CalcBox("Invested / cost calculator") {
        CurrencyToggle(usd) { usd = it; if (!it) rate = "1" }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(buy, { buy = it }, label = { Text("Buy price") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            OutlinedTextField(rate, { rate = it }, label = { Text("Rate →SGD") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(fees, { fees = it }, label = { Text("Fees (SGD)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val s = shares.replace(",", "").toDoubleOrNull() ?: 0.0
                val b = buy.replace(",", "").toDoubleOrNull() ?: 0.0
                val r = rate.replace(",", "").toDoubleOrNull() ?: 1.0
                val f = fees.replace(",", "").toDoubleOrNull() ?: 0.0
                onComputed(s * b * r + f)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Jade, contentColor = Paper),
            shape = RoundedCornerShape(11.dp),
            modifier = Modifier.fillMaxWidth()
        ) { Text("= Calculate cost", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
    }
}
