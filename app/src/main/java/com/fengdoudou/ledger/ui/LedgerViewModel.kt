package com.fengdoudou.ledger.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fengdoudou.ledger.data.AccountBalance
import com.fengdoudou.ledger.data.AppearanceMode
import com.fengdoudou.ledger.data.CategoryBudgetAlert
import com.fengdoudou.ledger.data.CategoryEntity
import com.fengdoudou.ledger.data.CategoryTotal
import com.fengdoudou.ledger.data.ChartBucket
import com.fengdoudou.ledger.data.DayGroup
import com.fengdoudou.ledger.data.LedgerRepository
import com.fengdoudou.ledger.data.LedgerSkin
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.data.RecurringEntity
import com.fengdoudou.ledger.data.RecurringWithRefs
import com.fengdoudou.ledger.data.TimeCategoryRule
import com.fengdoudou.ledger.data.WeekdayTotal
import com.fengdoudou.ledger.data.YearReport
import com.fengdoudou.ledger.data.isCoffee
import com.fengdoudou.ledger.ai.AiPersonality
import com.fengdoudou.ledger.ai.AiParsedRecord
import com.fengdoudou.ledger.ai.AiSpendingAdvice
import com.fengdoudou.ledger.ai.GeminiClient
import android.graphics.Bitmap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class StatsPeriod { WEEK, MONTH, YEAR }

data class TimeRuleUiState(
    val enabled: Boolean = true,
    val rules: List<TimeCategoryRule> = TimeCategoryRule.defaults(),
)

data class ThemeUiState(
    val skin: LedgerSkin = LedgerSkin.MINT,
    val appearance: AppearanceMode = AppearanceMode.FOLLOW_SYSTEM,
)

data class ReminderUiState(
    val enabled: Boolean = false,
    val hour: Int = 21,
    val minute: Int = 0,
) {
    fun timeLabel(): String = "%02d:%02d".format(hour, minute)
}

data class HomeUiState(
    val month: YearMonth = YearMonth.now(),
    val groups: List<DayGroup> = emptyList(),
    val monthGroups: List<DayGroup> = emptyList(),
    val expenseCents: Long = 0,
    val incomeCents: Long = 0,
    val selectedDay: LocalDate? = null,
    val budgetCents: Long = 0,
    val categoryAlerts: List<CategoryBudgetAlert> = emptyList(),
)

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.MONTH,
    val type: RecordType = RecordType.EXPENSE,
    val title: String = "",
    val totalCents: Long = 0,
    val avgCents: Long = 0,
    val avgLabel: String = "日均",
    val prevTotalCents: Long = 0,
    val prevLabel: String = "上月",
    val buckets: List<ChartBucket> = emptyList(),
    val ranking: List<CategoryTotal> = emptyList(),
    val weekdays: List<WeekdayTotal> = emptyList(),
    val yearReport: YearReport? = null,
    val drillCategoryId: Long? = null,
    val drillTitle: String = "",
    val drillRecords: List<RecordWithCategory> = emptyList(),
)

