package com.fengdoudou.ledger.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import com.fengdoudou.ledger.ai.AiPersonality
import com.fengdoudou.ledger.ui.LedgerViewModel
import kotlinx.coroutines.launch
import com.fengdoudou.ledger.data.CategoryTotal
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.data.YearReport
import com.fengdoudou.ledger.ui.StatsPeriod
import com.fengdoudou.ledger.ui.StatsUiState
import com.fengdoudou.ledger.ui.theme.CategoryGlyph
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.IncomeGreen
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosSectionHeader
import com.fengdoudou.ledger.ui.theme.IosSegmentedControl
import com.fengdoudou.ledger.ui.theme.LedgerRecordRow
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.PageBanner
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.toYuanString
import com.fengdoudou.ledger.util.yuanToCents
import kotlinx.coroutines.flow.StateFlow

@Composable
fun StatsScreen(
    state: StateFlow<StatsUiState>,
    onPeriod: (StatsPeriod) -> Unit,
    onType: (RecordType) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenRecord: (Long) -> Unit = {},
    onSelectCategory: (Long?) -> Unit = {},
    onSetCategoryBudget: (Long, Long) -> Unit = { _, _ -> },
    onDelete: (Long) -> Unit = {},
    viewModel: LedgerViewModel? = null,
) {
    val ui by state.collectAsStateWithLifecycle()
    val accent = if (ui.type == RecordType.EXPENSE) ExpenseRed else IncomeGreen
    var budgetTarget by remember { mutableStateOf<CategoryTotal?>(null) }
    var budgetText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val personality by viewModel?.aiPersonalityState?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(AiPersonality.HEALING) }
    var reviewText by remember { mutableStateOf("") }
    var isReviewLoading by remember { mutableStateOf(false) }

    fun refreshReview() {
        if (viewModel == null) return
        val periodName = when(ui.period) {
            StatsPeriod.WEEK -> "本周"
            StatsPeriod.MONTH -> "本月"
            StatsPeriod.YEAR -> "今年"
        }
        val typeName = if (ui.type == RecordType.EXPENSE) "支出" else "收入"
        val topCats = ui.ranking.take(3).joinToString("，") {
            "${it.category.name}: ${(it.amountCents / 100.0)}元 (${(it.percent * 100).toInt()}%)"
        }
        val summary = "$periodName $typeName 总计：${ui.totalCents / 100.0} 元。\n" +
                "对比${ui.prevLabel}：${ui.prevTotalCents / 100.0} 元。\n" +
                "主要分类排行：${topCats.ifBlank { "暂无显著开销" }}。"

        isReviewLoading = true
        scope.launch {
            val res = viewModel.generateFinancialReview(summary)
            isReviewLoading = false
            res.fold(
                onSuccess = { reviewText = it },
                onFailure = { reviewText = "绿豆管家连线失败：${it.message}" },
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg),
    ) {
        PageBanner("图表")
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            IosSegmentedControl(
                options = listOf("周", "月", "年"),
                selectedIndex = when (ui.period) {
                    StatsPeriod.WEEK -> 0
                    StatsPeriod.MONTH -> 1
                    StatsPeriod.YEAR -> 2
                },
                onSelect = {
                    onPeriod(
                        when (it) {
                            0 -> StatsPeriod.WEEK
                            1 -> StatsPeriod.MONTH
                            else -> StatsPeriod.YEAR
                        },
                    )
                },
            )
            Spacer(Modifier.height(10.dp))
            IosSegmentedControl(
                options = listOf("支出", "收入"),
                selectedIndex = if (ui.type == RecordType.EXPENSE) 0 else 1,
                onSelect = { onType(if (it == 0) RecordType.EXPENSE else RecordType.INCOME) },
            )
        }

        IosGroupedCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Outlined.ChevronLeft, "上一区间", tint = IosGreen)
                    }
                    Text(
                        ui.title,
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = Ink,
                    )
                    IconButton(onClick = onNext) {
                        Icon(Icons.Outlined.ChevronRight, "下一区间", tint = IosGreen)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("总计", color = MuteGray, fontSize = 13.sp)
                        Text(ui.totalCents.toDisplayYuan(), color = accent, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("平均", color = MuteGray, fontSize = 13.sp)
                        Text(ui.avgCents.toDisplayYuan(), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    compareLine(ui.totalCents, ui.prevTotalCents, ui.prevLabel),
                    color = MuteGray,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Spacer(Modifier.height(20.dp))
                TrendChart(ui.buckets, accent)
            }
        }

        if (viewModel != null) {
            IosGroupedCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = IosGreen,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            " 绿豆管家锐评",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = Ink,
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(IosGreenSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                personality.tag,
                                fontSize = 11.sp,
                                color = SharkGreenDark,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (isReviewLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = IosGreen,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { refreshReview() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = "换一条",
                                    tint = MuteGray,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    if (reviewText.isBlank()) "点击点评" else "换一条",
                                    color = MuteGray,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(start = 2.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    if (reviewText.isNotBlank()) {
                        Text(
                            reviewText,
                            fontSize = 13.sp,
                            color = Ink,
                            lineHeight = 19.sp,
                        )
                    } else {
                        Text(
                            "点击右上角，让【${personality.label}】的绿豆 AI 针对你这期的账单来一段犀利或温暖的点评吧 🌱",
                            fontSize = 12.sp,
                            color = MuteGray,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }
        }

        ui.yearReport?.let { report ->
            IosSectionHeader("年度回顾")
            IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    YearLine("花得最多", "${report.topCategory}  ${report.topCategoryCents.toDisplayYuan()}")
                    YearLine("最能花的月份", "${report.topMonth}  ${report.topMonthCents.toDisplayYuan()}")
                    YearLine("记账天数", "${report.days} 天")
                    if (report.coffeeCount > 0) {
                        YearLine("咖啡", "${report.coffeeCount} 杯  ${report.coffeeCents.toDisplayYuan()}")
                    }
                    YearLine("对比去年", yearCompare(ui.totalCents, report.lastYearCents))
                }
            }
        }

        IosSectionHeader("星期几习惯")
        IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("这个区间里，哪天最容易出手", color = MuteGray, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                TrendChart(ui.weekdays.map { it.label to it.amountCents }, accent)
                val peak = ui.weekdays.maxByOrNull { it.amountCents }
                if (peak != null && peak.amountCents > 0) {
                    Text(
                        "${peak.label}最能花，一共 ${peak.amountCents.toDisplayYuan()}",
                        color = MuteGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }

        IosSectionHeader("分类排行")
        IosGroupedCard(Modifier.padding(horizontal = 16.dp).padding(bottom = if (ui.drillRecords.isEmpty()) 24.dp else 8.dp)) {
            if (ui.ranking.isEmpty()) {
                Text(
                    "这个区间还没有数据",
                    color = MuteGray,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(20.dp),
                )
            } else {
                ui.ranking.forEachIndexed { index, item ->
                    if (index > 0) IosRowDivider()
                    RankingRow(
                        item = item,
                        selected = item.category.id == ui.drillCategoryId,
                        onClick = { onSelectCategory(item.category.id) },
                        onLongPress = {
                            budgetTarget = item
                            budgetText = if (item.budgetCents > 0) item.budgetCents.toYuanString() else ""
                        },
                    )
                }
            }
        }

        if (ui.drillRecords.isNotEmpty()) {
            IosSectionHeader("${ui.drillTitle} · ${ui.drillRecords.size} 笔")
            IosGroupedCard(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                ui.drillRecords.forEachIndexed { index, item ->
                    LedgerRecordRow(
                        item = item,
                        onOpen = onOpenRecord,
                        onLongPress = { onDelete(item.record.id) },
                        showDivider = index != ui.drillRecords.lastIndex,
                    )
                }
            }
        }
        Spacer(Modifier.height(80.dp))
        }
    }

    budgetTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { budgetTarget = null },
            title = { Text("${item.category.name}月度预算", fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                    label = { Text("每月预算（元），空着就是不设") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SharkGreen,
                        focusedLabelColor = SharkGreen,
                        cursorColor = SharkGreen,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetCategoryBudget(item.category.id, budgetText.yuanToCents() ?: 0L)
                    budgetTarget = null
                }) { Text("保存", color = SharkGreenDark, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { budgetTarget = null }) { Text("取消", color = SharkGreenDark) }
            },
        )
    }
}

@Composable
private fun YearLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MuteGray, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RankingRow(
    item: CategoryTotal,
    selected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .background(if (selected) IosGreenSoft else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryGlyph(item.category, size = 32.dp)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(item.category.name, fontSize = 17.sp, color = Ink)
            LinearProgressIndicator(
                progress = { item.percent },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = IosGreen,
                trackColor = IosFill,
            )
            if (item.budgetCents > 0) {
                val over = item.amountCents > item.budgetCents
                Text(
                    "预算 ${item.budgetCents.toDisplayYuan()} · 已花 ${item.amountCents.toDisplayYuan()}",
                    color = if (over) ExpenseRed else MuteGray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 10.dp)) {
            Text(item.amountCents.toDisplayYuan(), fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Ink)
            Text("${(item.percent * 100).toInt()}%", color = MuteGray, fontSize = 13.sp)
        }
    }
}

@Composable
private fun TrendChart(buckets: List<Pair<String, Long>>, color: Color) {
    val max = buckets.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val showLabels = buckets.size <= 12
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        buckets.forEach { (label, value) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight((value.toFloat() / max).coerceAtLeast(0.02f))
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        .background(if (value == 0L) IosGreenSoft else color),
                )
                if (showLabels) {
                    Text(label, fontSize = 9.sp, color = MuteGray, maxLines = 1)
                }
            }
        }
    }
}

private fun compareLine(current: Long, previous: Long, label: String): String {
    if (current == 0L && previous == 0L) return "和${label}一样，都还没动"
    if (previous == 0L) return "这是新区间，${label}没有可比数据"
    val delta = current - previous
    val pct = ((kotlin.math.abs(delta).toDouble() / previous) * 100).toInt()
    val amount = kotlin.math.abs(delta).toYuanString()
    return if (delta > 0) "比${label}多 $amount（+$pct%）" else "比${label}少 $amount（-$pct%）"
}

private fun yearCompare(current: Long, lastYear: Long): String {
    if (lastYear == 0L) return "去年还没有账"
    val delta = current - lastYear
    val pct = ((kotlin.math.abs(delta).toDouble() / lastYear) * 100).toInt()
    val amount = kotlin.math.abs(delta).toYuanString()
    return if (delta > 0) "多花 $amount（+$pct%）" else "少花 $amount（-$pct%）"
}
