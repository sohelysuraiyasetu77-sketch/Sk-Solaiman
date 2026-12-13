package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupPayload
import com.example.data.local.BakirKhataDatabase
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerWithSummary
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.BakirKhataRepository
import com.example.util.BanglaFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val customers: List<CustomerWithSummary> = emptyList(),
    val totalCustomerCount: Int = 0,
    val totalTransactionCount: Int = 0,
    val totalDueAllCustomers: Double = 0.0,
    val todayCredit: Double = 0.0,
    val todayCollection: Double = 0.0,
    val searchQuery: String = "",
    val isLoading: Boolean = true
)

data class CustomerDetailUiState(
    val customer: CustomerEntity? = null,
    val transactions: List<TransactionEntity> = emptyList(),
    val totalCredit: Double = 0.0,
    val totalPayment: Double = 0.0,
    val isLoading: Boolean = true
) {
    val currentDue: Double
        get() = totalCredit - totalPayment
}

class BakirKhataViewModel(
    application: Application,
    private val repository: BakirKhataRepository
) : AndroidViewModel(application) {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    init {
        viewModelScope.launch {
            repository.seedSampleDataIfNeeded()
        }
    }

    val homeUiState: StateFlow<HomeUiState> = combine(
        repository.customersWithSummary,
        repository.allTransactions,
        _searchQuery
    ) { customers, transactions, query ->
        val trimmedQuery = query.trim()
        val asciiQuery = BanglaFormatter.toAsciiDigits(trimmedQuery).lowercase()

        val filteredCustomers = if (trimmedQuery.isEmpty()) {
            customers
        } else {
            customers.filter { item ->
                val nameMatch = item.name.contains(trimmedQuery, ignoreCase = true)
                val phoneAscii = BanglaFormatter.toAsciiDigits(item.phone).lowercase()
                val phoneMatch = asciiQuery.isNotEmpty() && phoneAscii.contains(asciiQuery)
                nameMatch || phoneMatch
            }
        }.sortedWith(
            compareByDescending<CustomerWithSummary> { it.totalDue }
                .thenBy { it.name }
        )

        val now = System.currentTimeMillis()
        val todayCredit = transactions
            .filter { it.type == TransactionType.CREDIT && BanglaFormatter.isToday(it.dateMillis, now) }
            .sumOf { it.amount }
        val todayCollection = transactions
            .filter { it.type == TransactionType.PAYMENT && BanglaFormatter.isToday(it.dateMillis, now) }
            .sumOf { it.amount }

        val totalDueAll = customers.sumOf { maxOf(0.0, it.totalDue) }

        HomeUiState(
            customers = filteredCustomers,
            totalCustomerCount = customers.size,
            totalTransactionCount = transactions.size,
            totalDueAllCustomers = totalDueAll,
            todayCredit = todayCredit,
            todayCollection = todayCollection,
            searchQuery = query,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun observeCustomerDetail(customerId: Long): Flow<CustomerDetailUiState> {
        return combine(
            repository.observeCustomer(customerId),
            repository.observeTransactionsForCustomer(customerId)
        ) { customer, transactions ->
            val totalCredit = transactions
                .filter { it.type == TransactionType.CREDIT }
                .sumOf { it.amount }
            val totalPayment = transactions
                .filter { it.type == TransactionType.PAYMENT }
                .sumOf { it.amount }

            CustomerDetailUiState(
                customer = customer,
                transactions = transactions,
                totalCredit = totalCredit,
                totalPayment = totalPayment,
                isLoading = false
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun addCustomer(
        name: String,
        phone: String,
        initialDue: Double?,
        onSuccess: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.addCustomer(name, phone, initialDue)
            onSuccess(id)
        }
    }

    fun updateCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.updateCustomer(customer)
        }
    }

    fun deleteCustomer(customerId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomer(customerId)
            onDeleted()
        }
    }

    fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        dateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                customerId = customerId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note
            )
        }
    }

    fun deleteTransaction(transactionId: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(transactionId)
        }
    }

    suspend fun exportBackupJson(): String {
        return repository.exportBackupJson()
    }

    fun parseBackupJson(rawJson: String): Result<BackupPayload> {
        return repository.parseBackupJson(rawJson)
    }

    suspend fun restoreFromPayload(payload: BackupPayload) {
        repository.restoreFromPayload(payload)
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = BakirKhataDatabase.getInstance(application)
            val repo = BakirKhataRepository(db.bakirKhataDao(), application)
            return BakirKhataViewModel(application, repo) as T
        }
    }
}
