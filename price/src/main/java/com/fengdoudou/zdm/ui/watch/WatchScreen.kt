package com.fengdoudou.zdm.ui.watch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.EmptyHint
import com.fengdoudou.zdm.ui.components.SoftCard
import com.fengdoudou.zdm.ui.components.WatchCard
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.toYuanLabel

@Composable
fun WatchScreen(vm: ZdmViewModel, onOpen: (Long) -> Unit) {
    val cards by vm.watching.collectAsStateWithLifecycle()
    val hits = cards.count { it.isTargetHit }
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(top = 12.dp)) {
                Text("关注", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (cards.isEmpty()) "设一个目标价，到了会提醒你" else "${cards.size} 个在看，${hits} 个已到价",
                    color = ZdmColors.Muted,
                    fontSize = 14.sp,
                )
            }
        }
        if (cards.isNotEmpty()) {
            item {
                val nowSum = cards.sumOf { it.insight?.currentCents ?: 0L }
                val goalSum = cards.sumOf { it.product.targetCents ?: it.insight?.currentCents ?: 0L }
                SoftCard {
                    Text("清单总价", fontWeight = FontWeight.SemiBold)
                    Text(
                        "按现在最低价 ${nowSum.toYuanLabel()}，按目标价 ${goalSum.toYuanLabel()}",
                        color = ZdmColors.Muted,
                        fontSize = 13.sp,
                    )
                }
            }
        }
        if (cards.isEmpty()) {
            item { EmptyHint("还没有关注", "打开一件商品，设上你愿意买的价格") }
        }
        items(cards, key = { it.product.id }) { card ->
            WatchCard(card) { onOpen(card.product.id) }
        }
    }
}
