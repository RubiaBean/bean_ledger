package com.fengdoudou.zdm.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fengdoudou.zdm.ZdmStartup
import com.fengdoudou.zdm.data.CouponEntity
import com.fengdoudou.zdm.data.DealBooks
import com.fengdoudou.zdm.data.ProductEntity
import com.fengdoudou.zdm.data.QuoteEntity
import com.fengdoudou.zdm.data.ReminderSetting
import com.fengdoudou.zdm.data.categoryKind
import com.fengdoudou.zdm.domain.DealCard
import com.fengdoudou.zdm.domain.Verdict
import com.fengdoudou.zdm.domain.buildCards
import com.fengdoudou.zdm.domain.matches
import com.fengdoudou.zdm.reminder.ReminderNotifier
import com.fengdoudou.zdm.reminder.ReminderScheduler
import com.fengdoudou.zdm.util.toYuanLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeFilter(val label: String, val verdict: Verdict?) {
    WORTH("全部好价", null),
    LOW("史低", Verdict.HISTORIC_LOW),
    NEAR("近史低", Verdict.NEAR_LOW),
    GOOD("好价", Verdict.GOOD),
}

enum class CatalogSort(val label: String) {
    SCORE("最值得"),
    PRICE("最低价"),
    RECENT("最近记"),
}

class ZdmViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ZdmStartup.repository ?: error("好价还没准备好")

    private val _monthRemaining = MutableStateFlow<Long?>(null)
    val monthRemaining: StateFlow<Long?> = _monthRemaining.asStateFlow()

    init {
        refreshBudget()
    }

    val ready = repo.ready

    val allCards: StateFlow<List<DealCard>> = combine(
        repo.observeProducts(),
        repo.observeQuotes(),
    ) { products, quotes ->
        buildCards(products, quotes)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val coupons: StateFlow<List<CouponEntity>> = repo.observeCoupons()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val query = MutableStateFlow("")
    private val category = MutableStateFlow<String?>(null)
    private val sort = MutableStateFlow(CatalogSort.SCORE)
    private val homeFilter = MutableStateFlow(HomeFilter.WORTH)

    val queryText: StateFlow<String> = query.asStateFlow()
    val categoryName: StateFlow<String?> = category.asStateFlow()
    val catalogSort: StateFlow<CatalogSort> = sort.asStateFlow()
    val filter: StateFlow<HomeFilter> = homeFilter.asStateFlow()

    val home: StateFlow<List<DealCard>> = combine(allCards, homeFilter) { list, selected ->
        list.filter { card ->
            val insight = card.insight ?: return@filter false
            if (!insight.ready) return@filter false
            val worth = insight.verdict == Verdict.HISTORIC_LOW ||
                insight.verdict == Verdict.NEAR_LOW ||
                insight.verdict == Verdict.GOOD
            when (selected) {
                HomeFilter.WORTH -> worth
                else -> insight.verdict == selected.verdict
            }
        }.sortedByDescending { it.insight?.score ?: 0 }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val catalog: StateFlow<List<DealCard>> = combine(allCards, query, category, sort) { list, q, cat, order ->
        list.filter { it.matches(q, cat) }.sortedWith(
            when (order) {
                CatalogSort.SCORE -> compareByDescending { it.insight?.score ?: -1 }
                CatalogSort.PRICE -> compareBy { it.insight?.currentCents ?: Long.MAX_VALUE }
                CatalogSort.RECENT -> compareByDescending { it.product.updatedAt }
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val watching: StateFlow<List<DealCard>> = allCards
        .map { list ->
            list.filter { it.product.watching }
                .sortedWith(compareBy<DealCard> { !it.isTargetHit }.thenBy { it.targetGap ?: Long.MAX_VALUE })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hitCount: StateFlow<Int> = watching
        .map { list -> list.count { it.isTargetHit } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _reminder = MutableStateFlow(repo.reminder())
    val reminder: StateFlow<ReminderSetting> = _reminder.asStateFlow()

    fun cardsNow(): List<DealCard> = allCards.value

    fun setQuery(value: String) {
        query.value = value
    }

    fun setCategory(name: String?) {
        category.value = name
    }

    fun setSort(value: CatalogSort) {
        sort.value = value
    }

    fun setFilter(value: HomeFilter) {
        homeFilter.value = value
    }

    fun toast(text: String) {
        _message.value = text
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun createProduct(entity: ProductEntity, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repo.createProduct(entity)
            onDone(id)
        }
    }

    fun updateProduct(entity: ProductEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.updateProduct(entity)
            onDone()
        }
    }

    fun deleteProduct(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deleteProduct(id)
            onDone()
        }
    }

    fun setWatch(id: Long, watching: Boolean, targetCents: Long?) {
        viewModelScope.launch {
            repo.setWatch(id, watching, targetCents)
            _message.value = if (watching) "已加入关注" else "已取消关注"
        }
    }

    fun markBought(id: Long, cents: Long?, protectDays: Int? = null) {
        viewModelScope.launch {
            val card = allCards.value.find { it.product.id == id }
            val product = card?.product
            if (cents == null) {
                val cleared = repo.markBought(id, null, null, null)
                cleared?.clearedExpenseId?.let { DealBooks.current?.remove(it) }
                cleared?.clearedRefundId?.let { DealBooks.current?.remove(it) }
                _message.value = if (cleared?.clearedExpenseId != null) {
                    "已取消入手，账本里对应的收支已去掉"
                } else {
                    "已取消入手"
                }
                refreshBudget()
                return@launch
            }
            product?.ledgerRecordId?.let { DealBooks.current?.remove(it) }
            product?.ledgerRefundId?.let { DealBooks.current?.remove(it) }
            val note = listOfNotNull(
                product?.name,
                card?.insight?.platformLabel,
                card?.insight?.shopName?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            val recordId = DealBooks.current?.expense(
                categoryLabel = product?.categoryKind?.label ?: "其他",
                cents = cents,
                note = note.ifBlank { "好价入手" },
            )
            repo.markBought(id, cents, protectDays, recordId)
            refreshBudget()
            val booked = if (recordId != null) "，已记入账本" else ""
            _message.value = when {
                protectDays != null -> "已记入手 ${cents.toYuanLabel()}，价保 $protectDays 天$booked"
                else -> "已记入手 ${cents.toYuanLabel()}$booked"
            }
        }
    }

    fun bookProtectRefund(id: Long) {
        viewModelScope.launch {
            val card = allCards.value.find { it.product.id == id } ?: return@launch
            val product = card.product
            if (product.ledgerRefundId != null) {
                _message.value = "这笔价保已经记进账本"
                return@launch
            }
            val bought = product.boughtCents ?: return@launch
            val current = card.insight?.currentCents ?: return@launch
            val gap = bought - current
            if (gap <= 0L) {
                _message.value = "现价还没低于入手价"
                return@launch
            }
            val recordId = DealBooks.current?.income(gap, "价保 ${product.name}")
            if (recordId == null) {
                _message.value = "没能记进账本"
                return@launch
            }
            repo.attachRefund(id, recordId)
            refreshBudget()
            _message.value = "价保 ${gap.toYuanLabel()} 已记入账本收入"
        }
    }

    fun importPrices(text: String) {
        viewModelScope.launch {
            val result = repo.importPriceCsv(text)
            _message.value = when {
                result.added == 0 && result.skipped == 0 -> "没有识别到价格"
                result.skipped == 0 -> "已导入 ${result.added} 笔价格"
                else -> "已导入 ${result.added} 笔，跳过 ${result.skipped} 笔重复"
            }
        }
    }

    private fun refreshBudget() {
        viewModelScope.launch {
            _monthRemaining.value = DealBooks.current?.monthRemainingCents()
        }
    }

    fun saveQuote(quote: QuoteEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            val result = repo.saveQuote(quote)
            if (result == null) {
                _message.value = "商品不存在"
            } else if (result.protectNote != null) {
                _message.value = result.protectNote
            } else if (result.hitTarget && result.targetCents != null) {
                _message.value = "${result.productName} 到价了，${result.priceCents.toYuanLabel()}"
                ReminderNotifier.showHit(
                    getApplication(),
                    result.productName,
                    result.priceCents,
                    result.targetCents,
                )
            } else {
                _message.value = "价格已记下"
            }
            onDone()
        }
    }

    fun deleteQuote(id: Long, productId: Long) {
        viewModelScope.launch {
            repo.deleteQuote(id, productId)
            _message.value = "已删除这条价格"
        }
    }

    fun clearSamples() {
        viewModelScope.launch {
            repo.clearSamples()
            _message.value = "示例商品已清掉"
        }
    }

    fun restoreSamples() {
        viewModelScope.launch {
            repo.restoreSamples()
            _message.value = "示例商品已放回"
        }
    }

    fun deleteCoupon(id: Long) {
        viewModelScope.launch {
            repo.deleteCoupon(id)
            _message.value = "这张券已去掉"
        }
    }

    fun saveCoupon(entity: CouponEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.saveCoupon(entity)
            _message.value = "券已记下"
            onDone()
        }
    }

    fun setReminder(setting: ReminderSetting) {
        repo.saveReminder(setting)
        _reminder.value = setting
        ReminderScheduler.apply(getApplication(), setting.enabled, setting.hour, setting.minute)
    }
}
