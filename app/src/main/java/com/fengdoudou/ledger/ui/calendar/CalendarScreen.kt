package com.fengdoudou.ledger.ui.calendar

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.ui.HomeUiState
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.IncomeGreen
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosHairline
import com.fengdoudou.ledger.ui.theme.LedgerDayHeader
import com.fengdoudou.ledger.ui.theme.LedgerRecordRow
import com.fengdoudou.ledger.ui.theme.LocalHideAmounts
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.PageBanner
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.MaskedYuan
import com.fengdoudou.ledger.util.toCompactDisplayYuan
import com.fengdoudou.ledger.util.toLocalDate
import com.fengdoudou.ledger.util.toTitle
import com.fengdoudou.ledger.util.toYuanString
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    state: StateFlow<HomeUiState>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onOpenRecord: (Long) -> Unit,
    onDelete: (Long) -> Unit,
) {
    val ui by state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<RecordWithCategory?>(null) }
    val dayExpense = remember(ui.monthGroups) {
        ui.monthGroups.associate { it.dayStart.toLocalDate() to it.expenseCents }
    }
    val dayIncome = remember(ui.monthGroups) {
        ui.monthGroups.associate { it.dayStart.toLocalDate() to it.incomeCents }
    }
    val selected = ui.selectedDay
        ?: LocalDate.now().takeIf { YearMonth.from(it) == ui.month }
        ?: ui.monthGroups.firstOrNull()?.dayStart?.toLocalDate()
        ?: ui.month.atDay(1)
    val dayGroup = ui.monthGroups.firstOrNull { it.dayStart.toLocalDate() == selected }
    val monthExpanded = remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val canCollapse = (dayGroup?.records?.size ?: 0) >= 3
    val calendarScroll = remember(canCollapse) {
        var dragAcc = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && monthExpanded.value && canCollapse) {
                    dragAcc += available.y
                    if (dragAcc < -48f) {
                        monthExpanded.value = false
                        dragAcc = 0f
                    }
                    return Offset(0f, available.y)
                }
                if (available.y > 0f) dragAcc = 0f
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (available.y > 16f && !monthExpanded.value && atTop) {
                    monthExpanded.value = true
                    dragAcc = 0f
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(ui.month) {
        monthExpanded.value = true
        if (ui.selectedDay == null) {
            val today = LocalDate.now()
            val target = if (YearMonth.from(today) == ui.month) {
                today
            } else {
                ui.monthGroups.firstOrNull()?.dayStart?.toLocalDate() ?: ui.month.atDay(1)
            }
            onSelectDay(target)
        }
    }

    Column(Modifier.fillMaxSize().background(SoftBg)) {
        PageBanner("日历")
        Column(Modifier.fillMaxWidth().background(CardWhite)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.ChevronLeft, "上月", tint = IosGreen)
                }
                Text(
                    ui.month.toTitle(),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { monthExpanded.value = !monthExpanded.value },
                    textAlign = TextAlign.Center,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.ChevronRight, "下月", tint = IosGreen)
                }
            }
            MonthGrid(
                month = ui.month,
                selected = selected,
                dayExpense = dayExpense,
                dayIncome = dayIncome,
                expanded = monthExpanded.value,
                onSelect = { day ->
                    if (selected != day) onSelectDay(day)
                },
            )
            IosHairline()
        }
        if (dayGroup != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardWhite)
                    .nestedScroll(calendarScroll),
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    LedgerDayHeader(dayGroup)
                }
                items(dayGroup.records, key = { it.record.id }) { item ->
                    LedgerRecordRow(
                        item = item,
                        onOpen = onOpenRecord,
                        onLongPress = { pendingDelete = it },
                        showDivider = item.record.id != dayGroup.records.last().record.id,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CardWhite)
                    .nestedScroll(calendarScroll)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "这天还没有记账",
                    color = MuteGray,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(24.dp),
                )
            }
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
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selected: LocalDate?,
    dayExpense: Map<LocalDate, Long>,
    dayIncome: Map<LocalDate, Long>,
    expanded: Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val first = month.atDay(1)
    val lead = first.dayOfWeek.value - 1
    val days = month.lengthOfMonth()
    val cells = lead + days
    val rows = (cells + 6) / 7
    val focusDay = selected?.takeIf { YearMonth.from(it) == month }?.dayOfMonth ?: 1
    val focusRow = ((lead + focusDay - 1) / 7).coerceIn(0, (rows - 1).coerceAtLeast(0))
    Column(
        Modifier
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .animateContentSize(),
    ) {
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                Text(label, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = MuteGray, fontSize = 12.sp)
            }
        }
        val visibleRows = if (expanded) 0 until rows else focusRow..focusRow
        visibleRows.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val dayNum = row * 7 + col - lead + 1
                    if (dayNum in 1..days) {
                        val date = month.atDay(dayNum)
                        val expense = dayExpense[date] ?: 0L
                        val income = dayIncome[date] ?: 0L
                        val isSelected = selected == date
                        val isToday = date == today
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelect(date) }
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) SharkGreen else Color.Transparent)
                                    .then(
                                        if (isToday && !isSelected) Modifier.border(1.dp, IosGreen, CircleShape) else Modifier,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$dayNum",
                                    fontSize = 14.sp,
                                    color = if (isSelected) OnGreen else if (isToday) IosGreen else Ink,
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 1.dp),
                            ) {
                                when {
                                    expense > 0L -> {
                                        Text(
                                            expense.toCompactDisplayYuan(),
                                            fontSize = 9.sp,
                                            color = MuteGray,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        if (income > 0L) {
                                            Spacer(Modifier.width(2.dp))
                                            Box(
                                                Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(IncomeGreen),
                                            )
                                        }
                                    }
                                    income > 0L -> {
                                        Text(
                                            "+${income.toCompactDisplayYuan()}",
                                            fontSize = 9.sp,
                                            color = IncomeGreen,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    else -> {
                                        Text(" ", fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}