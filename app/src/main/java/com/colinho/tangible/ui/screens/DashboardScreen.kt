package com.colinho.tangible.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colinho.tangible.CategorySummary
import com.colinho.tangible.NewsUiState
import com.colinho.tangible.WealthState
import com.colinho.tangible.data.Category
import com.colinho.tangible.ui.money
import com.colinho.tangible.ui.theme.Clay
import com.colinho.tangible.ui.theme.Gold
import com.colinho.tangible.ui.theme.Jade
import com.colinho.tangible.ui.theme.JadeDeep
import com.colinho.tangible.ui.theme.Line
import com.colinho.tangible.ui.theme.Paper
import com.colinho.tangible.ui.theme.Slate

private fun catColor(c: Category) = when (c) {
    Category.CASH -> Jade
    Category.CPF -> Gold
    Category.INVESTMENT -> androidx.compose.ui.graphics.Color(0xFF5B7E9C)
    Category.INSURANCE -> Clay
    Category.PROPERTY -> androidx.compose.ui.graphics.Color(0xFF7A6F9C)
}

@Composable
fun DashboardScreen(
    state: WealthState,
    news: NewsUiState,
    onCategory: (Category) -> Unit,
    onAdd: () -> Unit,
    onReport: () -> Unit,
    onNews: () -> Unit,
    onSettings: () -> Unit
) {
    Scaffold(
        containerColor = Paper,
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = Clay) {
                Icon(Icons.Filled.Add, contentDescription = "Add record", tint = Paper)
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("YOUR WEALTH", color = Slate, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Net worth", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = JadeDeep)
                    }
                    if (state.records.isNotEmpty()) {
                        androidx.compose.material3.TextButton(onClick = onReport) {
                            Icon(Icons.Filled.Description, contentDescription = "Generate report", tint = Jade)
                            Spacer(Modifier.size(4.dp))
                            Text("Report", color = Jade, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Slate)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JadeDeep),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(22.dp)) {
                        Text("TOTAL NET WORTH", color = Paper.copy(alpha = 0.7f), fontSize = 11.sp, letterSpacing = 2.sp)
                        Text(money(state.netWorth), color = Paper, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            Column {
                                Text("LIQUID", color = Paper.copy(alpha = 0.7f), fontSize = 10.sp, letterSpacing = 1.sp)
                                Text(money(state.liquid), color = Paper, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Column {
                                Text("LOCKED (SA/MA/SRS)", color = Paper.copy(alpha = 0.7f), fontSize = 10.sp, letterSpacing = 1.sp)
                                Text(money(state.locked), color = Paper, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            item {
                AllocationBar(state.summaries, state.netWorth)
                Spacer(Modifier.height(8.dp))
                Text("CATEGORIES", color = Slate, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }

            items(state.summaries) { summary ->
                val names = state.records
                    .filter { it.category == summary.category }
                    .map { it.name }
                CategoryRow(summary, names) { onCategory(summary.category) }
            }

            if (state.records.any { it.category == Category.INVESTMENT }) {
                item {
                    Spacer(Modifier.height(6.dp))
                    NewsCard(news, onNews)
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun NewsCard(news: NewsUiState, onNews: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFBF9F3)),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth().clickable { onNews() }
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PORTFOLIO NEWS", color = Jade, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open news", tint = Jade, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.height(8.dp))
            val preview = news.items.take(2)
            if (preview.isEmpty()) {
                Text("Tap to load the latest news on your holdings.", color = Slate, fontSize = 12.5.sp)
            } else {
                preview.forEach { item ->
                    Text(item.title, color = JadeDeep, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                    Text(item.source, color = Slate, fontSize = 10.5.sp, modifier = Modifier.padding(top = 1.dp, bottom = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun AllocationBar(summaries: List<CategorySummary>, total: Double) {
    if (total <= 0) return
    Row(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(6.dp))
    ) {
        summaries.filter { it.total > 0 }.forEach { s ->
            Box(
                Modifier
                    .weight((s.total / total).toFloat().coerceAtLeast(0.001f))
                    .fillMaxSize()
                    .background(catColor(s.category))
            )
        }
    }
}

@Composable
private fun CategoryRow(summary: CategorySummary, names: List<String>, onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFBF9F3)),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(catColor(summary.category))
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(summary.category.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                val sub = when {
                    summary.count == 0 -> "No records yet"
                    names.size <= 3 -> names.joinToString(" · ")
                    else -> names.take(2).joinToString(" · ") + " +${names.size - 2} more"
                }
                Text(sub, color = Slate, fontSize = 12.sp, maxLines = 1)
            }
            Text(money(summary.total), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = JadeDeep)
        }
    }
}
