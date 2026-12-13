package com.example.data.repository

import android.content.Context
import com.example.data.backup.BackupPayload
import com.example.data.backup.BackupSerializer
import com.example.data.local.BakirKhataDao
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerWithSummary
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class BakirKhataRepository(
    private val dao: BakirKhataDao,
    context: Context? = null
) {
    private val prefs = context?.getSharedPreferences("bakir_khata_prefs", Context.MODE_PRIVATE)

    val customersWithSummary: Flow<List<CustomerWithSummary>> = dao.observeCustomersWithSummary()
    val allTransactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()

    fun observeCustomer(customerId: Long): Flow<CustomerEntity?> =
        dao.observeCustomerById(customerId)

    fun observeTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>> =
        dao.observeTransactionsForCustomer(customerId)

    suspend fun addCustomer(name: String, phone: String, initialDue: Double? = null): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertCustomer(
            CustomerEntity(
                name = name.trim(),
                phone = phone.trim(),
                createdAt = now
            )
        )
        if (initialDue != null && initialDue > 0.0) {
            dao.insertTransaction(
                TransactionEntity(
                    customerId = id,
                    type = TransactionType.CREDIT,
                    amount = initialDue,
                    dateMillis = now - TimeUnit.DAYS.toMillis(1),
                    note = "পূর্বের বাকি",
                    createdAt = now
                )
            )
        }
        return id
    }

    suspend fun updateCustomer(customer: CustomerEntity) {
        dao.updateCustomer(customer)
    }

    suspend fun deleteCustomer(customerId: Long) {
        dao.deleteCustomerById(customerId)
    }

    suspend fun addTransaction(
        customerId: Long,
        type: TransactionType,
        amount: Double,
        dateMillis: Long,
        note: String
    ): Long {
        return dao.insertTransaction(
            TransactionEntity(
                customerId = customerId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteTransaction(transactionId: Long) {
        dao.deleteTransactionById(transactionId)
    }

    suspend fun exportBackupJson(): String {
        val customers = dao.getAllCustomersOnce()
        val transactions = dao.getAllTransactionsOnce()
        return BackupSerializer.toJson(customers, transactions)
    }

    fun parseBackupJson(rawJson: String): Result<BackupPayload> {
        return BackupSerializer.fromJson(rawJson)
    }

    suspend fun restoreFromPayload(payload: BackupPayload) {
        dao.replaceAllData(payload.customers, payload.transactions)
        prefs?.edit()?.putBoolean(KEY_SAMPLE_SEEDED, true)?.apply()
    }

    suspend fun seedSampleDataIfNeeded() {
        val alreadySeeded = prefs?.getBoolean(KEY_SAMPLE_SEEDED, false) ?: false
        if (alreadySeeded) return
        if (dao.getCustomerCount() > 0) {
            prefs?.edit()?.putBoolean(KEY_SAMPLE_SEEDED, true)?.apply()
            return
        }

        val now = System.currentTimeMillis()
        val oneDay = TimeUnit.DAYS.toMillis(1)

        // 5 sample customers in Bangladesh with realistic grocery/shop transactions
        val c1 = dao.insertCustomer(
            CustomerEntity(name = "আব্দুল করিম", phone = "01712345678", createdAt = now - 5 * oneDay)
        )
        val c2 = dao.insertCustomer(
            CustomerEntity(name = "হাজেরা বেগম", phone = "01819223344", createdAt = now - 4 * oneDay)
        )
        val c3 = dao.insertCustomer(
            CustomerEntity(name = "জামাল হোসেন", phone = "01911445566", createdAt = now - 3 * oneDay)
        )
        val c4 = dao.insertCustomer(
            CustomerEntity(name = "সালমা আক্তার", phone = "01615667788", createdAt = now - 2 * oneDay)
        )
        val c5 = dao.insertCustomer(
            CustomerEntity(name = "রফিকুল ইসলাম", phone = "01518990011", createdAt = now - 1 * oneDay)
        )

        val sampleTransactions = listOf(
            // আব্দুল করিম -> ২,৪৫০ টাকা বাকি (আজকের বাকি ৪৫০)
            TransactionEntity(
                customerId = c1,
                type = TransactionType.CREDIT,
                amount = 2000.0,
                dateMillis = now - 4 * oneDay,
                note = "মিনিকেট চাল ২৫ কেজি ও সয়াবিন তেল",
                createdAt = now - 4 * oneDay
            ),
            TransactionEntity(
                customerId = c1,
                type = TransactionType.CREDIT,
                amount = 450.0,
                dateMillis = now,
                note = "চিনি, ডাল ও মসলা",
                createdAt = now - 60_000
            ),

            // হাজেরা বেগম -> ১,৮০০ টাকা বাকি (আজকের আদায় ৭০০)
            TransactionEntity(
                customerId = c2,
                type = TransactionType.CREDIT,
                amount = 2500.0,
                dateMillis = now - 3 * oneDay,
                note = "মাসিক মুদি বাজার",
                createdAt = now - 3 * oneDay
            ),
            TransactionEntity(
                customerId = c2,
                type = TransactionType.PAYMENT,
                amount = 700.0,
                dateMillis = now,
                note = "নগদ পরিশোধ",
                createdAt = now - 30_000
            ),

            // জামাল হোসেন -> ৯৫০ টাকা বাকি
            TransactionEntity(
                customerId = c3,
                type = TransactionType.CREDIT,
                amount = 950.0,
                dateMillis = now - 2 * oneDay,
                note = "চা পাতা, বিস্কুট ও কনডেন্সড মিল্ক",
                createdAt = now - 2 * oneDay
            ),

            // সালমা আক্তার -> ৬২০ টাকা বাকি
            TransactionEntity(
                customerId = c4,
                type = TransactionType.CREDIT,
                amount = 1120.0,
                dateMillis = now - 2 * oneDay,
                note = "গুঁড়ো দুধ ও ডিম",
                createdAt = now - 2 * oneDay
            ),
            TransactionEntity(
                customerId = c4,
                type = TransactionType.PAYMENT,
                amount = 500.0,
                dateMillis = now - 1 * oneDay,
                note = "বিকাশে পাঠিয়েছেন",
                createdAt = now - 1 * oneDay
            ),

            // রফিকুল ইসলাম -> ৩২০ টাকা বাকি
            TransactionEntity(
                customerId = c5,
                type = TransactionType.CREDIT,
                amount = 320.0,
                dateMillis = now - 1 * oneDay,
                note = "আটা ও সাবান",
                createdAt = now - 1 * oneDay
            )
        )

        dao.insertTransactions(sampleTransactions)
        prefs?.edit()?.putBoolean(KEY_SAMPLE_SEEDED, true)?.apply()
    }

    companion object {
        private const val KEY_SAMPLE_SEEDED = "sample_data_seeded_v1"
    }
}
