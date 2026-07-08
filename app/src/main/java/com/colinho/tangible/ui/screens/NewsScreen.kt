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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colinho.tangible.AiInsight
import com.colinho.tangible.NewsItem
import com.colinho.tangible.NewsUiState
import com.colinho.tangible.ui.theme.Line
import com.colinho.tangible.ui.theme.Paper
import com.colinho.tangible.ui.theme.Slate

private val violet = Color(0xFF6B5FA0)
private val violetBg = Color(0xFFEFECF6)
private val violetBorder = Color(0xFFD9D2EA)
private val jade = Color(0xFF2F6F5E)
private val jadeDeep = Color(0xFF1D473C)
private val clay = Color(0xFFB1543B)
private val card = Color(0xFFFBF9F3)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsScreen(
    ui: NewsUiState,
    hasApiKey: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onGenerateBrief: () -> Unit,
    onOpen: (String) -> Unit
) {
    var filter by remember { mutableStateOf("All") }
    val tickers = ui.items.flatMap { it.matchedTickers }.distinct().take(8)
    val shown = if (filter == "All") ui.items else ui.items.filter { filter in it.matchedTickers }

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = { Text("Portfolio News", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = jade)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper)
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // AI brief button / block
            item {
                Spacer(Modifier.height(6.dp))
                if (ui.insights.isEmpty()) {
                    Button(
                        onClick = onGenerateBrief,
                        enabled = !ui.loadingBrief && ui.items.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = violet, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (ui.loadingBrief) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.size(8.dp))
                            Text("Generating…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Generate AI brief", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        if (hasApiKey) "On-demand · uses your DeepSeek key · ~1–2¢ per run"
                        else "Add your DeepSeek API key in Settings to enable",
                        color = Slate, fontSize = 10.5.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                    )
                } else {
                    AiBriefBlock(ui.insights, ui.loadingBrief, onGenerateBrief)
                }
                ui.briefError?.let {
                    ErrorNote(it)
                }
                Spacer(Modifier.height(10.dp))
                Text("LATEST HEADLINES · RSS", color = jade, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
            }

            // filter chips
            if (tickers.isNotEmpty()) {
                item {
                    val scroll = rememberScrollState()
                    Row(Modifier.fillMaxWidth().horizontalScroll(scroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf("All") + tickers).forEach { t ->
                            val on = t == filter
                            Box(
                                Modifier
                                    .background(if (on) jadeDeep else card, RoundedCornerShape(18.dp))
                                    .border(1.dp, if (on) jadeDeep else Line, RoundedCornerShape(18.dp))
                                    .clickable { filter = t }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(t, color = if (on) Paper else Slate, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            when {
                ui.loadingFeed && ui.items.isEmpty() -> item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = jade)
                    }
                }
                ui.feedError != null && ui.items.isEmpty() -> item { ErrorNote(ui.feedError!!) }
                ui.items.isEmpty() -> item {
                    Text(
                        "No matching news yet. Pull refresh, or add investment holdings so headlines can be matched.",
                        color = Slate, fontSize = 13.sp, modifier = Modifier.padding(vertical = 20.dp)
                    )
                }
            }

            items(shown) { item -> NewsRow(item, onOpen) }
            item { Spacer(Modifier.height(30.dp)) }
        }
    }
}

@Composable
private fun AiBriefBlock(insights: List<AiInsight>, loading: Boolean, onRerun: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(violetBg, RoundedCornerShape(16.dp))
            .border(1.dp, violetBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = violet, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(6.dp))
            Text("AI BRIEF", color = violet, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Row(Modifier.clickable(enabled = !loading) { onRerun() }, verticalAlignment = Alignment.CenterVertically) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(14.dp), color = violet, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = "Re-run", tint = Slate, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("re-run", color = Slate, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        insights.forEach { ins ->
            Column(Modifier.padding(vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ins.ticker, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = jadeDeep)
                    Spacer(Modifier.size(7.dp))
                    SentimentTag(ins.sentiment)
                }
                Text(ins.summary, fontSize = 12.sp, color = Color(0xFF3A3550), modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
}

@Composable
private fun SentimentTag(sentiment: String) {
    val (bg, fg) = when (sentiment.lowercase()) {
        "bullish" -> Color(0xFFDCEBE5) to jade
        "bearish" -> Color(0xFFF1DDD6) to clay
        else -> Color(0xFFDDE6EF) to Color(0xFF5B7E9C)
    }
    Box(Modifier.background(bg, RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
        Text(sentiment, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NewsRow(item: NewsItem, onOpen: (String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .background(card, RoundedCornerShape(16.dp))
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .clickable { if (item.link.isNotBlank()) onOpen(item.link) }
            .padding(14.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item.matchedTickers.take(3).forEach { t ->
                Box(Modifier.background(Color(0xFFDDE6EF), RoundedCornerShape(5.dp)).padding(horizontal = 7.dp, vertical = 2.dp)) {
                    Text(t, color = Color(0xFF5B7E9C), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF10221B))
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(item.source, color = Slate, fontSize = 10.5.sp)
            Spacer(Modifier.weight(1f))
            Text("Open ↗", color = jade, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ErrorNote(msg: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(Color(0xFFF1DDD6), RoundedCornerShape(11.dp))
            .padding(12.dp)
    ) {
        Text(msg, color = clay, fontSize = 11.5.sp)
    }
}
