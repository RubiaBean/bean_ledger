package com.fengdoudou.ledger.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.LocalDate

enum class RecordType {
    EXPENSE,
    INCOME,
    TRANSFER,
}

enum class RecurringFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
}

fun RecordType.label(): String = when (this) {
    RecordType.EXPENSE -> "支出"
    RecordType.INCOME -> "收入"
    RecordType.TRANSFER -> "转账"
}

fun RecurringFrequency.label(): String = when (this) {
    RecurringFrequency.DAILY -> "每天"
    RecurringFrequency.WEEKLY -> "每周"
    RecurringFrequency.MONTHLY -> "每月"
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val type: RecordType,
    val sortOrder: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val initialCents: Long = 0,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "records",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("categoryId"), Index("happenedAt"), Index("accountId")],
)
data class RecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountCents: Long,
    val type: RecordType,
    val categoryId: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val note: String = "",
    val happenedAt: Long,
    val photoPath: String = "",
    val coffeeNo: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "recurring",
    indices = [Index("categoryId"), Index("accountId")],
)
data class RecurringEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountCents: Long,
    val type: RecordType,
    val categoryId: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val note: String = "",
    val frequency: RecurringFrequency,
    val nextAt: Long,
    val enabled: Boolean = true,
)

data class RecordWithCategory(
    @Embedded val record: RecordEntity,
    @Relation(parentColumn = "categoryId", entityColumn = "id")
    val category: CategoryEntity,
    @Relation(parentColumn = "accountId", entityColumn = "id")
    val account: AccountEntity,
    @Relation(parentColumn = "toAccountId", entityColumn = "id")
    val toAccount: AccountEntity?,
) {
    fun displayTitle(): String = when (record.type) {
        RecordType.TRANSFER -> {
            val to = toAccount?.name
            if (to != null) "${account.name} → $to" else "转账"
        }
        else -> category.name
    }

    fun amountPrefix(): String = when (record.type) {
        RecordType.EXPENSE -> "-"
        RecordType.INCOME -> "+"
        RecordType.TRANSFER -> ""
    }
}

data class RecurringWithRefs(
    @Embedded val rule: RecurringEntity,
    @Relation(parentColumn = "categoryId", entityColumn = "id")
    val category: CategoryEntity,
    @Relation(parentColumn = "accountId", entityColumn = "id")
    val account: AccountEntity,
    @Relation(parentColumn = "toAccountId", entityColumn = "id")
    val toAccount: AccountEntity?,
)

data class AccountBalance(
    val account: AccountEntity,
    val balanceCents: Long,
)

data class DayGroup(
    val dayStart: Long,
    val expenseCents: Long,
    val incomeCents: Long,
    val records: List<RecordWithCategory>,
)

data class CategoryTotal(
    val category: CategoryEntity,
    val amountCents: Long,
    val percent: Float,
    val budgetCents: Long = 0,
)

data class WeekdayTotal(
    val label: String,
    val amountCents: Long,
)

data class ChartBucket(
    val axisLabel: String,
    val detailLabel: String,
    val amountCents: Long,
    val date: LocalDate? = null,
)

data class YearReport(
    val topCategory: String,
    val topCategoryCents: Long,
    val topMonth: String,
    val topMonthCents: Long,
    val lastYearCents: Long,
    val days: Int,
    val coffeeCount: Int,
    val coffeeCents: Long,
)

data class CategoryBudgetAlert(
    val name: String,
    val spentCents: Long,
    val budgetCents: Long,
)

fun CategoryEntity.isCoffee(): Boolean =
    name.contains("咖啡") || emoji == "coffee"
