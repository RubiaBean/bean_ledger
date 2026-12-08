package com.fengdoudou.zdm.ui.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fengdoudou.zdm.domain.HandPrice
import com.fengdoudou.zdm.domain.HandPriceInput
import com.fengdoudou.zdm.domain.HandPriceResult
import com.fengdoudou.zdm.ui.components.PriceText
import com.fengdoudou.zdm.ui.components.SoftCard
import com.fengdoudou.zdm.ui.components.YuanField
import com.fengdoudou.zdm.ui.components.fieldColors
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.toCentsOrNull
import com.fengdoudou.zdm.util.toOptionalCents
import com.fengdoudou.zdm.util.toYuanLabel

class HandFormState {
    var list by mutableStateOf("")
    var qty by mutableStateOf("1")
    var instant by mutableStateOf("")
    var shopFull by mutableStateOf("")
    var shopMinus by mutableStateOf("")
    var shopRepeat by mutableStateOf(false)
    var couponFull by mutableStateOf("")
    var couponMinus by mutableStateOf("")
    var crossFull by mutableStateOf("")
    var crossMinus by mutableStateOf("")
    var red by mutableStateOf("")

    fun result(): HandPriceResult? {
        val listCents = list.toCentsOrNull() ?: return null
        val count = qty.toIntOrNull()?.takeIf { it in 1..99 } ?: return null
        val input = HandPriceInput(
            listCents = listCents,
            qty = count,
            instantOffCents = instant.toOptionalCents() ?: return null,
            shopFullCents = shopFull.toOptionalCents() ?: return null,
            shopMinusCents = shopMinus.toOptionalCents() ?: return null,
            shopRepeat = shopRepeat,
            couponFullCents = couponFull.toOptionalCents() ?: return null,
            couponMinusCents = couponMinus.toOptionalCents() ?: return null,
            crossFullCents = crossFull.toOptionalCents() ?: return null,
            crossMinusCents = crossMinus.toOptionalCents() ?: return null,
            redPacketCents = red.toOptionalCents() ?: return null,
        )
        return HandPrice.calculate(input)
    }
}

@Composable
fun HandPricePanel(
    state: HandFormState,
    onApply: ((HandPriceResult) -> Unit)? = null,
) {
    val result = state.result()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "顺序：标价 → 官方立减 → 店铺满减 → 店铺券 → 跨店满减 → 红包。和结算页可能差几块。",
            color = ZdmColors.Muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        YuanField("标价", state.list) { state.list = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.qty,
                onValueChange = { state.qty = it.filter { ch -> ch.isDigit() }.take(2) },
                label = { Text("数量") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = fieldColors(),
            )
            YuanField("每件立减", state.instant, Modifier.weight(1f)) { state.instant = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YuanField("店铺满", state.shopFull, Modifier.weight(1f)) { state.shopFull = it }
            YuanField("减", state.shopMinus, Modifier.weight(1f)) { state.shopMinus = it }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("店铺优惠按每满计算", modifier = Modifier.weight(1f), fontSize = 14.sp)
            Switch(checked = state.shopRepeat, onCheckedChange = { state.shopRepeat = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YuanField("券门槛，0 为无门槛", state.couponFull, Modifier.weight(1f)) { state.couponFull = it }
            YuanField("券面额", state.couponMinus, Modifier.weight(1f)) { state.couponMinus = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YuanField("跨店满", state.crossFull, Modifier.weight(1f)) { state.crossFull = it }
            YuanField("减", state.crossMinus, Modifier.weight(1f)) { state.crossMinus = it }
        }
        YuanField("红包", state.red) { state.red = it }
        SoftCard {
            if (result == null) {
                Text(if (state.list.isBlank()) "先填标价" else "有一栏金额格式不对", color = ZdmColors.Muted)
            } else {
                Text("单件到手", color = ZdmColors.Muted, fontSize = 12.sp)
                PriceText(result.unitCents)
                Text(
                    "共 ${result.payCents.toYuanLabel()} · 省 ${result.savedCents.toYuanLabel()}",
                    fontSize = 13.sp,
                )
                result.steps.forEach { step ->
                    Text(step, color = ZdmColors.Muted, fontSize = 12.sp, lineHeight = 16.sp)
                }
                if (onApply != null) {
                    TextButton(onClick = { onApply(result) }) {
                        Text("填入到手价", color = ZdmColors.Red, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun rememberHandFormState(): HandFormState = remember { HandFormState() }

@Composable
fun CalcBody(state: HandFormState = rememberHandFormState()) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        HandPricePanel(state)
    }
}
