package com.example

import com.example.data.local.BakirKhataDao
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerWithSummary
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.BakirKhataRepository
import com.example.util.BanglaFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BakirKhataTest {

    private class FakeBakirKhataDao : BakirKhataDao {
        private val customers = mutableListOf<CustomerEntity>()
        private val transactions = mutableListOf<TransactionEntity>()
        private val stateTick = MutableStateFlow(0)
        private var nextCustomerId = 1L
        private var nextTxId = 1L

        private fun notifyChanged() {
            stateTick.value += 1
        }

        override fun observeCustomersWithSummary(): Flow<List<CustomerWithSummary>> =
            stateTick.map {
                customers.map { c ->
                    val txs = transactions.filter { it.customerId == c.id }
                    val credit = txs.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
                    val payment = txs.filter { it.type == TransactionType.PAYMENT }.sumOf { it.amount }
                    CustomerWithSummary(
                        id = c.id,
                        name = c.name,
                        phone = c.phone,
                        createdAt = c.createdAt,
                        totalCredit = credit,
                        totalPayment = payment,
                        transactionCount = txs.size
                    )
                }.sortedWith(
                    compareByDescending<CustomerWithSummary> { it.totalDue }
                        .thenBy { it.name }
                )
            }

        override fun observeCustomerById(customerId: Long): Flow<CustomerEntity?> =
            stateTick.map { customers.firstOrNull { it.id == customerId } }

        override fun observeTransactionsForCustomer(customerId: Long): Flow<List<TransactionEntity>> =
            stateTick.map {
                transactions.filter { it.customerId == customerId }
                    .sortedByDescending { it.dateMillis }
            }

        override fun observeAllTransactions(): Flow<List<TransactionEntity>> =
            stateTick.map { transactions.toList() }

        override suspend fun getCustomerCount(): Int = customers.size

        override suspend fun getAllCustomersOnce(): List<CustomerEntity> = customers.toList()

        override suspend fun getAllTransactionsOnce(): List<TransactionEntity> = transactions.toList()

        override suspend fun insertCustomer(customer: CustomerEntity): Long {
            val id = if (customer.id > 0) customer.id else nextCustomerId++
            customers.removeAll { it.id == id }
            customers.add(customer.copy(id = id))
            notifyChanged()
            return id
        }

        override suspend fun updateCustomer(customer: CustomerEntity) {
            val idx = customers.indexOfFirst { it.id == customer.id }
            if (idx >= 0) {
                customers[idx] = customer
                notifyChanged()
            }
        }

        override suspend fun deleteCustomerById(customerId: Long) {
            customers.removeAll { it.id == customerId }
            transactions.removeAll { it.customerId == customerId }
            notifyChanged()
        }

        override suspend fun insertTransaction(transaction: TransactionEntity): Long {
            val id = if (transaction.id > 0) transaction.id else nextTxId++
            transactions.removeAll { it.id == id }
            transactions.add(transaction.copy(id = id))
            notifyChanged()
            return id
        }

        override suspend fun deleteTransactionById(transactionId: Long) {
            transactions.removeAll { it.id == transactionId }
            notifyChanged()
        }

        override suspend fun insertCustomers(customers: List<CustomerEntity>) {
            for (c in customers) insertCustomer(c)
        }

        override suspend fun insertTransactions(transactions: List<TransactionEntity>) {
            for (t in transactions) insertTransaction(t)
        }

        override suspend fun clearAllTransactions() {
            transactions.clear()
            notifyChanged()
        }

        override suspend fun clearAllCustomers() {
            customers.clear()
            notifyChanged()
        }
    }

    @Test
    fun `bangla formatter formats taka and parses ascii or bangla digits`() {
        assertEquals("৳ ২,৪৫০", BanglaFormatter.formatTaka(2450.0))
        assertEquals("৳ ১,২৫,০০০", BanglaFormatter.formatTaka(125000.0))
        assertEquals(500.0, BanglaFormatter.parseAmount("৫০০")!!, 0.01)
        assertEquals(1250.5, BanglaFormatter.parseAmount("1,250.50")!!, 0.01)
        assertEquals("8801712345678", BanglaFormatter.formatPhoneForWhatsApp("01712-345678"))
        val msg = BanglaFormatter.buildWhatsAppReminderMessage("আব্দুল করিম", 2450.0)
        assertTrue(msg.contains("আব্দুল করিম"))
        assertTrue(msg.contains("৳ ২,৪৫০"))
    }

    @Test
    fun `seed sample data creates 5 customers sorted by highest due`() = runBlocking {
        val repo = BakirKhataRepository(FakeBakirKhataDao())
        repo.seedSampleDataIfNeeded()

        val customers = repo.customersWithSummary.first()
        assertEquals(5, customers.size)
        for (i in 0 until customers.size - 1) {
            assertTrue(customers[i].totalDue >= customers[i + 1].totalDue)
        }
        assertEquals("আব্দুল করিম", customers.first().name)
        assertEquals(2450.0, customers.first().totalDue, 0.01)
    }

    @Test
    fun `credit and payment transactions update customer due accurately`() = runBlocking {
        val repo = BakirKhataRepository(FakeBakirKhataDao())
        val customerId = repo.addCustomer("টেস্ট গ্রাহক", "01700000000", 200.0)
        val now = System.currentTimeMillis()
        repo.addTransaction(customerId, TransactionType.CREDIT, 800.0, now, "চাল")
        repo.addTransaction(customerId, TransactionType.PAYMENT, 350.0, now, "নগদ")

        val summary = repo.customersWithSummary.first().first { it.id == customerId }
        assertEquals(650.0, summary.totalDue, 0.01)
        assertEquals(3, summary.transactionCount)
    }

    @Test
    fun `date picker utc to local conversion preserves calendar day`() {
        val now = System.currentTimeMillis()
        val utcMillis = BanglaFormatter.localMillisToUtcPickerMillis(now)
        val roundtripLocal = BanglaFormatter.utcPickerMillisToLocalMillis(utcMillis)
        assertTrue(BanglaFormatter.isToday(roundtripLocal, now))
        assertEquals(
            BanglaFormatter.formatDateBangla(now),
            BanglaFormatter.formatDateBangla(roundtripLocal)
        )
    }
}