object StatsCalculator {
    fun averageDivisor(
        period: StatsPeriod,
        start: LocalDate,
        endExclusive: LocalDate,
        totalUnits: Int,
        today: LocalDate = LocalDate.now(),
    ): Int {
        val safeUnits = totalUnits.coerceAtLeast(1)
        if (!today.isBefore(start) && today.isBefore(endExclusive)) {
            return when (period) {
                StatsPeriod.WEEK, StatsPeriod.MONTH ->
                    (ChronoUnit.DAYS.between(start, today).toInt() + 1).coerceIn(1, safeUnits)
                StatsPeriod.YEAR -> today.monthValue.coerceIn(1, safeUnits)
            }
        }
        return safeUnits
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(private val repository: LedgerRepository) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val selectedDay = MutableStateFlow<LocalDate?>(null)
    private val budgetCents = MutableStateFlow(repository.monthlyBudgetCents())
    private val searchQuery = MutableStateFlow("")
    private val timeRulesEnabled = MutableStateFlow(repository.timeRulesEnabled())
    private val timeRules = MutableStateFlow(repository.timeCategoryRules())
    private val skin = MutableStateFlow(repository.ledgerSkin())
    private val appearance = MutableStateFlow(repository.appearanceMode())
    private val reminderEnabled = MutableStateFlow(repository.reminderEnabled())
    private val reminderHour = MutableStateFlow(repository.reminderHour())
    private val reminderMinute = MutableStateFlow(repository.reminderMinute())
    private val hideAmounts = MutableStateFlow(repository.hideAmounts())
    private val categoryBudgets = MutableStateFlow(repository.categoryBudgets())
    private val geminiApiKey = MutableStateFlow(repository.geminiApiKey())
    private val geminiEndpoint = MutableStateFlow(repository.geminiEndpoint())
    private val aiPersonality = MutableStateFlow(repository.aiPersonality())
    private val geminiModel = MutableStateFlow(repository.geminiModel())

    val hideAmountsState: StateFlow<Boolean> = hideAmounts
    val geminiApiKeyState: StateFlow<String> = geminiApiKey
    val geminiEndpointState: StateFlow<String> = geminiEndpoint
    val aiPersonalityState: StateFlow<AiPersonality> = aiPersonality
    val geminiModelState: StateFlow<String> = geminiModel

    val themeState: StateFlow<ThemeUiState> = combine(skin, appearance) { currentSkin, mode ->
        ThemeUiState(currentSkin, mode)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ThemeUiState(skin.value, appearance.value),
    )

    val timeRuleState: StateFlow<TimeRuleUiState> = combine(timeRulesEnabled, timeRules) { enabled, rules ->
        TimeRuleUiState(enabled, rules)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimeRuleUiState())

    val reminderState: StateFlow<ReminderUiState> = combine(
        reminderEnabled,
        reminderHour,
        reminderMinute,
    ) { enabled, hour, minute ->
        ReminderUiState(enabled, hour, minute)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ReminderUiState(reminderEnabled.value, reminderHour.value, reminderMinute.value),
    )

    val homeState: StateFlow<HomeUiState> = month
        .flatMapLatest { ym ->
            combine(
                repository.observeMonth(ym),
                selectedDay,
                budgetCents,
                categoryBudgets,
            ) { groups, day, budget, budgets ->
                val visible = if (day == null || YearMonth.from(day) != ym) {
                    groups
                } else {
                    groups.filter { repository.toLocalDate(it.dayStart) == day }
                }
                val spentByCat = groups.flatMap { it.records }
                    .filter { it.record.type == RecordType.EXPENSE }
                    .groupBy { it.category.id }
                val alerts = budgets.mapNotNull { (id, cap) ->
                    val items = spentByCat[id] ?: return@mapNotNull null
                    val spent = items.sumOf { it.record.amountCents }
                    if (spent <= cap) return@mapNotNull null
                    CategoryBudgetAlert(items.first().category.name, spent, cap)
                }
                HomeUiState(
                    month = ym,
                    groups = visible,
                    monthGroups = groups,
                    expenseCents = groups.sumOf { it.expenseCents },
                    incomeCents = groups.sumOf { it.incomeCents },
                    selectedDay = day?.takeIf { YearMonth.from(it) == ym },
                    budgetCents = budget,
                    categoryAlerts = alerts,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val bookkeepingDays: StateFlow<Int> = repository.observeBookkeepingDays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val totalRecordCount: StateFlow<Int> = repository.observeTotalRecordCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val recurringRules: StateFlow<List<RecurringWithRefs>> = repository.observeRecurring()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accountBalances: StateFlow<List<AccountBalance>> = repository.observeBalances()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun lastAccountId(): Long = repository.lastAccountId()

    fun addAccount(name: String, icon: String, initialCents: Long) {
        viewModelScope.launch { repository.addAccount(name, icon, initialCents) }
    }

    fun updateAccount(id: Long, name: String, icon: String, initialCents: Long) {
        viewModelScope.launch { repository.updateAccount(id, name, icon, initialCents) }
    }

    fun deleteAccount(id: Long, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(repository.deleteAccount(id)) }
    }

    val searchResults: StateFlow<List<RecordWithCategory>> = searchQuery
        .flatMapLatest { repository.search(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentSearchQuery: StateFlow<String> = searchQuery

    val expenseCategories = repository.observeCategories(RecordType.EXPENSE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val incomeCategories = repository.observeCategories(RecordType.INCOME)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val allCategories = repository.observeAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val statsPeriod = MutableStateFlow(StatsPeriod.MONTH)
    private val statsType = MutableStateFlow(RecordType.EXPENSE)
    private val statsAnchor = MutableStateFlow(LocalDate.now())
    private val drillCategoryId = MutableStateFlow<Long?>(null)

    val statsState: StateFlow<StatsUiState> = combine(
        statsPeriod,
        statsType,
        statsAnchor,
        categoryBudgets,
        drillCategoryId,
    ) { period, type, anchor, budgets, drillId ->
        StatsQuery(period, type, anchor, budgets, drillId)
    }
        .flatMapLatest { query ->
            val (start, end) = rangeOf(query.period, query.anchor)
            val (prevStart, prevEnd) = previousRange(query.period, query.anchor)
            combine(
                repository.observeRange(start, end),
                repository.observeRange(prevStart, prevEnd),
            ) { records, prevRecords ->
                buildStats(query, start, end, records, prevRecords)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    private data class StatsQuery(
        val period: StatsPeriod,
        val type: RecordType,
        val anchor: LocalDate,
        val budgets: Map<Long, Long>,
        val drillId: Long?,
    )

    fun shiftMonth(delta: Long) {
        month.value = month.value.plusMonths(delta)
        selectedDay.value = null
    }

    fun jumpToCurrentMonth() {
        month.value = YearMonth.now()
        selectedDay.value = null
    }

    fun selectDay(day: LocalDate) {
        selectedDay.value = if (selectedDay.value == day) null else day
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setMonthlyBudget(cents: Long) {
        repository.setMonthlyBudgetCents(cents)
        budgetCents.value = cents.coerceAtLeast(0L)
    }

    fun setTimeRulesEnabled(enabled: Boolean) {
        repository.setTimeRulesEnabled(enabled)
        timeRulesEnabled.value = enabled
    }

    fun saveTimeRules(rules: List<TimeCategoryRule>) {
        repository.setTimeCategoryRules(rules)
        timeRules.value = rules
    }

    fun setSkin(value: LedgerSkin) {
        repository.setLedgerSkin(value)
        skin.value = value
    }

    fun cycleSkin() {
        setSkin(skin.value.next())
    }

    fun setAppearance(mode: AppearanceMode) {
        repository.setAppearanceMode(mode)
        appearance.value = mode
    }

    fun setReminderEnabled(enabled: Boolean) {
        repository.setReminderEnabled(enabled)
        reminderEnabled.value = enabled
    }

    fun setReminderTime(hour: Int, minute: Int) {
        repository.setReminderTime(hour, minute)
        reminderHour.value = hour
        reminderMinute.value = minute
    }

    fun setHideAmounts(hide: Boolean) {
        repository.setHideAmounts(hide)
        hideAmounts.value = hide
    }

    fun setCategoryBudget(categoryId: Long, cents: Long) {
        repository.setCategoryBudget(categoryId, cents)
        categoryBudgets.value = repository.categoryBudgets()
    }

    fun setGeminiApiKey(key: String) {
        val trimmed = key.trim()
        repository.setGeminiApiKey(trimmed)
        geminiApiKey.value = trimmed
    }

    fun setGeminiEndpoint(endpoint: String) {
        val trimmed = endpoint.trim()
        repository.setGeminiEndpoint(trimmed)
        geminiEndpoint.value = trimmed
    }

    fun setAiPersonality(personality: AiPersonality) {
        repository.setAiPersonality(personality)
        aiPersonality.value = personality
    }

    fun setGeminiModel(model: String) {
        val trimmed = model.trim().ifBlank { GeminiClient.DEFAULT_MODEL }
        repository.setGeminiModel(trimmed)
        geminiModel.value = trimmed
    }

    suspend fun testAiConnection(): Result<String> {
        return GeminiClient.testConnection(
            apiKey = geminiApiKey.value,
            endpoint = geminiEndpoint.value,
            model = geminiModel.value,
        )
    }

    suspend fun parseReceiptImage(bitmap: Bitmap): Result<AiParsedRecord> {
        val cats = repository.getAllCategories().map { it.name }
        return GeminiClient.parseReceipt(
            bitmap = bitmap,
            availableCategories = cats,
            apiKey = geminiApiKey.value,
            endpoint = geminiEndpoint.value,
            model = geminiModel.value,
        )
    }

    suspend fun parseNaturalLanguage(text: String): Result<List<AiParsedRecord>> {
        val cats = repository.getAllCategories().map { it.name }
        return GeminiClient.parseNaturalLanguage(
            text = text,
            availableCategories = cats,
            apiKey = geminiApiKey.value,
            endpoint = geminiEndpoint.value,
            model = geminiModel.value,
        )
    }

    suspend fun generateFinancialReview(periodSummary: String): Result<String> {
        return GeminiClient.generateFinancialReview(
            periodSummary = periodSummary,
            personality = aiPersonality.value,
            apiKey = geminiApiKey.value,
            endpoint = geminiEndpoint.value,
            model = geminiModel.value,
        )
    }

    suspend fun adviseImpulseSpending(item: String, amountYuan: Double): Result<AiSpendingAdvice> {
        val budget = budgetCents.value / 100.0
        val spent = homeState.value.expenseCents / 100.0
        val remaining = if (budget > 0) (budget - spent).coerceAtLeast(0.0) else 0.0
        return GeminiClient.adviseImpulseSpending(
            item = item,
            amountYuan = amountYuan,
            monthlyRemainingYuan = remaining,
            budgetYuan = budget,
            apiKey = geminiApiKey.value,
            endpoint = geminiEndpoint.value,
            model = geminiModel.value,
        )
    }

    fun batchInsertAiRecords(
        records: List<AiParsedRecord>,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val allCats = repository.getAllCategories()
            val balances = accountBalances.value
            val defaultAccount = repository.lastAccountId().let { id ->
                if (id > 0 && balances.any { it.account.id == id }) id
                else balances.firstOrNull()?.account?.id ?: 1L
            }
            val now = System.currentTimeMillis()
            val inputs = records.mapNotNull { item ->
                val matchedCat = allCats.firstOrNull {
                    it.type == item.type && (it.name == item.suggestedCategory || item.suggestedCategory.contains(it.name) || it.name.contains(item.suggestedCategory))
                } ?: allCats.firstOrNull { it.type == item.type } ?: allCats.firstOrNull()

                matchedCat?.let { cat ->
                    LedgerRepository.BatchRecordInput(
                        amountCents = item.amountCents,
                        type = item.type,
                        categoryId = cat.id,
                        accountId = defaultAccount,
                        toAccountId = null,
                        note = item.note,
                        happenedAt = item.happenedAt ?: now,
                    )
                }
            }
            repository.batchSaveRecords(inputs)
            onDone()
        }
    }

    fun setStatsCategory(categoryId: Long?) {
        drillCategoryId.value = if (drillCategoryId.value == categoryId) null else categoryId
    }

    fun suggestedExpenseCategory(categories: List<CategoryEntity>): CategoryEntity? {
        return repository.suggestedExpenseCategory(categories)
    }

    fun shiftStats(delta: Long) {
        statsAnchor.value = when (statsPeriod.value) {
            StatsPeriod.WEEK -> statsAnchor.value.plusWeeks(delta)
            StatsPeriod.MONTH -> statsAnchor.value.plusMonths(delta)
            StatsPeriod.YEAR -> statsAnchor.value.plusYears(delta)
        }
    }

    fun setStatsPeriod(period: StatsPeriod) {
        statsPeriod.value = period
    }

    fun setStatsType(type: RecordType) {
        statsType.value = type
    }

    fun saveRecord(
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
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val resolvedCategory = if (type == RecordType.TRANSFER) {
                repository.transferCategoryId()
            } else {
                categoryId
            }
            repository.saveRecord(
                id = id,
                amountCents = amountCents,
                type = type,
                categoryId = resolvedCategory,
                note = note,
                happenedAt = happenedAt,
                accountId = accountId,
                toAccountId = toAccountId,
                photoPath = photoPath,
                coffeeNo = coffeeNo,
            )
            onDone()
        }
    }

    suspend fun latestRecord(type: RecordType? = null): RecordWithCategory? =
        repository.latestRecord(type)

    fun deleteRecord(id: Long) {
        viewModelScope.launch { repository.deleteRecord(id) }
    }

    fun clearAllRecords(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.clearAllRecords()
            onDone()
        }
    }

    suspend fun loadRecord(id: Long): RecordWithCategory? = repository.getRecord(id)

    suspend fun frequentNotesForCategory(categoryId: Long): List<String> =
        repository.frequentNotesForCategory(categoryId)

    fun saveRecurring(entity: RecurringEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveRecurring(entity)
            repository.generateDueRecurring()
            onDone()
        }
    }

    fun deleteRecurring(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRecurring(id)
            onDone()
        }
    }

    fun setRecurringEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.setRecurringEnabled(id, enabled)
            if (enabled) repository.generateDueRecurring()
        }
    }

    fun triggerRecurringNow(id: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            onResult(repository.triggerRecurringNow(id))
        }
    }

    fun addCategory(name: String, emoji: String, type: RecordType) {
        viewModelScope.launch { repository.addCategory(name, emoji, type) }
    }

    fun updateCategory(id: Long, name: String, emoji: String) {
        viewModelScope.launch { repository.updateCategory(id, name, emoji) }
    }

    fun deleteCategory(id: Long, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(repository.deleteCategory(id)) }
    }

