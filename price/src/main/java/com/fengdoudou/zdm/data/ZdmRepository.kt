package com.fengdoudou.zdm.data

import androidx.room.withTransaction
import com.fengdoudou.zdm.domain.DealCard
import com.fengdoudou.zdm.domain.buildCards
import com.fengdoudou.zdm.domain.protectLine
import com.fengdoudou.zdm.util.toLocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

data class SaveQuoteResult(
    val hitTarget: Boolean,
    val productName: String,
    val priceCents: Long,
    val targetCents: Long?,
    val protectNote: String? = null,
)

data class BoughtMark(
    val clearedExpenseId: Long?,
    val clearedRefundId: Long?,
)

data class PriceImportResult(
    val added: Int,
    val skipped: Int,
)

data class WatchSummary(
    val watching: Int,
    val hitCount: Int,
    val waitingCount: Int,
    val hitNames: List<String>,
)

class ZdmRepository(
    private val db: AppDatabase,
    private val prefs: ZdmPrefs,
) {
    private val products = db.productDao()
    private val quotes = db.quoteDao()
    private val coupons = db.couponDao()
    private val seedLock = Mutex()

    val ready = MutableStateFlow(false)

    fun observeProducts(): Flow<List<ProductEntity>> = products.observeAll()

    fun observeQuotes(): Flow<List<QuoteEntity>> = quotes.observeAll()

    fun observeCoupons(): Flow<List<CouponEntity>> = coupons.observeAll()

    fun reminder(): ReminderSetting = ReminderSetting(
        enabled = prefs.reminderEnabled(),
        hour = prefs.reminderHour(),
        minute = prefs.reminderMinute(),
    )

    fun saveReminder(setting: ReminderSetting) {
        prefs.setReminder(setting.enabled, setting.hour, setting.minute)
    }

    suspend fun seedIfNeeded() {
        seedLock.withLock {
            try {
                if (!prefs.seeded()) {
                    if (products.count() == 0) {
                        insertSamples(onlyMissing = false)
                    }
                    prefs.setSeeded()
                }
            } finally {
                ready.value = true
            }
        }
    }

    suspend fun restoreSamples() {
        seedLock.withLock {
            insertSamples(onlyMissing = true)
        }
    }

    suspend fun clearSamples() {
        coupons.deleteSampleCoupons()
        quotes.deleteSampleQuotes()
        products.deleteSamples()
    }

    suspend fun createProduct(entity: ProductEntity): Long {
        val now = System.currentTimeMillis()
        return products.insert(
            entity.copy(
                id = 0,
                sample = false,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun updateProduct(entity: ProductEntity) {
        products.update(entity.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProduct(id: Long) {
        quotes.deleteForProduct(id)
        products.deleteById(id)
    }

    suspend fun setWatch(id: Long, watching: Boolean, targetCents: Long?) {
        val product = products.get(id) ?: return
        products.update(
            product.copy(
                watching = watching,
                targetCents = targetCents,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun markBought(id: Long, cents: Long?, protectDays: Int?, ledgerRecordId: Long?): BoughtMark? {
        val product = products.get(id) ?: return null
        val clearing = cents == null
        products.update(
            product.copy(
                boughtCents = cents,
                boughtAt = if (clearing) null else System.currentTimeMillis(),
                protectDays = if (clearing) null else protectDays,
                ledgerRecordId = if (clearing) null else ledgerRecordId,
                ledgerRefundId = null,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        return BoughtMark(
            clearedExpenseId = if (clearing) product.ledgerRecordId else null,
            clearedRefundId = if (clearing) product.ledgerRefundId else null,
        )
    }

    suspend fun attachRefund(id: Long, recordId: Long) {
        val product = products.get(id) ?: return
        products.update(
            product.copy(
                ledgerRefundId = recordId,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun importPriceCsv(text: String): PriceImportResult {
        val rows = parsePriceCsv(text)
        if (rows.isEmpty()) return PriceImportResult(0, 0)
        var added = 0
        var skipped = 0
        db.withTransaction {
            val productIds = products.snapshot().associate { (it.name to it.spec) to it.id }.toMutableMap()
            val seen = quotes.snapshot()
                .map { QuoteKey(it.productId, it.platform, it.recordedAt, it.priceCents) }
                .toMutableSet()
            for (row in rows) {
                val key = row.name to row.spec
                val productId = productIds[key] ?: createProduct(
                    ProductEntity(
                        name = row.name,
                        spec = row.spec,
                        category = row.category.name,
                        emoji = row.category.emoji,
                        note = "",
                        targetCents = null,
                        watching = false,
                        boughtCents = null,
                        boughtAt = null,
                        sample = false,
                        createdAt = 0,
                        updatedAt = 0,
                    ),
                ).also { productIds[key] = it }
                val quoteKey = QuoteKey(productId, row.platform.name, row.recordedAt, row.priceCents)
                if (!seen.add(quoteKey)) {
                    skipped += 1
                    continue
                }
                quotes.insert(
                    QuoteEntity(
                        productId = productId,
                        platform = row.platform.name,
                        shopName = row.shopName,
                        priceCents = row.priceCents,
                        listCents = row.listCents,
                        promoNote = row.promoNote,
                        url = "",
                        recordedAt = row.recordedAt,
                    ),
                )
                added += 1
            }
        }
        return PriceImportResult(added, skipped)
    }

    suspend fun saveQuote(quote: QuoteEntity): SaveQuoteResult? {
        val product = products.get(quote.productId) ?: return null
        if (quote.id == 0L) quotes.insert(quote) else quotes.update(quote)
        products.update(product.copy(updatedAt = System.currentTimeMillis()))
        val target = product.targetCents
        val hit = product.watching && target != null && quote.priceCents <= target
        val protect = protectLine(product, quote.priceCents, LocalDate.now())
        return SaveQuoteResult(hit, product.name, quote.priceCents, target, protect?.takeIf { it.second }?.first)
    }

    suspend fun deleteQuote(id: Long, productId: Long) {
        quotes.deleteById(id)
        val product = products.get(productId) ?: return
        products.update(product.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun watchSummary(): WatchSummary {
        val cards = buildCards(products.snapshot(), quotes.snapshot()).filter { it.product.watching }
        val hits = cards.filter { it.isTargetHit }
        return WatchSummary(
            watching = cards.size,
            hitCount = hits.size,
            waitingCount = cards.size - hits.size,
            hitNames = hits.map { it.product.name },
        )
    }

    suspend fun expiringCouponTitles(withinDays: Int = 3): List<String> {
        val today = LocalDate.now()
        val last = today.plusDays(withinDays.toLong())
        return coupons.snapshot().mapNotNull { coupon ->
            val end = coupon.expireAt?.toLocalDate() ?: return@mapNotNull null
            if (end.isBefore(today) || end.isAfter(last)) null else coupon.title
        }
    }

    suspend fun protectClaimNames(): List<String> =
        buildCards(products.snapshot(), quotes.snapshot())
            .filter { it.story?.protectClaim == true }
            .map { it.product.name }

    suspend fun saveCoupon(entity: CouponEntity): Long = coupons.insert(entity.copy(id = 0))

    suspend fun deleteCoupon(id: Long) {
        coupons.deleteById(id)
    }

    suspend fun exportCards(): List<DealCard> = buildCards(products.snapshot(), quotes.snapshot())

    private suspend fun insertSamples(onlyMissing: Boolean) {
        val today = LocalDate.now()
        val existing = products.snapshot().map { it.name }.toSet()
        val now = System.currentTimeMillis()
        db.withTransaction {
            for (item in SeedCatalog.items) {
                if (onlyMissing && item.name in existing) continue
                val productId = products.insert(
                    ProductEntity(
                        name = item.name,
                        spec = item.spec,
                        category = item.category.name,
                        emoji = item.emoji,
                        note = item.note,
                        targetCents = item.targetCents,
                        watching = item.watching,
                        boughtCents = null,
                        boughtAt = null,
                        sample = true,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                quotes.insertAll(SeedCatalog.quotesFor(productId, item, today))
            }
        }
    }
}
