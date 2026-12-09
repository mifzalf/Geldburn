package com.geldburn.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity
data class LedgerEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val income: Boolean,
    val category: String,
    val amount: Long,
    val note: String,
    val date: String,
    val createdAt: Long = System.currentTimeMillis(),
    @androidx.room.ColumnInfo(defaultValue = "NULL") val savingsId: String? = null,
)

@Entity
data class SavingsAccount(@PrimaryKey val id: String, val name: String, val target: Long, @androidx.room.ColumnInfo(defaultValue = "0") val archived: Boolean = false)

@Entity
data class PeriodRecord(@PrimaryKey val id: String, val start: String, val end: String, val anchor: Int)
