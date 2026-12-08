package com.fengdoudou.zdm.ui.quote

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.zdm.data.CouponKind
import com.fengdoudou.zdm.data.QuoteEntity
import com.fengdoudou.zdm.data.ShopPlatform
import com.fengdoudou.zdm.data.kindType
import com.fengdoudou.zdm.domain.faceLabel
import com.fengdoudou.zdm.domain.parseQuickLine
import com.fengdoudou.zdm.domain.usable
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.calc.HandPricePanel
import com.fengdoudou.zdm.ui.calc.rememberHandFormState
import com.fengdoudou.zdm.ui.components.RedButton
import com.fengdoudou.zdm.ui.components.SectionTitle
import com.fengdoudou.zdm.ui.components.YuanField
import com.fengdoudou.zdm.ui.components.fieldColors
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.toCentsOrNull
import com.fengdoudou.zdm.util.toEpochMillis
import com.fengdoudou.zdm.util.toInputYuan
import com.fengdoudou.zdm.util.toLocalDate
import java.time.LocalDate

@Composable
fun QuoteScreen(
    productId: Long,
    quoteId: Long,
    vm: ZdmViewModel,
    onBack: () -> Unit,
) {
    val cards by vm.allCards.collectAsStateWithLifecycle()
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val card = cards.find { it.product.id == productId }
    val existing = card?.quotes?.find { it.id == quoteId }
    if (card == null) {
        Column(Modifier.statusBarsPadding().padding(16.dp)) {
            Text("商品不在了", color = ZdmColors.Muted)
        }
        return
    }
    var platform by remember(productId, existing?.id) {
        mutableStateOf(existing?.platform?.let { ShopPlatform.from(it) } ?: ShopPlatform.JD)
    }
    var shop by remember(productId, existing?.id) {
        mutableStateOf(existing?.shopName ?: defaultShop(existing?.platform?.let { ShopPlatform.from(it) } ?: ShopPlatform.JD))
    }
    var shopEdited by remember(productId, existing?.id) { mutableStateOf(existing != null) }
    var price by remember(productId, existing?.id) { mutableStateOf(existing?.priceCents?.toInputYuan().orEmpty()) }
    var note by remember(productId, existing?.id) { mutableStateOf(existing?.promoNote.orEmpty()) }
    var link by remember(productId, existing?.id) { mutableStateOf(existing?.url.orEmpty()) }
    var day by remember(productId, existing?.id) { mutableStateOf(existing?.recordedAt?.toLocalDate() ?: LocalDate.now()) }
    var quick by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val hand = rememberHandFormState()
    LaunchedEffect(existing?.id) {
        val list = existing?.listCents ?: return@LaunchedEffect
        if (hand.list.isEmpty()) hand.list = list.toInputYuan()
    }

    fun applyQuick() {
        val parsed = parseQuickLine(quick)
        if (parsed == null) {
            error = "没认出价格。试试点一下「京东 1499」"
            return
        }
        parsed.platform?.let {
            platform = it
            if (!shopEdited) shop = defaultShop(it)
        }
        price = parsed.cents.toInputYuan()
        if (parsed.note.isNotBlank()) note = parsed.note
        error = null
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
            Text(if (existing == null) "记价格" else "改价格", fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(card.product.name, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            if (existing == null) {
                OutlinedTextField(
                    value = quick,
                    onValueChange = { quick = it },
                    label = { Text("快速记，比如 拼多多 1469 百亿补贴") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = fieldColors(),
                    trailingIcon = {
                        TextButton(onClick = { applyQuick() }) { Text("填入", color = ZdmColors.Red) }
                    },
                )
            }
            Text("平台", color = ZdmColors.Muted, fontSize = 13.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShopPlatform.entries.forEach { item ->
                    FilterChip(
                        selected = platform == item,
                        onClick = {
                            platform = item
                            if (!shopEdited) shop = defaultShop(item)
                        },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ZdmColors.RedSoft,
                            selectedLabelColor = ZdmColors.Red,
                        ),
                    )
                }
            }
            OutlinedTextField(
                value = shop,
                onValueChange = {
                    shop = it.take(30)
                    shopEdited = true
                },
                label = { Text("店铺") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
            )
            YuanField("到手价", price) { price = it }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                label = { Text("优惠说明，可空") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("记在", color = ZdmColors.Muted)
                TextButton(onClick = { day = day.minusDays(1) }) { Text("前一天", color = ZdmColors.Red) }
                Text(day.toString(), fontWeight = FontWeight.Medium)
                TextButton(onClick = { if (day.isBefore(LocalDate.now())) day = day.plusDays(1) }) {
                    Text("后一天", color = ZdmColors.Red)
                }
            }
            OutlinedTextField(
                value = link,
                onValueChange = { link = it.take(300) },
                label = { Text("链接，可空") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
            )
            SectionTitle("算完再填")
            val saved = coupons.filter { (it.productId == productId || it.productId == null) && it.usable() }
            if (saved.isNotEmpty()) {
                Text("用已记下的券", color = ZdmColors.Muted, fontSize = 13.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    saved.forEach { coupon ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val gate = if (coupon.thresholdCents == 0L) "" else coupon.thresholdCents.toInputYuan()
                                val off = coupon.minusCents.toInputYuan()
                                when (coupon.kindType) {
                                    CouponKind.CROSS -> {
                                        hand.crossFull = gate
                                        hand.crossMinus = off
                                    }
                                    CouponKind.PACKET, CouponKind.SUBSIDY -> hand.red = off
                                    else -> {
                                        hand.couponFull = gate
                                        hand.couponMinus = off
                                    }
                                }
                                if (note.isBlank()) note = coupon.faceLabel()
                            },
                            label = { Text(coupon.faceLabel()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZdmColors.RedSoft,
                                selectedLabelColor = ZdmColors.Red,
                            ),
                        )
                    }
                }
            }
            HandPricePanel(hand) { result ->
                price = result.unitCents.toInputYuan()
                if (note.isBlank()) note = result.summary.take(80)
            }
            error?.let { Text(it, color = ZdmColors.Red, fontSize = 13.sp) }
            RedButton(if (saving) "保存中" else "保存", enabled = !saving) {
                val cents = price.toCentsOrNull()
                if (cents == null || cents <= 0) {
                    error = "填一个到手价"
                    return@RedButton
                }
                saving = true
                val listCents = hand.list.toCentsOrNull()
                vm.saveQuote(
                    QuoteEntity(
                        id = existing?.id ?: 0,
                        productId = productId,
                        platform = platform.name,
                        shopName = shop.ifBlank { defaultShop(platform) },
                        priceCents = cents,
                        listCents = listCents ?: existing?.listCents,
                        promoNote = note.trim(),
                        url = link.trim(),
                        recordedAt = if (existing == null && day == LocalDate.now()) {
                            System.currentTimeMillis()
                        } else {
                            day.toEpochMillis(20)
                        },
                    ),
                ) {
                    saving = false
                    onBack()
                }
            }
        }
    }
}

private fun defaultShop(platform: ShopPlatform): String = when (platform) {
    ShopPlatform.JD -> "京东自营"
    ShopPlatform.TMALL -> "天猫旗舰店"
    ShopPlatform.TAOBAO -> "淘宝店铺"
    ShopPlatform.PDD -> "百亿补贴"
    ShopPlatform.DOUYIN -> "抖音商城"
    ShopPlatform.SUNING -> "苏宁易购"
    ShopPlatform.OFFICIAL -> "官网"
    ShopPlatform.OTHER -> "其他店铺"
}
