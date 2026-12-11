package com.fengdoudou.ledger.data

import androidx.room.withTransaction
import com.fengdoudou.ledger.util.CsvImportParse
import com.fengdoudou.ledger.util.CsvImporter
import com.fengdoudou.ledger.util.RecordPhotos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class LedgerRepository(
    private val db: AppDatabase,
    private val prefs: LedgerPrefs,
) {
    private val categoryDao = db.categoryDao()
    private val recordDao = db.recordDao()
    private val accountDao = db.accountDao()
    private val recurringDao = db.recurringDao()
    private val recurringMutex = Mutex()
    private val zone: ZoneId get() = ZoneId.systemDefault()

    data class BatchRecordInput(
        val amountCents: Long,
        val type: RecordType,
        val categoryId: Long,
        val accountId: Long,
        val toAccountId: Long? = null,
        val note: String = "",
        val happenedAt: Long,
        val photoPath: String = "",
        val coffeeNo: String = "",
    )

    fun observeCategories(type: RecordType): Flow<List<CategoryEntity>> =
        categoryDao.observeByType(type)

    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    fun observeMonth(yearMonth: YearMonth): Flow<List<DayGroup>> {
        val start = yearMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return recordDao.observeInRange(start, end).map(::groupByDay)
    }

    fun observeBookkeepingDays(): Flow<Int> = recordDao.observeBookkeepingDays()

    fun observeTotalRecordCount(): Flow<Int> = recordDao.observeTotalCount()

    suspend fun frequentNotesForCategory(categoryId: Long): List<String> =
        recordDao.frequentNotesForCategory(categoryId)

    suspend fun batchSaveRecords(items: List<BatchRecordInput>) {
        if (items.isEmpty()) return
        db.withTransaction {
            val now = System.currentTimeMillis()
            var lastAcc: Long? = null
            items.forEach { item ->
                val resolvedCategory = if (item.type == RecordType.TRANSFER) {
                    transferCategoryId()
                } else {
                    item.categoryId
                }
                val resolvedTo = if (item.type == RecordType.TRANSFER) item.toAccountId else null
                recordDao.insert(
                    RecordEntity(
                        amountCents = item.amountCents,
                        type = item.type,
                        categoryId = resolvedCategory,
                        accountId = item.accountId,
                        toAccountId = resolvedTo,
                        note = item.note.trim(),
                        happenedAt = item.happenedAt,
                        photoPath = item.photoPath,
                        coffeeNo = item.coffeeNo.trim(),
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                lastAcc = item.accountId
            }
            lastAcc?.let { prefs.setLastAccountId(it) }
        }
    }

    fun observeRange(startDate: LocalDate, endExclusive: LocalDate): Flow<List<RecordWithCategory>> {
        val start = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = endExclusive.atStartOfDay(zone).toInstant().toEpochMilli()
        return recordDao.observeInRange(start, end)
    }

    suspend fun getRecord(id: Long): RecordWithCategory? = recordDao.getById(id)

    suspend fun saveRecord(
        id: Long?,
        amountCents: Long,
        type: RecordType,
        categoryId: Long,
        note: String,
        happenedAt: Long,
        accountId: Long? = null,
        toAccountId: Long? = null,
        photoPath: String = "",
        coffeeNo: String = "",
    ) {
        val now = System.currentTimeMillis()
        val old = id?.let { recordDao.getById(it)?.record }
        val resolvedAccount = accountId
            ?: old?.accountId
            ?: prefs.lastAccountId().takeIf { it > 0 }
            ?: accountDao.getAll().firstOrNull()?.id
            ?: return
        val resolvedTo = if (type == RecordType.TRANSFER) {
            toAccountId ?: old?.toAccountId
        } else {
            null
        }
        if (old == null) {
            recordDao.insert(
                RecordEntity(
                    amountCents = amountCents,
                    type = type,
                    categoryId = categoryId,
                    accountId = resolvedAccount,
                    toAccountId = resolvedTo,
                    note = note.trim(),
                    happenedAt = happenedAt,
                    photoPath = photoPath,
                    coffeeNo = coffeeNo.trim(),
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        } else {
            if (old.photoPath.isNotBlank() && old.photoPath != photoPath) {
                RecordPhotos.delete(old.photoPath)
            }
            recordDao.update(
                old.copy(
                    amountCents = amountCents,
                    type = type,
                    categoryId = categoryId,
                    accountId = resolvedAccount,
                    toAccountId = resolvedTo,
                    note = note.trim(),
                    happenedAt = happenedAt,
                    photoPath = photoPath,
                    coffeeNo = coffeeNo.trim(),
                    updatedAt = now,
                ),
            )
        }
        prefs.setLastAccountId(resolvedAccount)
    }

    suspend fun transferCategoryId(): Long {
        val existing = categoryDao.getByType(RecordType.EXPENSE).firstOrNull { it.name == "转账" }
        if (existing != null) return existing.id
        return categoryDao.insert(
            CategoryEntity(
                name = "转账",
                emoji = "transfer",
                type = RecordType.EXPENSE,
                sortOrder = 998,
            ),
        )
    }

    suspend fun deleteRecord(id: Long) {
        val record = recordDao.getById(id)?.record ?: return
        RecordPhotos.delete(record.photoPath)
        recordDao.delete(record)
    }

    suspend fun clearAllRecords() {
        recordDao.allPhotoPaths().forEach { RecordPhotos.delete(it) }
        recordDao.deleteAll()
    }

    suspend fun latestRecord(type: RecordType? = null): RecordWithCategory? =
        if (type == null) recordDao.getLatest() else recordDao.getLatestByType(type)

    fun categoryBudgets(): Map<Long, Long> = prefs.categoryBudgets()

    fun setCategoryBudget(categoryId: Long, cents: Long) {
        prefs.setCategoryBudget(categoryId, cents)
    }

    fun geminiApiKey(): String = prefs.geminiApiKey()
    fun setGeminiApiKey(key: String) = prefs.setGeminiApiKey(key)

    fun geminiEndpoint(): String = prefs.geminiEndpoint()
    fun setGeminiEndpoint(endpoint: String) = prefs.setGeminiEndpoint(endpoint)

    fun aiPersonality(): com.fengdoudou.ledger.ai.AiPersonality = prefs.aiPersonality()
    fun setAiPersonality(personality: com.fengdoudou.ledger.ai.AiPersonality) = prefs.setAiPersonality(personality)

    fun geminiModel(): String = prefs.geminiModel()
    fun setGeminiModel(model: String) = prefs.setGeminiModel(model)

    suspend fun getAllCategories(): List<CategoryEntity> = categoryDao.getAll()

    suspend fun addCategory(name: String, emoji: String, type: RecordType) {
        val next = (categoryDao.getByType(type).maxOfOrNull { it.sortOrder } ?: -1) + 1
        categoryDao.insert(
            CategoryEntity(
                name = name.trim(),
                emoji = emoji.ifBlank { "more" },
                type = type,
                sortOrder = next,
            ),
        )
    }

    suspend fun updateCategory(id: Long, name: String, emoji: String) {
        val old = categoryDao.getById(id) ?: return
        categoryDao.update(old.copy(name = name.trim(), emoji = emoji.ifBlank { old.emoji }))
    }

    suspend fun deleteCategory(id: Long): String? {
        val used = recordDao.countByCategory(id)
        if (used > 0) return "该分类已有 $used 笔记账，无法删除"
        val recurringCount = recurringDao.countByCategory(id)
        if (recurringCount > 0) return "该分类已有 $recurringCount 条周期记账，无法删除"
        val old = categoryDao.getById(id) ?: return null
        categoryDao.delete(old)
        reindex(old.type)
        return null
    }

    suspend fun moveCategory(id: Long, delta: Int) {
        val current = categoryDao.getById(id) ?: return
        val list = categoryDao.getByType(current.type)
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return
        reorderCategories(current.type, index, index + delta)
    }

    suspend fun reorderCategories(type: RecordType, from: Int, to: Int) {
        val list = categoryDao.getByType(type).toMutableList()
        if (from !in list.indices || to !in list.indices || from == to) return
        val moved = list.removeAt(from)
        list.add(to, moved)
        db.withTransaction {
            list.forEachIndexed { i, item ->
                if (item.sortOrder != i) categoryDao.update(item.copy(sortOrder = i))
            }
        }
    }

    private suspend fun reindex(type: RecordType) {
        categoryDao.getByType(type).forEachIndexed { i, item ->
            if (item.sortOrder != i) categoryDao.update(item.copy(sortOrder = i))
        }
    }

    suspend fun exportAll(): List<RecordWithCategory> = recordDao.getAll()

    data class ImportResult(
        val imported: Int,
        val skipped: Int,
        val failed: Int,
    )

    suspend fun importCsv(raw: String): ImportResult {
        val parsed: CsvImportParse = CsvImporter.parse(raw)
        if (parsed.rows.isEmpty()) {
            return ImportResult(0, 0, parsed.failed)
        }
        return db.withTransaction {
            val existing = recordDao.getAll().map {
                importKey(
                    it.record.happenedAt,
                    it.record.type,
                    it.category.name,
                    it.account.name,
                    it.toAccount?.name.orEmpty(),
                    it.record.amountCents,
                    it.record.note,
                )
            }.toMutableSet()
            var imported = 0
            var skipped = 0
            for (row in parsed.rows) {
                val key = importKey(
                    row.happenedAt,
                    row.type,
                    row.categoryName,
                    row.accountName,
                    row.toAccountName,
                    row.amountCents,
                    row.note,
                )
                if (key in existing) {
                    skipped++
                    continue
                }
                val categoryId = findOrCreateCategory(row.categoryName, row.type)
                val accountId = findOrCreateAccount(row.accountName)
                val toId = row.toAccountName.takeIf { it.isNotBlank() }?.let { findOrCreateAccount(it) }
                saveRecord(
                    id = null,
                    amountCents = row.amountCents,
                    type = row.type,
                    categoryId = categoryId,
                    note = row.note,
                    happenedAt = row.happenedAt,
                    accountId = accountId,
                    toAccountId = toId,
                    coffeeNo = row.coffeeNo,
                )
                existing.add(key)
                imported++
            }
            ImportResult(imported, skipped, parsed.failed)
        }
    }

    private fun importKey(
        happenedAt: Long,
        type: RecordType,
        category: String,
        account: String,
        toAccount: String,
        amount: Long,
        note: String,
    ): String = listOf(happenedAt, type, category, account, toAccount, amount, note).joinToString("|")

    private suspend fun findOrCreateCategory(name: String, type: RecordType): Long {
        if (type == RecordType.TRANSFER) return transferCategoryId()
        val existing = categoryDao.getByType(type).firstOrNull { it.name == name }
        if (existing != null) return existing.id
        addCategory(name, iconForCategory(name), type)
        return categoryDao.getByType(type).first { it.name == name }.id
    }

    private suspend fun findOrCreateAccount(name: String): Long {
        val all = accountDao.getAll()
        if (name.isBlank()) {
            return all.firstOrNull()?.id ?: addAccount("银行卡", "bank", 0)
        }
        if (name == "现金") {
            return all.firstOrNull { it.name == "银行卡" }?.id
                ?: all.firstOrNull()?.id
                ?: addAccount("银行卡", "bank", 0)
        }
        all.firstOrNull { it.name == name }?.id?.let { return it }
        return addAccount(name, iconForAccount(name), 0)
    }

    private fun iconForCategory(name: String): String = when {
        name.contains("餐") -> "restaurant"
        name.contains("咖啡") -> "coffee"
        name.contains("交通") || name.contains("打车") -> "bus"
        name.contains("购物") -> "shopping"
        name.contains("服饰") || name.contains("衣服") -> "clothes"
        name.contains("日用") -> "daily"
        name.contains("工资") -> "salary"
        name.contains("转账") -> "transfer"
        else -> "more"
    }

    private fun iconForAccount(name: String): String = when {
        name.contains("微信") -> "wechat"
        name.contains("支付宝") -> "alipay"
        name.contains("银行") || name.contains("储蓄") -> "bank"
        else -> "other"
    }

    fun search(raw: String): Flow<List<RecordWithCategory>> {
        val q = raw.trim().replace("%", "").replace("_", "")
        if (q.isEmpty()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return recordDao.search("%$q%")
    }

    fun monthlyBudgetCents(): Long = prefs.monthlyBudgetCents()

    fun setMonthlyBudgetCents(cents: Long) {
        prefs.setMonthlyBudgetCents(cents)
    }

    fun timeRulesEnabled(): Boolean = prefs.timeRulesEnabled()

    fun setTimeRulesEnabled(enabled: Boolean) {
        prefs.setTimeRulesEnabled(enabled)
    }

    fun timeCategoryRules(): List<TimeCategoryRule> = prefs.timeCategoryRules()

    fun setTimeCategoryRules(rules: List<TimeCategoryRule>) {
        prefs.setTimeCategoryRules(rules)
    }

    fun ledgerSkin(): LedgerSkin = prefs.ledgerSkin()

    fun setLedgerSkin(skin: LedgerSkin) {
        prefs.setLedgerSkin(skin)
    }

    fun appearanceMode(): AppearanceMode = prefs.appearanceMode()

    fun setAppearanceMode(mode: AppearanceMode) {
        prefs.setAppearanceMode(mode)
    }

    fun lastAccountId(): Long = prefs.lastAccountId()

    fun observeAccounts(): Flow<List<AccountEntity>> = accountDao.observeAll()

    fun observeBalances(): Flow<List<AccountBalance>> =
        combine(accountDao.observeAll(), recordDao.observeAll()) { accounts, records ->
            accounts.map { acc ->
                val delta = records.sumOf { item ->
                    val rec = item.record
                    when {
                        rec.type == RecordType.TRANSFER && rec.accountId == acc.id -> -rec.amountCents
                        rec.type == RecordType.TRANSFER && rec.toAccountId == acc.id -> rec.amountCents
                        rec.accountId == acc.id && rec.type == RecordType.INCOME -> rec.amountCents
                        rec.accountId == acc.id && rec.type == RecordType.EXPENSE -> -rec.amountCents
                        else -> 0L
                    }
                }
                AccountBalance(acc, acc.initialCents + delta)
            }
        }

    suspend fun ensureDefaultAccounts() {
        val existing = accountDao.getAll()
        if (existing.isEmpty()) {
            accountDao.insertAll(DefaultAccounts.all())
            return
        }
        val bank = existing.firstOrNull { it.name == "银行卡" }
            ?: accountDao.getById(addAccount("银行卡", "bank", 0))
        val cashAccounts = existing.filter { it.name == "现金" || it.icon == "cash" }
        if (bank != null) {
            cashAccounts.filter { it.id != bank.id }.forEach { cash ->
                recordDao.reassignAccount(cash.id, bank.id)
                recordDao.reassignToAccount(cash.id, bank.id)
                recurringDao.reassignAccount(cash.id, bank.id)
                recurringDao.reassignToAccount(cash.id, bank.id)
                if (prefs.lastAccountId() == cash.id) prefs.setLastAccountId(bank.id)
                accountDao.delete(cash)
            }
        }
        val remaining = accountDao.getAll()
        DefaultAccounts.preferredNames.forEachIndexed { index, name ->
            remaining.firstOrNull { it.name == name }?.let { acc ->
                if (acc.sortOrder != index) accountDao.update(acc.copy(sortOrder = index))
            }
        }
        remaining.filter { it.name !in DefaultAccounts.preferredNames }
            .forEachIndexed { i, acc ->
                val order = DefaultAccounts.preferredNames.size + i
                if (acc.sortOrder != order) accountDao.update(acc.copy(sortOrder = order))
            }
    }

    suspend fun addAccount(name: String, icon: String, initialCents: Long): Long {
        val trimmed = name.trim().ifBlank { "账户" }
        if (trimmed == "现金" || icon == "cash") {
            val bank = accountDao.getAll().firstOrNull { it.name == "银行卡" }
            if (bank != null) return bank.id
        }
        val next = (accountDao.getAll().maxOfOrNull { it.sortOrder } ?: -1) + 1
        return accountDao.insert(
            AccountEntity(
                name = trimmed,
                icon = if (icon == "cash") "bank" else icon.ifBlank { "other" },
                initialCents = initialCents,
                sortOrder = next,
            ),
        )
    }

    suspend fun updateAccount(id: Long, name: String, icon: String, initialCents: Long) {
        val old = accountDao.getById(id) ?: return
        accountDao.update(
            old.copy(
                name = name.trim().ifBlank { old.name },
                icon = icon.ifBlank { old.icon },
                initialCents = initialCents,
            ),
        )
    }

    suspend fun deleteAccount(id: Long): String? {
        if (accountDao.count() <= 1) return "至少保留一个账户"
        val used = recordDao.countByAccount(id) + recurringDao.countByAccount(id)
        if (used > 0) return "该账户已有账单，无法删除"
        val old = accountDao.getById(id) ?: return null
        accountDao.delete(old)
        return null
    }

    fun observeRecurring(): Flow<List<RecurringWithRefs>> = recurringDao.observeAll()

    suspend fun saveRecurring(entity: RecurringEntity) {
        if (entity.id == 0L) recurringDao.insert(entity) else recurringDao.update(entity)
    }

    suspend fun deleteRecurring(id: Long) {
        recurringDao.deleteById(id)
    }

    suspend fun setRecurringEnabled(id: Long, enabled: Boolean) {
        recurringDao.updateEnabled(id, enabled)
    }

    suspend fun generateDueRecurring() {
        recurringMutex.withLock {
            val today = startOfDay(LocalDate.now())
            db.withTransaction {
                val rules = recurringDao.getEnabled()
                for (rule in rules) {
                    if (rule.amountCents <= 0L) continue
                    if (accountDao.getById(rule.accountId) == null) continue
                    val resolvedCategoryId = if (rule.type == RecordType.TRANSFER) {
                        val toId = rule.toAccountId
                        if (toId == null || toId == rule.accountId || accountDao.getById(toId) == null) {
                            continue
                        }
                        transferCategoryId()
                    } else {
                        if (categoryDao.getById(rule.categoryId) == null) continue
                        rule.categoryId
                    }
                    var next = rule.nextAt
                    var hops = 0
                    while (next <= today && hops < 36) {
                        saveRecord(
                            id = null,
                            amountCents = rule.amountCents,
                            type = rule.type,
                            categoryId = resolvedCategoryId,
                            accountId = rule.accountId,
                            toAccountId = rule.toAccountId,
                            note = rule.note.ifBlank { "周期记账" },
                            happenedAt = next,
                        )
                        next = advanceRecurring(next, rule.frequency)
                        hops++
                    }
                    if (next != rule.nextAt) {
                        recurringDao.update(rule.copy(nextAt = next))
                    }
                }
            }
        }
    }

    suspend fun triggerRecurringNow(id: Long): Boolean {
        val rule = recurringDao.getById(id) ?: return false
        if (rule.amountCents <= 0L) return false
        if (accountDao.getById(rule.accountId) == null) return false
        val resolvedCategoryId = if (rule.type == RecordType.TRANSFER) {
            val toId = rule.toAccountId ?: return false
            if (toId == rule.accountId || accountDao.getById(toId) == null) return false
            transferCategoryId()
        } else {
            if (categoryDao.getById(rule.categoryId) == null) return false
            rule.categoryId
        }
        saveRecord(
            id = null,
            amountCents = rule.amountCents,
            type = rule.type,
            categoryId = resolvedCategoryId,
            accountId = rule.accountId,
            toAccountId = rule.toAccountId,
            note = rule.note.ifBlank { "周期记账" },
            happenedAt = System.currentTimeMillis(),
        )
        return true
    }

    private fun advanceRecurring(millis: Long, frequency: RecurringFrequency): Long {
        val date = toLocalDate(millis)
        val next = nextRecurringDate(date, frequency)
        return startOfDay(next)
    }

    fun reminderEnabled(): Boolean = prefs.reminderEnabled()

    fun setReminderEnabled(enabled: Boolean) {
        prefs.setReminderEnabled(enabled)
    }

    fun reminderHour(): Int = prefs.reminderHour()

    fun reminderMinute(): Int = prefs.reminderMinute()

    fun setReminderTime(hour: Int, minute: Int) {
        prefs.setReminderTime(hour, minute)
    }

    fun hideAmounts(): Boolean = prefs.hideAmounts()

    fun setHideAmounts(hide: Boolean) {
        prefs.setHideAmounts(hide)
    }

    fun suggestedExpenseCategory(
        categories: List<CategoryEntity>,
        now: LocalTime = LocalTime.now(),
    ): CategoryEntity? {
        if (!prefs.timeRulesEnabled()) return null
        val rule = prefs.timeCategoryRules().firstOrNull { it.contains(now) } ?: return null
        return rule.resolve(categories)
    }

    fun weekRange(anchor: LocalDate): Pair<LocalDate, LocalDate> {
        val start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return start to start.plusWeeks(1)
    }

    fun monthRange(yearMonth: YearMonth): Pair<LocalDate, LocalDate> =
        yearMonth.atDay(1) to yearMonth.plusMonths(1).atDay(1)

    fun yearRange(year: Int): Pair<LocalDate, LocalDate> =
        LocalDate.of(year, 1, 1) to LocalDate.of(year + 1, 1, 1)

    fun toLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    fun startOfDay(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    suspend fun hasRecordOn(date: LocalDate): Boolean {
        val start = startOfDay(date)
        val end = startOfDay(date.plusDays(1))
        return recordDao.countInRange(start, end) > 0
    }

    private fun groupByDay(records: List<RecordWithCategory>): List<DayGroup> {
        return records
            .groupBy { toLocalDate(it.record.happenedAt) }
            .toSortedMap(compareByDescending { it })
            .map { (date, items) ->
                DayGroup(
                    dayStart = startOfDay(date),
                    expenseCents = items.filter { it.record.type == RecordType.EXPENSE }
                        .sumOf { it.record.amountCents },
                    incomeCents = items.filter { it.record.type == RecordType.INCOME }
                        .sumOf { it.record.amountCents },
                    records = items,
                )
            }
    }
}

internal fun nextRecurringDate(date: LocalDate, frequency: RecurringFrequency): LocalDate =
    when (frequency) {
        RecurringFrequency.DAILY -> date.plusDays(1)
        RecurringFrequency.WEEKLY -> date.plusWeeks(1)
        RecurringFrequency.MONTHLY -> date.plusMonths(1)
    }
