package com.fengdoudou.zdm.ui.coupon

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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import com.fengdoudou.zdm.data.CouponEntity
import com.fengdoudou.zdm.data.CouponKind
import com.fengdoudou.zdm.data.ShopPlatform
import com.fengdoudou.zdm.data.kindType
import com.fengdoudou.zdm.domain.PromoCalendar
import com.fengdoudou.zdm.domain.expireLabel
import com.fengdoudou.zdm.domain.faceLabel
import com.fengdoudou.zdm.domain.parseCouponLine
import com.fengdoudou.zdm.domain.usable
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.RedButton
import com.fengdoudou.zdm.ui.components.SectionTitle
import com.fengdoudou.zdm.ui.components.SoftCard
import com.fengdoudou.zdm.ui.components.YuanField
import com.fengdoudou.zdm.ui.components.fieldColors
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.toCentsOrNull
import com.fengdoudou.zdm.util.toEpochMillis
import com.fengdoudou.zdm.util.toInputYuan
import java.time.LocalDate

private enum class ExpirePick(val label: String) { NONE("不设"), WEEK("7天"), MONTH("30天"), PROMO("下次大促") }

@Composable
fun CouponClipScreen(
    productId: Long?,
    vm: ZdmViewModel,
    onBack: () -> Unit,
) {
    val cards by vm.allCards.collectAsStateWithLifecycle()
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val locked = cards.find { it.product.id == productId }
    var boundId by remember(productId) { mutableStateOf(productId) }
    var quick by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(CouponKind.SHOP) }
    var platform by remember { mutableStateOf(ShopPlatform.JD) }
    var threshold by remember { mutableStateOf("") }
    var minus by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var expire by remember { mutableStateOf(ExpirePick.NONE) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<Long?>(null) }

    val visible = coupons
        .filter { coupon ->
            if (productId == null) true
            else coupon.productId == productId || coupon.productId == null
        }
        .sortedWith(compareBy<CouponEntity> { !it.usable() }.thenBy { it.expireAt ?: Long.MAX_VALUE })

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
            Text(if (locked == null) "券夹" else "${locked.product.name} 的券", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "购物党、慢慢买能直接搜隐藏券，靠的是它们自己的券库。这里没有那条接口。你在商品页或帖子里看到的券，贴进来就能算进到手价。",
                color = ZdmColors.Muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            OutlinedTextField(
                value = quick,
                onValueChange = { quick = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("例如 店铺券满200减30 11月11日") },
                singleLine = true,
                colors = fieldColors(),
                trailingIcon = {
                    TextButton(onClick = {
                        val parsed = parseCouponLine(quick)
                        if (parsed == null) {
                            error = "没认出券。试一下「满200减30」或「无门槛15元红包」"
                        } else {
                            kind = parsed.kind
                            threshold = if (parsed.thresholdCents == 0L) "" else parsed.thresholdCents.toInputYuan()
                            minus = parsed.minusCents.toInputYuan()
                            if (parsed.expireAt != null) expire = ExpirePick.PROMO
                            error = null
                        }
                    }) { Text("识别", color = ZdmColors.Red) }
                },
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CouponKind.entries.forEach { item ->
                    FilterChip(
                        selected = kind == item,
                        onClick = { kind = item },
                        label = { Text(item.label) },
                        colors = chipColors(),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YuanField("门槛，空着就是无门槛", threshold, Modifier.weight(1f)) { threshold = it }
                YuanField("减多少", minus, Modifier.weight(1f)) { minus = it }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShopPlatform.entries.forEach { item ->
                    FilterChip(
                        selected = platform == item,
                        onClick = { platform = item },
                        label = { Text(item.label) },
                        colors = chipColors(),
                    )
                }
            }
            if (productId == null) {
                Text("记在哪件商品上", color = ZdmColors.Muted, fontSize = 13.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = boundId == null, onClick = { boundId = null }, label = { Text("不绑定") }, colors = chipColors())
                    cards.forEach { card ->
                        FilterChip(
                            selected = boundId == card.product.id,
                            onClick = { boundId = card.product.id },
                            label = { Text(card.product.name, maxLines = 1) },
                            colors = chipColors(),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpirePick.entries.forEach { item ->
                    FilterChip(
                        selected = expire == item,
                        onClick = { expire = item },
                        label = { Text(item.label) },
                        colors = chipColors(),
                    )
                }
            }
            OutlinedTextField(
                value = link,
                onValueChange = { link = it.take(300) },
                label = { Text("领券链接，可空") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
            )
            error?.let { Text(it, color = ZdmColors.Red, fontSize = 13.sp) }
            RedButton("记下这张券") {
                val off = minus.toCentsOrNull()
                val gate = if (threshold.isBlank()) 0L else threshold.toCentsOrNull()
                if (off == null || off <= 0 || gate == null) {
                    error = "填一下减多少。门槛可以空着"
                    return@RedButton
                }
                val parsed = parseCouponLine(quick)
                val expireAt = when (expire) {
                    ExpirePick.NONE -> null
                    ExpirePick.WEEK -> LocalDate.now().plusDays(7).toEpochMillis(23)
                    ExpirePick.MONTH -> LocalDate.now().plusDays(30).toEpochMillis(23)
                    ExpirePick.PROMO -> parsed?.expireAt ?: PromoCalendar.next()?.date?.toEpochMillis(23)
                }
                val face = if (gate == 0L) "无门槛" else "满${gate.toInputYuan()}减${off.toInputYuan()}"
                vm.saveCoupon(
                    CouponEntity(
                        productId = boundId,
                        title = "${kind.label} $face",
                        platform = platform.name,
                        kind = kind.name,
                        thresholdCents = gate,
                        minusCents = off,
                        link = link.trim(),
                        note = quick.trim(),
                        expireAt = expireAt,
                        createdAt = System.currentTimeMillis(),
                    ),
                ) {
                    quick = ""
                    threshold = ""
                    minus = ""
                    link = ""
                    error = null
                }
            }
            SectionTitle(if (visible.isEmpty()) "还没有券" else "已记下 ${visible.size} 张")
            visible.forEach { coupon ->
                val owner = cards.find { it.product.id == coupon.productId }?.product?.name ?: "通用"
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(coupon.faceLabel(), fontWeight = FontWeight.SemiBold)
                            Text(
                                "${coupon.kindType.label} · ${ShopPlatform.from(coupon.platform).label} · $owner · ${coupon.expireLabel()}",
                                color = if (coupon.usable()) ZdmColors.Muted else ZdmColors.Red,
                                fontSize = 12.sp,
                            )
                        }
                        IconButton(onClick = { pendingDelete = coupon.id }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = ZdmColors.Muted)
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("去掉这张券？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    vm.deleteCoupon(id)
                }) { Text("去掉", color = ZdmColors.Red) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = ZdmColors.RedSoft,
    selectedLabelColor = ZdmColors.Red,
)