    fun moveCategory(id: Long, delta: Int) {
        viewModelScope.launch { repository.moveCategory(id, delta) }
    }

    fun reorderCategories(type: RecordType, from: Int, to: Int) {
        viewModelScope.launch { repository.reorderCategories(type, from, to) }
    }

    suspend fun exportRecords(): List<RecordWithCategory> = repository.exportAll()

    suspend fun importCsv(raw: String): LedgerRepository.ImportResult = repository.importCsv(raw)

    fun startOfDay(date: LocalDate): Long = repository.startOfDay(date)

    private fun rangeOf(period: StatsPeriod, anchor: LocalDate): Pair<LocalDate, LocalDate> {
        return when (period) {
            StatsPeriod.WEEK -> repository.weekRange(anchor)
            StatsPeriod.MONTH -> repository.monthRange(YearMonth.from(anchor))
            StatsPeriod.YEAR -> repository.yearRange(anchor.year)
        }
    }

    private fun previousRange(period: StatsPeriod, anchor: LocalDate): Pair<LocalDate, LocalDate> {
        return when (period) {
            StatsPeriod.WEEK -> repository.weekRange(anchor.minusWeeks(1))
            StatsPeriod.MONTH -> repository.monthRange(YearMonth.from(anchor).minusMonths(1))
            StatsPeriod.YEAR -> repository.yearRange(anchor.year - 1)
        }
    }

