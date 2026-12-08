package com.fengdoudou.zdm.ui.bundle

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.PriceText
import com.fengdoudou.zdm.ui.components.SoftCard
import com.fengdoudou.zdm.ui.components.YuanField
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.toOptionalCents
import com.fengdoudou.zdm.util.toYuanLabel

@Composable
fun BundleScreen(vm: ZdmViewModel, onBack: () -> Unit) {
    val cards by vm.allCards.collectAsStateWithLifecycle()
    val priced = cards.filter { it.insight != null }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var seeded by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf("") }
    var minus by remember { mutableStateOf("") }
    var extra by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf(false) }

    LaunchedEffect(priced.map { it.product.id }) {
        if (!seeded && priced.isNotEmpty()) {
            selected = priced.filter { it.product.watching }.map { it.product.id }.toSet()
            seeded = true
        }
    }

    val chosen = priced.filter { it.product.id in selected }
    val goods = chosen.sumOf { it.insight?.currentCents ?: 0L } + (extra.toOptionalCents() ?: 0L)
    val gate = full.toOptionalCents()
    val offEach = minus.toOptionalCents()
    val discount = if (gate == null || offEach == null) 0L else stackOff(goods, gate, offEach, repeat)
    val pay = (goods - discount).coerceAtLeast(0)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回") }
            Text("凑单", fontWeight = FontWeight.SemiBold)
        }
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("用你记下的最低价拼一单，看满减还差多少。", color = ZdmColors.Muted, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                YuanField("满", full, Modifier.weight(1f)) { full = it }
                YuanField("减", minus, Modifier.weight(1f)) { minus = it }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("按每满计算", modifier = Modifier.weight(1f))
                Switch(checked = repeat, onCheckedChange = { repeat = it })
            }
            YuanField("临时再加一件，可空", extra) { extra = it }
            SoftCard {
                Text("这单到手", color = ZdmColors.Muted, fontSize = 12.sp)
                PriceText(pay)
                Text(
                    when {
                        gate == null || offEach == null || gate == 0L -> "还没填满减"
                        goods >= gate -> "已满，减 ${discount.toYuanLabel()}"
                        else -> "还差 ${(gate - goods).toYuanLabel()} 才满"
                    },
                    fontSize = 13.sp,
                )
                Text("${chosen.size} 件，标价合计 ${goods.toYuanLabel()}", color = ZdmColors.Muted, fontSize = 12.sp)
            }
            priced.forEach { card ->
                val insight = card.insight ?: return@forEach
                SoftCard(onClick = {
                    selected = if (card.product.id in selected) selected - card.product.id else selected + card.product.id
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = card.product.id in selected, onCheckedChange = null)
                        Text(card.product.emoji, modifier = Modifier.padding(horizontal = 8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(card.product.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text(insight.platformLabel, color = ZdmColors.Muted, fontSize = 12.sp)
                        }
                        Text(insight.currentCents.toYuanLabel(), fontWeight = FontWeight.SemiBold, color = ZdmColors.Red)
                    }
                }
            }
            if (priced.isEmpty()) {
                Text("先记几笔价格，才能凑单。", color = ZdmColors.Muted, modifier = Modifier.padding(vertical = 24.dp))
            }
        }
    }
}

private fun stackOff(total: Long, full: Long, minus: Long, repeat: Boolean): Long {
    if (full <= 0 || minus <= 0 || total < full) return 0
    val times = if (repeat) total / full else 1
    return (times * minus).coerceAtMost(total)
}
