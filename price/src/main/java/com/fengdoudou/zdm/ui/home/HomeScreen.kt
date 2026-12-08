package com.fengdoudou.zdm.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.zdm.domain.DealCard
import com.fengdoudou.zdm.domain.PromoCalendar
import com.fengdoudou.zdm.ui.HomeFilter
import com.fengdoudou.zdm.ui.ZdmViewModel
import com.fengdoudou.zdm.ui.components.EmptyHint
import com.fengdoudou.zdm.ui.components.HomeDealCard
import com.fengdoudou.zdm.ui.theme.ZdmColors

@Composable
fun HomeScreen(vm: ZdmViewModel, onOpen: (Long) -> Unit) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    val cards by vm.home.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val banner = PromoCalendar.banner()
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("绿豆好价", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = ZdmColors.Ink)
                Text(
                    when {
                        !ready -> "正在准备示例商品"
                        cards.isEmpty() -> "最近没有明显好价"
                        else -> "现在有 ${cards.size} 个值得看"
                    },
                    color = ZdmColors.Muted,
                    fontSize = 14.sp,
                )
                if (banner != null) {
                    Text(banner, color = ZdmColors.Red, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                }
            }
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HomeFilter.entries.forEach { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { vm.setFilter(item) },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ZdmColors.RedSoft,
                            selectedLabelColor = ZdmColors.Red,
                        ),
                    )
                }
            }
        }
        if (ready && cards.isEmpty()) {
            item {
                EmptyHint(
                    title = "没有进入好价的商品",
                    body = "去比价里看看，或者把目标价设低一点再等",
                )
            }
        }
        items(cards, key = { it.product.id }) { card: DealCard ->
            HomeDealCard(card) { onOpen(card.product.id) }
        }
    }
}
