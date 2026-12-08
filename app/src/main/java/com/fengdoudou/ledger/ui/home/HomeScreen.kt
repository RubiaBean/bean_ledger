package com.fengdoudou.ledger.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.DayGroup
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.ui.HomeUiState
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.LedgerDayHeader
import com.fengdoudou.ledger.ui.theme.LedgerRecordRow
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.toTitle
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.toYuanString
import com.fengdoudou.ledger.util.yuanToCents
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.record.AiQuickRecordDialog
import androidx.compose.material.icons.outlined.AutoAwesome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun HomeScreen(
    state: StateFlow<HomeUiState>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenRecord: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onSearch: () -> Unit,
    onSetBudget: (Long) -> Unit,
    onCategories: () -> Unit,
    onAccounts: () -> Unit = {},
    viewModel: LedgerViewModel? = null,
) {
    val ui by state.collectAsStateWithLifecycle()
    val hideAmounts by (viewModel?.hideAmountsState ?: MutableStateFlow(false)).collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<RecordWithCategory?>(null) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }
    var budgetText by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(SoftBg)) {
        SharkHeader(
            month = ui.month.toTitle(),
            income = ui.incomeCents,
            expense = ui.expenseCents,
            hideAmounts = hideAmounts,
            onToggleHideAmounts = { viewModel?.setHideAmounts(!hideAmounts) },
            onPrev = onPrevMonth,
            onNext = onNextMonth,
        )
        ShortcutBar(
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
            onSearch = onSearch,
            onBudget = {
                budgetText = if (ui.budgetCents > 0) {
                    val yuan = ui.budgetCents / 100
                    val cents = ui.budgetCents % 100
                    if (cents == 0L) yuan.toString() else "%.2f".format(ui.budgetCents / 100.0)
                } else {
                    ""
                }
                showBudget = true
            },
            onAiRecord = { showAiDialog = true },
            onCategories = onCategories,
            onAccounts = onAccounts,
        )
        if (ui.budgetCents > 0) {
            BudgetStrip(budget = ui.budgetCents, spent = ui.expenseCents)
        }
        if (ui.categoryAlerts.isNotEmpty()) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                ui.categoryAlerts.forEach { alert ->
                    Text(
                        "${alert.name}超了，已花 ${alert.spentCents.toDisplayYuan()} / 预算 ${alert.budgetCents.toDisplayYuan()}",
                        color = ExpenseRed,
                        fontSize = 12.sp,
                    )
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize().background(CardWhite)) {
            if (ui.monthGroups.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("本月还没有记账", color = Ink, fontSize = 16.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("点底部中间 + 记一笔", color = MuteGray, fontSize = 13.sp)
                    }
                }
            } else {
                items(ui.monthGroups, key = { it.dayStart }) { group ->
                    DaySection(
                        group = group,
                        onOpen = onOpenRecord,
                        onLongPress = { pendingDelete = it },
                    )
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除这笔账？") },
            text = { Text("${item.category.name}  ¥${item.record.amountCents.toDisplayYuan()}") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item.record.id)
                    pendingDelete = null
                }) { Text("删除", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("取消") } },
        )
    }

    if (showBudget) {
        AlertDialog(
            onDismissRequest = { showBudget = false },
            title = { Text("月度预算") },
            text = {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                    label = { Text("每月支出预算（元）") },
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
                    onSetBudget(budgetText.yuanToCents() ?: 0L)
                    showBudget = false
                }) { Text("保存", color = SharkGreenDark, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showBudget = false }) {
                    Text("取消", color = SharkGreenDark)
                }
            },
        )
    }

    if (showAiDialog && viewModel != null) {
        AiQuickRecordDialog(
            onDismiss = { showAiDialog = false },
            viewModel = viewModel,
        )
    }
}

@Composable
private fun SharkHeader(
    month: String,
    income: Long,
    expense: Long,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SharkGreen)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "绿豆小账本",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = OnGreen,
            )
            IconButton(
                onClick = onToggleHideAmounts,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(28.dp),
            ) {
                Icon(
                    if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (hideAmounts) "显示金额" else "隐藏金额",
                    tint = OnGreen,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1.1f),
            ) {
                IconButton(onClick = onPrev, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.ChevronLeft, "上月", tint = OnGreen)
                }
                Text(
                    month,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = OnGreen,
                    maxLines = 1,
                )
                IconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.ChevronRight, "下月", tint = OnGreen)
                }
            }
            Row(
                modifier = Modifier.weight(1.2f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeaderAmount("收入", income.toDisplayYuan())
                HeaderAmount("支出", expense.toDisplayYuan())
            }
        }
    }
}

@Composable
private fun HeaderAmount(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = OnGreen.copy(alpha = 0.75f), fontSize = 12.sp)
        Spacer(Modifier.height(2.dp))
        Text(value, color = OnGreen, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ShortcutBar(
    modifier: Modifier = Modifier,
    onSearch: () -> Unit,
    onBudget: () -> Unit,
    onAiRecord: () -> Unit,
    onCategories: () -> Unit,
    onAccounts: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CardWhite)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Shortcut("话语记账", Icons.Outlined.AutoAwesome, onAiRecord)
        Shortcut("搜索", Icons.Outlined.Search, onSearch)
        Shortcut("预算", Icons.Outlined.AccountBalanceWallet, onBudget)
        Shortcut("账户", Icons.Outlined.Payments, onAccounts)
        Shortcut("分类", Icons.Outlined.Category, onCategories)
    }
}

@Composable
private fun Shortcut(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = Ink)
    }
}

@Composable
private fun BudgetStrip(budget: Long, spent: Long) {
    val remain = budget - spent
    val progress = (spent.toFloat() / budget.toFloat()).coerceIn(0f, 1f)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row {
            Text("本月预算", color = MuteGray, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(
                if (remain >= 0) "剩余 ${remain.toDisplayYuan()}" else "超支 ${(-remain).toDisplayYuan()}",
                color = if (remain >= 0) Ink else ExpenseRed,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = if (remain >= 0) SharkGreen else ExpenseRed,
            trackColor = IosFill,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DaySection(
    group: DayGroup,
    onOpen: (Long) -> Unit,
    onLongPress: (RecordWithCategory) -> Unit,
) {
    LedgerDayHeader(group)
    group.records.forEachIndexed { index, item ->
        LedgerRecordRow(
            item = item,
            onOpen = onOpen,
            onLongPress = onLongPress,
            showDivider = index != group.records.lastIndex,
        )
    }
}
