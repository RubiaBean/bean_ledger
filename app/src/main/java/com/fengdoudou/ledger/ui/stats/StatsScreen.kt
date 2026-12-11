package com.fengdoudou.ledger.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.ai.AiPersonality
import com.fengdoudou.ledger.data.CategoryTotal
import com.fengdoudou.ledger.data.ChartBucket
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.StatsPeriod
import com.fengdoudou.ledger.ui.StatsUiState
import com.fengdoudou.ledger.ui.theme.CategoryGlyph
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.IncomeGreen
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosFilledTextField
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosHairline
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosSectionHeader
import com.fengdoudou.ledger.ui.theme.IosSegmentedControl
import com.fengdoudou.ledger.ui.theme.LedgerRecordRow
import com.fengdoudou.ledger.ui.theme.LineGray
import com.fengdoudou.ledger.ui.theme.LocalHideAmounts
import com.fengdoudou.ledger.ui.theme.LocalLedgerPalette
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.PageBanner
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.MaskedYuan
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.toYuanString
import com.fengdoudou.ledger.util.yuanToCents
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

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
    var pendingDelete by remember { mutableStateOf<RecordWithCategory?>(null) }
    val scope = rememberCoroutineScope()
    val personality by viewModel?.aiPersonalityState?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(AiPersonality.HEALING) }
    var reviewText by remember { mutableStateOf("") }
    var isReviewLoading by remember { mutableStateOf(false) }

    LaunchedEffect(ui.period, ui.type, ui.title) {
        reviewText = ""
    }

    fun refreshReview() {
        if (viewModel == null) return
        val periodName = when (ui.period) {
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

            IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.ChevronLeft, "上一区间", tint = IosGreen)
                        }
                        Text(
                            ui.title,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = Ink,
                        )
                        IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.ChevronRight, "下一区间", tint = IosGreen)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("总计", color = MuteGray, fontSize = 13.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(ui.totalCents.toDisplayYuan(), color = accent, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(ui.avgLabel, color = MuteGray, fontSize = 13.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(ui.avgCents.toDisplayYuan(), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text(
                        compareLine(ui.totalCents, ui.prevTotalCents, ui.prevLabel, LocalHideAmounts.current),
                        color = MuteGray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    TrendChart(
                        buckets = ui.buckets,
                        color = accent,
                        avgCents = ui.avgCents,
                        avgLabel = ui.avgLabel,
                        unitHint = when (ui.period) {
                            StatsPeriod.WEEK, StatsPeriod.MONTH -> "日"
                            StatsPeriod.YEAR -> "月"
                        },
                    )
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
                                    fontSize = 12.sp,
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
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Outlined.Refresh,
                                        contentDescription = "换一条",
                                        tint = IosGreen,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        if (reviewText.isBlank()) "点击点评" else "换一条",
                                        color = IosGreen,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(start = 3.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        if (reviewText.isNotBlank()) {
                            Text(
                                reviewText,
                                fontSize = 13.sp,
                                color = Ink,
                                lineHeight = 19.sp,
                            )
                        } else {
                            Text(
                                "点右上角，让【${personality.label}】绿豆 AI 针对本期账单来一段点评",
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
                        YearLine("对比去年", yearCompare(ui.totalCents, report.lastYearCents, LocalHideAmounts.current))
                    }
                }
            }

            IosSectionHeader("星期几习惯")
            IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("这个区间里，哪天最容易出手", color = MuteGray, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    TrendChart(
                        buckets = ui.weekdays.map {
                            ChartBucket(
                                axisLabel = it.label,
                                detailLabel = it.label,
                                amountCents = it.amountCents,
                            )
                        },
                        color = accent,
                        avgCents = 0L,
                        avgLabel = "",
                    )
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 18.dp, end = 20.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "分类排行",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MuteGray,
                    modifier = Modifier.weight(1f),
                )
                if (ui.ranking.isNotEmpty()) {
                    Text(
                        if (ui.period == StatsPeriod.MONTH) "点按看明细，长按设预算" else "点按看明细",
                        fontSize = 12.sp,
                        color = MuteGray,
                    )
                }
            }

            IosGroupedCard(
                Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = if (ui.drillRecords.isEmpty()) 24.dp else 8.dp),
            ) {
                if (ui.ranking.isEmpty()) {
                    Text(
                        "这个区间还没有数据",
                        color = MuteGray,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(20.dp),
                    )
                } else {
                    CategoryDonutChart(
                        ranking = ui.ranking,
                        totalCents = ui.totalCents,
                        type = ui.type,
                        selectedCategoryId = ui.drillCategoryId,
                        onSelectCategory = onSelectCategory,
                    )
                    IosHairline()
                    ui.ranking.forEachIndexed { index, item ->
                        if (index > 0) IosRowDivider(startInset = 60.dp)
                        RankingRow(
                            item = item,
                            selected = item.category.id == ui.drillCategoryId,
                            onClick = { onSelectCategory(item.category.id) },
                            onLongPress = if (ui.period == StatsPeriod.MONTH && ui.type == RecordType.EXPENSE) {
                                {
                                    budgetTarget = item
                                    budgetText = if (item.budgetCents > 0) item.budgetCents.toYuanString() else ""
                                }
                            } else {
                                null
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
                            onLongPress = { pendingDelete = it },
                            showDivider = index != ui.drillRecords.lastIndex,
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    pendingDelete?.let { item ->
        val masked = LocalHideAmounts.current
        IosConfirmDialog(
            title = "删除这笔账？",
            message = "${item.category.name}  ${if (masked) MaskedYuan else "¥${item.record.amountCents.toYuanString()}"}",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { pendingDelete = null },
            onConfirm = {
                onDelete(item.record.id)
                pendingDelete = null
            },
        )
    }

    budgetTarget?.let { item ->
        IosConfirmDialog(
            title = "${item.category.name}月度预算",
            confirmLabel = "保存",
            onDismiss = { budgetTarget = null },
            onConfirm = {
                onSetCategoryBudget(item.category.id, budgetText.yuanToCents() ?: 0L)
                budgetTarget = null
            },
            content = {
                IosFilledTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                    placeholder = "每月预算（元），留空则不设",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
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
    onLongPress: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .background(if (selected) IosGreenSoft else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryGlyph(item.category, size = 32.dp)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(item.category.name, fontSize = 16.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text(item.amountCents.toDisplayYuan(), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Ink)
            Text("${(item.percent * 100).toInt()}%", color = MuteGray, fontSize = 13.sp)
        }
    }
}

private data class DonutSlice(
    val categoryId: Long?,
    val label: String,
    val percent: Float,
    val color: Color,
)

@Composable
private fun CategoryDonutChart(
    ranking: List<CategoryTotal>,
    totalCents: Long,
    type: RecordType,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
) {
    val isDark = LocalLedgerPalette.current.isDark
    val paletteColors = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFF6EC49B),
                Color(0xFF70A9D8),
                Color(0xFFE5A965),
                Color(0xFFE07D8C),
                Color(0xFFA794D8),
                Color(0xFF6B7370),
            )
        } else {
            listOf(
                Color(0xFF47B385),
                Color(0xFF5694C9),
                Color(0xFFE39B4B),
                Color(0xFFDC6877),
                Color(0xFF8F7AC4),
                Color(0xFFB4BBB8),
            )
        }
    }
    val slices = remember(ranking, paletteColors) {
        val top = ranking.take(5).mapIndexed { idx, cat ->
            DonutSlice(
                categoryId = cat.category.id,
                label = cat.category.name,
                percent = cat.percent,
                color = paletteColors[idx],
            )
        }
        val rest = ranking.drop(5)
        if (rest.isNotEmpty()) {
            top + DonutSlice(
                categoryId = null,
                label = "其他",
                percent = rest.sumOf { it.percent.toDouble() }.toFloat().coerceAtLeast(0f),
                color = paletteColors[5],
            )
        } else {
            top
        }
    }
    val selectedItem = ranking.firstOrNull { it.category.id == selectedCategoryId }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val strokeWidth = 18.dp.toPx()
                var startAngle = -90f
                val gap = if (slices.size > 1) 2.5f else 0f
                slices.forEach { slice ->
                    val sweep = (slice.percent * 360f - gap).coerceAtLeast(1f)
                    val dimmed = selectedCategoryId != null && slice.categoryId != selectedCategoryId
                    drawArc(
                        color = if (dimmed) slice.color.copy(alpha = 0.25f) else slice.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    startAngle += slice.percent * 360f
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 22.dp)) {
                Text(
                    selectedItem?.category?.name ?: if (type == RecordType.EXPENSE) "总支出" else "总收入",
                    fontSize = 12.sp,
                    color = MuteGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (selectedItem != null) "${(selectedItem.percent * 100).toInt()}%" else totalCents.toDisplayYuan(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            slices.forEach { slice ->
                val active = slice.categoryId != null && slice.categoryId == selectedCategoryId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) IosGreenSoft else Color.Transparent)
                        .then(
                            if (slice.categoryId != null) {
                                Modifier.clickable { onSelectCategory(slice.categoryId) }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(slice.color),
                    )
                    Text(
                        slice.label,
                        fontSize = 13.sp,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .weight(1f),
                    )
                    Text(
                        "${(slice.percent * 100).toInt()}%",
                        fontSize = 12.sp,
                        color = MuteGray,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendChart(
    buckets: List<ChartBucket>,
    color: Color,
    avgCents: Long,
    avgLabel: String,
    unitHint: String? = null,
) {
    if (buckets.isEmpty()) return
    val maxCents = buckets.maxOfOrNull { it.amountCents }?.coerceAtLeast(1L) ?: 1L
    var selectedIndex by remember(buckets) { mutableStateOf<Int?>(null) }
    val selected = selectedIndex?.takeIf { it in buckets.indices }?.let { buckets[it] }
    val guideColor = LineGray.copy(alpha = 0.7f)
    val avgLineColor = MuteGray.copy(alpha = 0.55f)
    val spacing = if (buckets.size > 12) 2.dp else 6.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(IosGreenSoft)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        "${selected.detailLabel} · ${selected.amountCents.toDisplayYuan()}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SharkGreenDark,
                    )
                }
            } else if (avgCents > 0 && avgLabel.isNotBlank()) {
                Text(
                    "虚线为$avgLabel ${avgCents.toDisplayYuan()} · 点击柱子看明细",
                    fontSize = 12.sp,
                    color = MuteGray,
                )
            } else {
                Text(
                    if (buckets.any { it.amountCents > 0 }) "点击柱子看当天金额" else "这个区间还没有记账",
                    fontSize = 12.sp,
                    color = MuteGray,
                )
            }
            Spacer(Modifier.weight(1f))
            if (unitHint != null) {
                Text("单位：$unitHint", fontSize = 12.sp, color = MuteGray)
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .drawBehind {
                    val midY = size.height * 0.5f
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 0.5.dp.toPx(),
                    )
                    if (avgCents > 0L) {
                        val avgFraction = (avgCents.toFloat() / maxCents.toFloat()).coerceIn(0.04f, 1f)
                        val avgY = size.height * (1f - avgFraction)
                        drawLine(
                            color = avgLineColor,
                            start = Offset(0f, avgY),
                            end = Offset(size.width, avgY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        )
                    }
                },
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.Bottom,
            ) {
                buckets.forEachIndexed { index, bucket ->
                    val isSelected = selectedIndex == index
                    val fraction = if (bucket.amountCents <= 0L) {
                        0.03f
                    } else {
                        (bucket.amountCents.toFloat() / maxCents.toFloat()).coerceIn(0.05f, 1f)
                    }
                    val barColor = when {
                        bucket.amountCents <= 0L -> IosFill
                        selectedIndex == null || isSelected -> color
                        else -> color.copy(alpha = 0.35f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                selectedIndex = if (isSelected) null else index
                            },
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(fraction)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(barColor),
                        )
                    }
                }
            }
        }

        IosHairline()

        if (buckets.size <= 12) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                buckets.forEachIndexed { index, bucket ->
                    val isSelected = selectedIndex == index
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            bucket.axisLabel,
                            fontSize = 12.sp,
                            color = if (isSelected) Ink else MuteGray,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        } else {
            val tickIndices = remember(buckets.size) {
                val base = mutableListOf(0, 4, 9, 14, 19)
                val last = buckets.lastIndex
                if (last - 24 >= 3) {
                    base.add(24)
                }
                base.add(last)
                base.distinct().filter { it in buckets.indices }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
            ) {
                val n = buckets.size
                val barW = (maxWidth - spacing * (n - 1)) / n
                val labelW = 28.dp
                tickIndices.forEach { idx ->
                    val centerX = (barW + spacing) * idx + barW / 2
                    val startX = (centerX - labelW / 2).coerceIn(0.dp, (maxWidth - labelW).coerceAtLeast(0.dp))
                    val isSelected = selectedIndex == idx
                    Box(
                        modifier = Modifier
                            .offset(x = startX)
                            .width(labelW)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            buckets[idx].axisLabel,
                            fontSize = 12.sp,
                            color = if (isSelected) Ink else MuteGray,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

private fun compareLine(current: Long, previous: Long, label: String, masked: Boolean): String {
    if (masked) return "金额已隐藏"
    if (current == 0L && previous == 0L) return "和${label}一样，都还没动"
    if (previous == 0L) return "这是新区间，${label}没有可比数据"
    val delta = current - previous
    val pct = ((kotlin.math.abs(delta).toDouble() / previous) * 100).toInt()
    val amount = kotlin.math.abs(delta).toYuanString()
    return if (delta > 0) "比${label}多 $amount（+$pct%）" else "比${label}少 $amount（-$pct%）"
}

private fun yearCompare(current: Long, lastYear: Long, masked: Boolean): String {
    if (masked) return MaskedYuan
    if (lastYear == 0L) return "去年还没有账"
    val delta = current - lastYear
    val pct = ((kotlin.math.abs(delta).toDouble() / lastYear) * 100).toInt()
    val amount = kotlin.math.abs(delta).toYuanString()
    return if (delta > 0) "多花 $amount（+$pct%）" else "少花 $amount（-$pct%）"
}