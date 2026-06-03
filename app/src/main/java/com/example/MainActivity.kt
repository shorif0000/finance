package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Retrieve Main unified ViewModel instance
            val viewModel: MainViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsState()

            // Resolve actual compose theme layout matching manual preference selection
            val useDarkTheme = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme() // SYSTEM default
            }

            MyApplicationTheme(darkTheme = useDarkTheme) {
                AppNavigation(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AppNavigation(viewModel: MainViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "dashboard",
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Dashboard screen
        composable("dashboard") {
            DashboardScreen(
                viewModel = viewModel,
                onNavigateToIncome = { navController.navigate("income") },
                onNavigateToExpense = { navController.navigate("expense") },
                onNavigateToShopping = { navController.navigate("shopping") },
                onNavigateToDebts = { navController.navigate("debts") },
                onNavigateToSavings = { navController.navigate("savings") },
                onNavigateToReports = { navController.navigate("reports") },
                onNavigateToSettings = { navController.navigate("settings") },
                onNavigateToSearch = { navController.navigate("search") }
            )
        }

        // 2. Income tracking
        composable("income") {
            IncomeScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 3. Expense tracking
        composable("expense") {
            ExpenseScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 4. Shopping list checklists
        composable("shopping") {
            ShoppingScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 5. Debt liabilities
        composable("debts") {
            DebtScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 6. Savings milestones goals
        composable("savings") {
            SavingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 7. Visual Reports and PDF-compatible exports
        composable("reports") {
            ReportsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 8. Toggles & configurations Settings page
        composable("settings") {
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 9. Multi-module global query search
        composable("search") {
            SearchScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToIncome = { navController.navigate("income") },
                onNavigateToExpense = { navController.navigate("expense") },
                onNavigateToShopping = { navController.navigate("shopping") },
                onNavigateToDebts = { navController.navigate("debts") },
                onNavigateToSavings = { navController.navigate("savings") }
            )
        }
    }
}
