package com.colinho.tangible.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colinho.tangible.data.Category
import com.colinho.tangible.data.Record
import com.colinho.tangible.ui.money
import com.colinho.tangible.ui.theme.Clay
import com.colinho.tangible.ui.theme.Gold
import com.colinho.tangible.ui.theme.Jade
import com.colinho.tangible.ui.theme.JadeDeep
import com.colinho.tangible.ui.theme.Line
import com.colinho.tangible.ui.theme.Paper
import com.colinho.tangible.ui.theme.Slate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    category: Category,
    records: List<Record>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Record) -> Unit,
    onDelete: (Record) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<Record?>(null) }
    var filter by remember { mutableStateOf("All") }
    val total = records.sumOf { it.netContribution() }
    val totalCost = records.mapNotNull { it.investedCost }.sum()

    // distinct subtypes present, for filter pills (only when more than one)
    val subTypes = records.map { it.subType }.filter { it.isNotBlank() }.distinct()
    val showFilters = subTypes.size > 1
    val shown = if (filter == "All") records else records.filter { it.subType == filter }

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = { Text(category.label, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = Clay) {
                Icon(Icons.Filled.Add, contentDescription = "Add", tint = Paper)
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                Text(money(total), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = JadeDeep)
                val sub = buildString {
                    append("${records.size} record(s)")
                    if (totalCost > 0) append(" · cost basis ${money(totalCost)}")
                }
                Text(sub, color = Slate, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
            }

            if (showFilters) {
                item {
                    FilterPills(
                        options = listOf("All") + subTypes,
                        selected = filter,
                        onSelect = { filter = it }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (records.isEmpty()) {
                item {
                    Text(
                        "No records yet. Tap + to add your first one.",
                        color = Slate, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }

            items(shown) { rec ->
                RecordRow(
                    record = rec,
                    onEdit = { onEdit(rec) },
                    onDelete = { pendingDelete = rec }
                )
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    pendingDelete?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Clay) },
            title = { Text("Delete this record?") },
            text = {
                Column {
                    Text("${rec.name} — ${money(rec.netContribution())}")
                    Spacer(Modifier.height(8.dp))
                    Text("Your net worth will be recalculated. This can't be undone.", color = Slate, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { onDelete(rec); pendingDelete = null }) {
                    Text("Delete", color = Clay, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Keep", color = Slate) }
            }
        )
    }
}

@Composable
private fun FilterPills(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val scroll = rememberScrollState()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { opt ->
            val on = opt == selected
            Box(
                Modifier
                    .background(if (on) JadeDeep else androidx.compose.ui.graphics.Color(0xFFFBF9F3), RoundedCornerShape(20.dp))
                    .border(1.dp, if (on) JadeDeep else Line, RoundedCornerShape(20.dp))
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(opt, color = if (on) Paper else Slate, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RecordRow(record: Record, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFBF9F3)),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(14.dp).clickable { onEdit() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(record.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                val sub = buildString {
                    if (record.subType.isNotEmpty()) append(record.subType)
                    if (record.note.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append(record.note)
                    }
                }
                if (sub.isNotEmpty()) Text(sub, color = Slate, fontSize = 12.sp)
                if (record.category == Category.INSURANCE && (record.sumAssured ?: 0.0) > 0)
                    Text("Assured ${money(record.sumAssured!!)}", color = Slate, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(record.netContribution()), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = JadeDeep)
                gainText(record)?.let { (txt, up) ->
                    Text(txt, color = if (up) Jade else Clay, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = Gold) }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Clay) }
        }
    }
}

private fun gainText(record: Record): Pair<String, Boolean>? {
    val cost = record.investedCost ?: return null
    if (cost <= 0) return null
    val pct = (record.value - cost) / cost * 100
    val up = pct >= 0
    val sign = if (up) "▲ +" else "▼ "
    return "$sign${pct.toInt()}%" to up
}
