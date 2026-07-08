package com.colinho.tangible

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.colinho.tangible.data.AppDatabase
import com.colinho.tangible.data.Category
import com.colinho.tangible.data.Record
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CategorySummary(
    val category: Category,
    val total: Double,
    val count: Int
)

data class WealthState(
    val records: List<Record> = emptyList(),
    val netWorth: Double = 0.0,
    val liquid: Double = 0.0,
    val locked: Double = 0.0,
    val summaries: List<CategorySummary> = emptyList()
)

class WealthViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).recordDao()

    val state: StateFlow<WealthState> =
        dao.all().map { records ->
            val summaries = Category.entries.map { cat ->
                val items = records.filter { it.category == cat }
                CategorySummary(
                    category = cat,
                    total = items.sumOf { it.netContribution() },
                    count = items.size
                )
            }
            // "Locked" = retirement-restricted: CPF SA & MA, plus SRS cash.
            // Everything else (incl. CPF OA) is treated as liquid.
            val locked = records.filter {
                (it.category == Category.CPF && (it.subType == "SA" || it.subType == "MA")) ||
                    (it.category == Category.CASH && it.subType == "SRS cash")
            }.sumOf { it.netContribution() }
            val net = records.sumOf { it.netContribution() }
            WealthState(
                records = records,
                netWorth = net,
                liquid = net - locked,
                locked = locked,
                summaries = summaries
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WealthState()
        )

    fun recordsFor(category: Category): List<Record> =
        state.value.records.filter { it.category == category }

    fun recordById(id: Long): Record? =
        state.value.records.firstOrNull { it.id == id }

    fun save(record: Record) {
        viewModelScope.launch {
            if (record.id == 0L) {
                dao.insert(record.copy(createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
            } else {
                dao.update(record.copy(updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun delete(record: Record) {
        viewModelScope.launch { dao.delete(record) }
    }

    /**
     * Save all three CPF accounts together.
     * amounts: map of "OA"/"SA"/"MA" -> value. A null entry means "leave blank / skip".
     * Existing CPF records of the same subtype are updated; new ones inserted;
     * an account cleared to null/0 that previously existed is deleted.
     */
    fun saveCpf(amounts: Map<String, Double?>) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val existingCpf = state.value.records.filter { it.category == Category.CPF }
            for (sub in listOf("OA", "SA", "MA")) {
                val amount = amounts[sub]
                val existing = existingCpf.firstOrNull { it.subType == sub }
                when {
                    amount != null && amount > 0 && existing == null ->
                        dao.insert(
                            Record(
                                category = Category.CPF,
                                name = "CPF $sub",
                                value = amount,
                                subType = sub,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    amount != null && amount > 0 && existing != null ->
                        dao.update(existing.copy(value = amount, name = "CPF $sub", updatedAt = now))
                    (amount == null || amount <= 0) && existing != null ->
                        dao.delete(existing)
                }
            }
        }
    }

    fun cpfAmounts(): Map<String, Double> =
        state.value.records
            .filter { it.category == Category.CPF }
            .associate { it.subType to it.value }

    // ---- News ----
    private val _news = MutableStateFlow(NewsUiState())
    val news: StateFlow<NewsUiState> = _news.asStateFlow()

    fun refreshNews() {
        _news.value = _news.value.copy(loadingFeed = true, feedError = null)
        viewModelScope.launch {
            try {
                val items = withContext(Dispatchers.IO) {
                    NewsRepository.fetchMatchedNews(state.value.records)
                }
                _news.value = _news.value.copy(items = items, loadingFeed = false)
            } catch (e: Exception) {
                _news.value = _news.value.copy(loadingFeed = false, feedError = e.message ?: "Couldn't load news")
            }
        }
    }

    fun generateBrief(apiKey: String) {
        if (apiKey.isBlank()) {
            _news.value = _news.value.copy(briefError = "Add your DeepSeek API key in Settings first.")
            return
        }
        _news.value = _news.value.copy(loadingBrief = true, briefError = null)
        viewModelScope.launch {
            try {
                val insights = withContext(Dispatchers.IO) {
                    NewsRepository.generateBrief(apiKey, _news.value.items, state.value.records)
                }
                _news.value = _news.value.copy(insights = insights, loadingBrief = false, briefRanAt = System.currentTimeMillis())
            } catch (e: Exception) {
                _news.value = _news.value.copy(loadingBrief = false, briefError = e.message ?: "AI brief failed")
            }
        }
    }
}

data class NewsUiState(
    val items: List<NewsItem> = emptyList(),
    val insights: List<AiInsight> = emptyList(),
    val loadingFeed: Boolean = false,
    val loadingBrief: Boolean = false,
    val feedError: String? = null,
    val briefError: String? = null,
    val briefRanAt: Long = 0L
)
