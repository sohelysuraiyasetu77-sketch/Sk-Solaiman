package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class TransactionTypeConverter {
    @TypeConverter
    fun fromType(type: TransactionType): String = type.name

    @TypeConverter
    fun toType(value: String): TransactionType =
        TransactionType.entries.firstOrNull { it.name == value } ?: TransactionType.CREDIT
}

@Database(
    entities = [CustomerEntity::class, TransactionEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(TransactionTypeConverter::class)
abstract class BakirKhataDatabase : RoomDatabase() {
    abstract fun bakirKhataDao(): BakirKhataDao

    companion object {
        @Volatile
        private var INSTANCE: BakirKhataDatabase? = null

        fun getInstance(context: Context): BakirKhataDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BakirKhataDatabase::class.java,
                    "bakir_khata.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
