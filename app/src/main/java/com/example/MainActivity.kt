package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.BakirKhataViewModel
import com.example.ui.CustomerDetailUiState
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.BakirKhataTheme

object Routes {
    const val HOME = "home"
    const val CUSTOMER_DETAIL = "customer/{customerId}"
    const val BACKUP = "backup"

    fun customerDetail(customerId: Long): String = "customer/$customerId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BakirKhataTheme {
                BakirKhataApp(application = application)
            }
        }
    }
}

@Composable
fun BakirKhataApp(
    application: android.app.Application,
    viewModel: BakirKhataViewModel = viewModel(factory = BakirKhataViewModel.Factory(application))
) {
    val navController = rememberNavController()
    val homeUiState by viewModel.homeUiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(route = Routes.HOME) {
            HomeScreen(
                uiState = homeUiState,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onCustomerClick = { customerId ->
                    navController.navigate(Routes.customerDetail(customerId))
                },
                onAddCustomer = { name, phone, initialDue ->
                    viewModel.addCustomer(name, phone, initialDue)
                },
                onOpenBackupRestore = {
                    navController.navigate(Routes.BACKUP)
                }
            )
        }

        composable(
            route = Routes.CUSTOMER_DETAIL,
            arguments = listOf(
                navArgument("customerId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val customerId = backStackEntry.arguments?.getLong("customerId") ?: -1L
            val detailFlow = remember(customerId) { viewModel.observeCustomerDetail(customerId) }
            val detailUiState by detailFlow.collectAsStateWithLifecycle(initialValue = CustomerDetailUiState())

            CustomerDetailScreen(
                uiState = detailUiState,
                onBack = { navController.popBackStack() },
                onAddTransaction = { type, amount, dateMillis, note ->
                    viewModel.addTransaction(
                        customerId = customerId,
                        type = type,
                        amount = amount,
                        dateMillis = dateMillis,
                        note = note
                    )
                },
                onDeleteTransaction = viewModel::deleteTransaction,
                onUpdateCustomer = viewModel::updateCustomer,
                onDeleteCustomer = {
                    viewModel.deleteCustomer(customerId) {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(route = Routes.BACKUP) {
            BackupRestoreScreen(
                customerCount = homeUiState.totalCustomerCount,
                transactionCount = homeUiState.totalTransactionCount,
                onBack = { navController.popBackStack() },
                onExportBackupJson = { viewModel.exportBackupJson() },
                onParseBackupJson = { raw -> viewModel.parseBackupJson(raw) },
                onRestorePayload = { payload -> viewModel.restoreFromPayload(payload) }
            )
        }
    }
}
