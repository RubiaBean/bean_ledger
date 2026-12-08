package com.fengdoudou.zdm.ui.product

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.zdm.data.categoryKind
import com.fengdoudou.zdm.data.platformKind
import com.fengdoudou.zdm.domain.DealCard
import com.fengdoudou.zdm.domain.expireLabel
import com.fengdoudou.zdm.domain.faceLabel
import com.fengdoudou.zdm.domain.usable
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.HistoryChart
import com.fengdoudou.zdm.ui.components.OfferLine
import com.fengdoudou.zdm.ui.components.PriceText
import com.fengdoudou.zdm.ui.components.RedButton
import com.fengdoudou.zdm.ui.components.SectionTitle
import com.fengdoudou.zdm.ui.components.SoftCard
import com.fengdoudou.zdm.ui.components.VerdictChip
import com.fengdoudou.zdm.ui.components.fieldColors
import com.fengdoudou.zdm.ui.components.vsAverageText
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.toCentsOrNull
import com.fengdoudou.zdm.util.toDayLabel
import com.fengdoudou.zdm.util.toInputYuan
import com.fengdoudou.zdm.util.toYuanLabel

private val ranges = listOf(30 to "30天", 90 to "90天", 180 to "半年", null to "全部")

@Composable
fun ProductScreen(
    id: Long,
    vm: ZdmViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAddQuote: () -> Unit,
    onCoupons: () -> Unit,
) {
    val cards by vm.allCards.collectAsStateWithLifecycle()
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val card = cards.find { it.product.id == id }
    if (card == null) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(16.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
            Text("这件商品不在了", color = ZdmColors.Muted)
        }
        return
    }
    var days by remember { mutableStateOf<Int?>(180) }
    var askDelete by remember { mutableStateOf(false) }
    var quoteToDelete by remember { mutableStateOf<Long?>(null) }
    var showTarget by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    var showBuy by remember { mutableStateOf(false) }
    var protectPick by remember { mutableStateOf<Int?>(7) }
    val insight = card.insight
    val quotes = if (showAll) card.quotes else card.quotes.take(12)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
            Text("比价", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = onEdit) { Text("编辑", color = ZdmColors.Red) }
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.product.emoji, fontSize = 36.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.product.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${card.product.spec} · ${card.product.categoryKind.label}",
                        color = ZdmColors.Muted,
                        fontSize = 13.sp,
                    )
                }
            }
            if (card.product.note.isNotBlank()) {
                Text(card.product.note, color = ZdmColors.Ink, fontSize = 14.sp, lineHeight = 20.sp)
            }
            if (card.product.boughtCents != null && card.product.boughtAt != null) {
                SoftCard {
                    Text(
                        buildString {
                            append("已于 ${card.product.boughtAt.toDayLabel()} 入手 ${card.product.boughtCents.toYuanLabel()}")
                            card.product.protectDays?.let { append("，价保 $it 天") }
                        },
                        color = ZdmColors.Good,
                        fontWeight = FontWeight.Medium,
                    )
                    TextButton(onClick = { vm.markBought(id, null) }) { Text("取消标记", color = ZdmColors.Muted) }
                }
            }
            SoftCard {
                if (insight == null) {
                    Text("还没有价格", color = ZdmColors.Muted)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VerdictChip(insight.verdict, insight.ready)
                        if (insight.ready) Text("好价指数 ${insight.score}", color = ZdmColors.Muted, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    PriceText(insight.currentCents, 32)
                    Text(
                        "${insight.shopName} · ${insight.platformLabel}",
                        fontSize = 14.sp,
                    )
                    Text(
                        if (insight.ready) {
                            "${vsAverageText(insight.vsAveragePct)} · 比 ${insight.cheaperThanPct}% 的记录便宜"
                        } else {
                            "样本 ${insight.sampleCount} 笔"
                        },
                        color = ZdmColors.Muted,
                        fontSize = 13.sp,
                    )
                    insight.promoHint?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, color = ZdmColors.Amber, fontSize = 13.sp, lineHeight = 18.sp)
                    }
                }
            }
            card.story?.let { story ->
                val lines = listOfNotNull(story.protect, story.inflated, story.outlook, story.compared, story.promoPrices)
                if (lines.isNotEmpty()) {
                    SoftCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("购买参考", fontWeight = FontWeight.SemiBold)
                            lines.forEach { line ->
                                Text(
                                    line,
                                    color = if (line == story.protect && story.protectClaim || line == story.inflated) ZdmColors.Amber else ZdmColors.Ink,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                )
                            }
                        }
                    }
                }
            }
            if (card.offers.isNotEmpty()) {
                SectionTitle("各平台当前价")
                SoftCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val cheapest = card.offers.first().id
                        card.offers.forEach { offer ->
                            Column {
                                OfferLine(offer, cheapest = offer.id == cheapest)
                                Text(
                                    offer.recordedAt.toDayLabel() + if (offer.promoNote.isBlank()) "" else " · ${offer.promoNote}",
                                    color = ZdmColors.Muted,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 16.dp),
                                )
                            }
                        }
                        if (card.offers.size >= 2) {
                            val spread = card.offers.last().priceCents - card.offers.first().priceCents
                            Text("最贵比最便宜贵 ${spread.toYuanLabel()}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            if (card.quotes.size >= 2) {
                SectionTitle("历史到手价")
                SoftCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ranges.forEach { (value, label) ->
                                FilterChip(
                                    selected = days == value,
                                    onClick = { days = value },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ZdmColors.RedSoft,
                                        selectedLabelColor = ZdmColors.Red,
                                    ),
                                )
                            }
                        }
                        Text("每天取全网最低的那一笔", color = ZdmColors.Muted, fontSize = 12.sp)
                        HistoryChart(card.quotes, days)
                        if (insight != null) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                MiniStat("历史低", insight.historicalLow.toYuanLabel())
                                MiniStat("30天", insight.low30?.toYuanLabel() ?: "—")
                                MiniStat("90天", insight.low90?.toYuanLabel() ?: "—")
                                MiniStat("均价", insight.average.toYuanLabel())
                            }
                        }
                    }
                }
            }
            RedButton("记一笔价格", onClick = onAddQuote)
            val related = coupons.filter { it.productId == id || it.productId == null }
            SoftCard(onClick = onCoupons) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (related.isEmpty()) "券夹 · 去记一张" else "券夹 · ${related.count { it.usable() }} 张还能用", fontWeight = FontWeight.SemiBold)
                    related.filter { it.usable() }.take(3).forEach { coupon ->
                        Text("${coupon.faceLabel()} · ${coupon.expireLabel()}", color = ZdmColors.Muted, fontSize = 13.sp)
                    }
                    if (related.none { it.usable() }) {
                        Text("商品页或帖子里看到的隐藏券，贴进来就能减", color = ZdmColors.Muted, fontSize = 13.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showTarget = true }, modifier = Modifier.weight(1f)) {
                    Text(if (card.product.watching) "改目标价" else "加入关注", color = ZdmColors.Red)
                }
                TextButton(
                    onClick = {
                        if (insight?.currentCents == null) {
                            vm.toast("先记一笔价格")
                            return@TextButton
                        }
                        protectPick = card.product.protectDays ?: 7
                        showBuy = true
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("标为已买", color = ZdmColors.Red) }
            }
            if (card.quotes.isNotEmpty()) {
                SectionTitle("价格明细")
                SoftCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        quotes.forEach { quote ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${quote.recordedAt.toDayLabel()}  ${quote.platformKind.label}  ${quote.priceCents.toYuanLabel()}",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                    )
                                    val extra = listOf(quote.shopName, quote.promoNote).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (extra.isNotBlank()) Text(extra, color = ZdmColors.Muted, fontSize = 12.sp)
                                }
                                IconButton(onClick = { quoteToDelete = quote.id }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = ZdmColors.Muted)
                                }
                            }
                        }
                        if (card.quotes.size > 12) {
                            TextButton(onClick = { showAll = !showAll }) {
                                Text(if (showAll) "收起" else "更早的 ${card.quotes.size - 12} 笔", color = ZdmColors.Red)
                            }
                        }
                    }
                }
            }
            TextButton(onClick = { askDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("删除这件商品", color = ZdmColors.Muted)
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text("删除${card.product.name}？") },
            text = { Text("价格记录会一起删掉。") },
            confirmButton = {
                TextButton(onClick = {
                    askDelete = false
                    vm.deleteProduct(id, onBack)
                }) { Text("删除", color = ZdmColors.Red) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text("取消") } },
        )
    }
    quoteToDelete?.let { quoteId ->
        AlertDialog(
            onDismissRequest = { quoteToDelete = null },
            title = { Text("删除这条价格？") },
            confirmButton = {
                TextButton(onClick = {
                    quoteToDelete = null
                    vm.deleteQuote(quoteId, id)
                }) { Text("删除", color = ZdmColors.Red) }
            },
            dismissButton = { TextButton(onClick = { quoteToDelete = null }) { Text("取消") } },
        )
    }
    if (showTarget) {
        TargetDialog(
            card = card,
            onDismiss = { showTarget = false },
            onSave = { watching, target ->
                showTarget = false
                vm.setWatch(id, watching, target)
            },
        )
    }
    if (showBuy) {
        val cents = insight?.currentCents
        AlertDialog(
            onDismissRequest = { showBuy = false },
            title = { Text("记为已买") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "按现在最低价 ${cents?.toYuanLabel() ?: ""} 记入手。价保期内如果新记下的价格更低，会提醒你去申请。",
                        color = ZdmColors.Muted,
                        fontSize = 13.sp,
                    )
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(null to "不保价", 7 to "7天", 15 to "15天", 30 to "30天").forEach { (days, label) ->
                            FilterChip(
                                selected = protectPick == days,
                                onClick = { protectPick = days },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (cents != null) vm.markBought(id, cents, protectPick)
                    showBuy = false
                }) { Text("记下", color = ZdmColors.Red) }
            },
            dismissButton = { TextButton(onClick = { showBuy = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text(label, color = ZdmColors.Muted, fontSize = 11.sp)
    }
}

@Composable
private fun TargetDialog(
    card: DealCard,
    onDismiss: () -> Unit,
    onSave: (Boolean, Long?) -> Unit,
) {
    var watching by remember { mutableStateOf(card.product.watching) }
    var price by remember { mutableStateOf(card.product.targetCents?.toInputYuan().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("目标价") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("到了这个到手价，记价格时会提醒你。", color = ZdmColors.Muted, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("加入关注", modifier = Modifier.weight(1f))
                    Switch(checked = watching, onCheckedChange = { watching = it })
                }
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("目标价，可空") },
                    prefix = { Text("¥") },
                    singleLine = true,
                    colors = fieldColors(),
                )
                error?.let { Text(it, color = ZdmColors.Red, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cents = if (price.isBlank()) null else price.toCentsOrNull()
                if (price.isNotBlank() && cents == null) {
                    error = "价格格式不对"
                    return@TextButton
                }
                onSave(watching, cents)
            }) { Text("保存", color = ZdmColors.Red) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
