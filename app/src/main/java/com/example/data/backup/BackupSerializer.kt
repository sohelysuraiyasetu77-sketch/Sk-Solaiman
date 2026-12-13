package com.example.data.backup

import com.example.data.local.CustomerEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val exportedAt: Long,
    val customers: List<CustomerEntity>,
    val transactions: List<TransactionEntity>
)

object BackupSerializer {

    private const val BACKUP_APP_ID = "bakir_khata"
    private const val BACKUP_VERSION = 1

    fun toJson(
        customers: List<CustomerEntity>,
        transactions: List<TransactionEntity>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("app", BACKUP_APP_ID)
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", exportedAt)

        val customersArray = JSONArray()
        for (c in customers) {
            val obj = JSONObject()
            obj.put("id", c.id)
            obj.put("name", c.name)
            obj.put("phone", c.phone)
            obj.put("createdAt", c.createdAt)
            customersArray.put(obj)
        }
        root.put("customers", customersArray)

        val txArray = JSONArray()
        for (t in transactions) {
            val obj = JSONObject()
            obj.put("id", t.id)
            obj.put("customerId", t.customerId)
            obj.put("type", t.type.name)
            obj.put("amount", t.amount)
            obj.put("dateMillis", t.dateMillis)
            obj.put("note", t.note)
            obj.put("createdAt", t.createdAt)
            txArray.put(obj)
        }
        root.put("transactions", txArray)

        return root.toString(2)
    }

    fun fromJson(rawJson: String): Result<BackupPayload> {
        return runCatching {
            val root = JSONObject(rawJson)
            if (!root.has("customers") || !root.has("transactions")) {
                throw IllegalArgumentException("Invalid backup format")
            }
            val appTag = root.optString("app", "")
            if (appTag.isNotEmpty() && appTag != BACKUP_APP_ID) {
                throw IllegalArgumentException("Wrong backup app file")
            }

            val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

            val customersArray = root.getJSONArray("customers")
            val customers = mutableListOf<CustomerEntity>()
            val validCustomerIds = mutableSetOf<Long>()
            for (i in 0 until customersArray.length()) {
                val obj = customersArray.getJSONObject(i)
                val id = obj.getLong("id")
                val name = obj.getString("name").trim()
                val phone = obj.optString("phone", "").trim()
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                if (id > 0 && name.isNotEmpty()) {
                    customers.add(
                        CustomerEntity(
                            id = id,
                            name = name,
                            phone = phone,
                            createdAt = createdAt
                        )
                    )
                    validCustomerIds.add(id)
                }
            }

            val txArray = root.getJSONArray("transactions")
            val transactions = mutableListOf<TransactionEntity>()
            for (i in 0 until txArray.length()) {
                val obj = txArray.getJSONObject(i)
                val id = obj.optLong("id", 0L)
                val customerId = obj.getLong("customerId")
                val typeStr = obj.getString("type")
                val type = TransactionType.entries.firstOrNull { it.name == typeStr }
                    ?: throw IllegalArgumentException("Unknown transaction type")
                val amount = obj.getDouble("amount")
                val dateMillis = obj.getLong("dateMillis")
                val note = obj.optString("note", "")
                val createdAt = obj.optLong("createdAt", dateMillis)

                if (customerId in validCustomerIds && amount > 0.0) {
                    transactions.add(
                        TransactionEntity(
                            id = id,
                            customerId = customerId,
                            type = type,
                            amount = amount,
                            dateMillis = dateMillis,
                            note = note,
                            createdAt = createdAt
                        )
                    )
                }
            }

            BackupPayload(
                exportedAt = exportedAt,
                customers = customers,
                transactions = transactions
            )
        }
    }
}