    private fun buildStats(
        query: StatsQuery,
        start: LocalDate,
        end: LocalDate,
        records: List<RecordWithCategory>,
        prevRecords: List<RecordWithCategory>,
    ): StatsUiState {
        val period = query.period
        val type = query.type
        val filtered = records.filter { it.record.type == type }
        val total = filtered.sumOf { it.record.amountCents }
        val buckets = when (period) {
            StatsPeriod.WEEK, StatsPeriod.MONTH -> {
                val days = generateSequence(start) { it.plusDays(1) }.takeWhile { it.isBefore(end) }.toList()
                days.map { day ->
                    val sum = filtered.filter { repository.toLocalDate(it.record.happenedAt) == day }
                        .sumOf { it.record.amountCents }
                    ChartBucket(
                        axisLabel = "${day.dayOfMonth}",
                        detailLabel = "${day.monthValue}月${day.dayOfMonth}日",
                        amountCents = sum,
                        date = day,
                    )
                }
            }
            StatsPeriod.YEAR -> {
                (1..12).map { monthNum ->
                    val sum = filtered.filter {
                        val d = repository.toLocalDate(it.record.happenedAt)
                        d.monthValue == monthNum
                    }.sumOf { it.record.amountCents }
                    ChartBucket(
                        axisLabel = "$monthNum",
                        detailLabel = "${start.year}年${monthNum}月",
                        amountCents = sum,
                        date = null,
                    )
                }
            }
        }
        val byCat = filtered.groupBy { it.category.id }
            .map { (_, items) ->
                val amount = items.sumOf { it.record.amountCents }
                CategoryTotal(
                    category = items.first().category,
                    amountCents = amount,
                    percent = if (total == 0L) 0f else amount.toFloat() / total,
                    budgetCents = if (period == StatsPeriod.MONTH) (query.budgets[items.first().category.id] ?: 0L) else 0L,
                )
            }
            .sortedByDescending { it.amountCents }
        val units = StatsCalculator.averageDivisor(period, start, end, buckets.size)
        val avgLabel = if (period == StatsPeriod.YEAR) "月均" else "日均"
        val title = when (period) {
            StatsPeriod.WEEK -> "${start.monthValue}月${start.dayOfMonth}日 - ${end.minusDays(1).monthValue}月${end.minusDays(1).dayOfMonth}日"
            StatsPeriod.MONTH -> "${start.year}年${start.monthValue}月"
            StatsPeriod.YEAR -> "${start.year}年"
        }
        val prevLabel = when (period) {
            StatsPeriod.WEEK -> "上周"
            StatsPeriod.MONTH -> "上月"
            StatsPeriod.YEAR -> "去年"
        }
        val prevTotal = prevRecords.filter { it.record.type == type }.sumOf { it.record.amountCents }
        val weekdays = (1..7).map { dow ->
            val label = listOf("一", "二", "三", "四", "五", "六", "日")[dow - 1]
            val sum = filtered.filter {
                repository.toLocalDate(it.record.happenedAt).dayOfWeek.value == dow
            }.sumOf { it.record.amountCents }
            WeekdayTotal("周$label", sum)
        }
        val yearReport = if (period == StatsPeriod.YEAR && type == RecordType.EXPENSE) {
            val topCat = byCat.firstOrNull()
            val topMonth = (1..12).maxByOrNull { monthNum ->
                filtered.filter { repository.toLocalDate(it.record.happenedAt).monthValue == monthNum }
                    .sumOf { it.record.amountCents }
            }
            val topMonthCents = topMonth?.let { monthNum ->
                filtered.filter { repository.toLocalDate(it.record.happenedAt).monthValue == monthNum }
                    .sumOf { it.record.amountCents }
            } ?: 0L
            val coffee = records.filter { it.record.type == RecordType.EXPENSE && it.category.isCoffee() }
            YearReport(
                topCategory = topCat?.category?.name ?: "还没有",
                topCategoryCents = topCat?.amountCents ?: 0L,
                topMonth = if (topMonth != null && topMonthCents > 0) "${topMonth}月" else "还没有",
                topMonthCents = topMonthCents,
                lastYearCents = prevTotal,
                days = records.map { repository.toLocalDate(it.record.happenedAt) }.distinct().size,
                coffeeCount = coffee.size,
                coffeeCents = coffee.sumOf { it.record.amountCents },
            )
        } else {
            null
        }
        val drill = query.drillId?.let { id -> byCat.firstOrNull { it.category.id == id } }
        return StatsUiState(
            period = period,
            type = type,
            title = title,
            totalCents = total,
            avgCents = total / units,
            avgLabel = avgLabel,
            prevTotalCents = prevTotal,
            prevLabel = prevLabel,
            buckets = buckets,
            ranking = byCat,
            weekdays = weekdays,
            yearReport = yearReport,
            drillCategoryId = drill?.category?.id,
            drillTitle = drill?.category?.name.orEmpty(),
            drillRecords = if (drill == null) {
                emptyList()
            } else {
                filtered.filter { it.category.id == drill.category.id }
                    .sortedByDescending { it.record.happenedAt }
            },
        )
    }
}

class LedgerViewModelFactory(private val repository: LedgerRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return LedgerViewModel(repository) as T
    }
}
