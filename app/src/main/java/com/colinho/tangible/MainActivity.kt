package com.colinho.tangible

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.colinho.tangible.data.Category
import com.colinho.tangible.ui.screens.CategoryScreen
import com.colinho.tangible.ui.screens.CpfScreen
import com.colinho.tangible.ui.screens.DashboardScreen
import com.colinho.tangible.ui.screens.EditScreen
import com.colinho.tangible.ui.screens.NewsScreen
import com.colinho.tangible.ui.screens.SettingsScreen
import com.colinho.tangible.ui.theme.TangibleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            TangibleTheme {
                val vm: WealthViewModel = viewModel()
                val state by vm.state.collectAsState()
                val newsState by vm.news.collectAsState()
                val nav = rememberNavController()

                NavHost(navController = nav, startDestination = "dashboard") {

                    composable("dashboard") {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        DashboardScreen(
                            state = state,
                            news = newsState,
                            onCategory = { cat -> nav.navigate("category/${cat.name}") },
                            onAdd = { nav.navigate("edit?id=0&cat=") },
                            onReport = {
                                if (state.records.isNotEmpty()) {
                                    val intent = ReportGenerator.generate(context, state.records)
                                    context.startActivity(Intent.createChooser(intent, "Share wealth report"))
                                }
                            },
                            onNews = { nav.navigate("news") },
                            onSettings = { nav.navigate("settings") }
                        )
                    }

                    composable(
                        "category/{cat}",
                        arguments = listOf(navArgument("cat") { type = NavType.StringType })
                    ) { entry ->
                        val cat = Category.valueOf(entry.arguments!!.getString("cat")!!)
                        CategoryScreen(
                            category = cat,
                            records = state.records.filter { it.category == cat },
                            onBack = { nav.popBackStack() },
                            onAdd = {
                                if (cat == Category.CPF) nav.navigate("cpf")
                                else nav.navigate("edit?id=0&cat=${cat.name}")
                            },
                            onEdit = { rec ->
                                if (rec.category == Category.CPF) nav.navigate("cpf")
                                else nav.navigate("edit?id=${rec.id}&cat=${cat.name}")
                            },
                            onDelete = { rec -> vm.delete(rec) }
                        )
                    }

                    composable("cpf") {
                        CpfScreen(
                            initial = vm.cpfAmounts(),
                            onBack = { nav.popBackStack() },
                            onSave = { amounts -> vm.saveCpf(amounts); nav.popBackStack() }
                        )
                    }

                    composable(
                        "edit?id={id}&cat={cat}",
                        arguments = listOf(
                            navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                            navArgument("cat") { type = NavType.StringType; defaultValue = "" }
                        )
                    ) { entry ->
                        val id = entry.arguments!!.getLong("id")
                        val catArg = entry.arguments!!.getString("cat") ?: ""
                        val existing = if (id != 0L) vm.recordById(id) else null
                        val startCat = when {
                            existing != null -> existing.category
                            catArg.isNotEmpty() -> Category.valueOf(catArg)
                            else -> Category.CASH
                        }
                        // CPF uses its own dedicated screen; never the generic form
                        if (startCat == Category.CPF) {
                            CpfScreen(
                                initial = vm.cpfAmounts(),
                                onBack = { nav.popBackStack() },
                                onSave = { amounts -> vm.saveCpf(amounts); nav.popBackStack() }
                            )
                        } else {
                            EditScreen(
                                existing = existing,
                                startCategory = startCat,
                                netWorth = state.netWorth,
                                onBack = { nav.popBackStack() },
                                onSave = { rec -> vm.save(rec); nav.popBackStack() },
                                onDelete = { rec -> vm.delete(rec); nav.popBackStack() },
                                onCpfSelected = {
                                    nav.navigate("cpf") {
                                        popUpTo("edit?id={id}&cat={cat}") { inclusive = true }
                                    }
                                }
                            )
                        }
                    }

                    composable("news") {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            if (newsState.items.isEmpty()) vm.refreshNews()
                        }
                        NewsScreen(
                            ui = newsState,
                            hasApiKey = Settings.hasApiKey(context),
                            onBack = { nav.popBackStack() },
                            onRefresh = { vm.refreshNews() },
                            onGenerateBrief = { vm.generateBrief(Settings.getApiKey(context)) },
                            onOpen = { url ->
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                } catch (_: Exception) { }
                            }
                        )
                    }

                    composable("settings") {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        SettingsScreen(
                            initialKey = Settings.getApiKey(context),
                            onBack = { nav.popBackStack() },
                            onSaveKey = { k -> Settings.setApiKey(context, k) }
                        )
                    }
                }
            }
        }
    }
}
