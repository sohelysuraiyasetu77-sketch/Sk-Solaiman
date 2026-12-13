package com.example.data.local

data class CustomerWithSummary(
    val id: Long,
    val name: String,
    val phone: String,
    val createdAt: Long,
    val totalCredit: Double,
    val totalPayment: Double,
    val transactionCount: Int
) {
    val totalDue: Double
        get() = totalCredit - totalPayment
}
