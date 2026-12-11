package com.fengdoudou.ledger.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.DayGroup
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.ui.HomeUiState
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.record.AiQuickRecordDialog
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosCorner
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosFilledTextField
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosHairline
import com.fengdoudou.ledger.ui.theme.LedgerDayHeader
import com.fengdoudou.ledger.ui.theme.LedgerRecordRow
import com.fengdoudou.ledger.ui.theme.LocalHideAmounts
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.MaskedYuan
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.toTitle
import com.fengdoudou.ledger.util.toYuanString
import com.fengdoudou.ledger.util.yuanToCents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.YearMonth

@Composable
fun HomeScreen(
    state: StateFlow<HomeUiState>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpCurrentMonth: () -> Unit = {},
    onOpenRecord: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onSearch: () -> Unit,
    onSetBudget: (Long) -> Unit,
    onCategories: () -> Unit,
    onAccounts: () -> Unit = {},
    openAiOnLaunch: Boolean = false,
    onAiLaunched: () -> Unit = {},
    viewModel: LedgerViewModel? = null,
) {
    val ui by state.collectAsStateWithLifecycle()
    val hideAmounts by (viewModel?.hideAmountsState ?: MutableStateFlow(false)).collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<RecordWithCategory?>(null) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }
    var budgetText by remember { mutableStateOf("") }
    val isCurrentMonth = ui.month == YearMonth.now()

    LaunchedEffect(openAiOnLaunch) {
        if (openAiOnLaunch && viewModel != null) {
            showAiDialog = true
            onAiLaunched()
        }
    }

    Column(Modifier.fillMaxSize().background(SoftBg)) {
        SharkHeader(
            month = ui.month.toTitle(),
            income = ui.incomeCents,
            expense = ui.expenseCents,
            isCurrentMonth = isCurrentMonth,
            hideAmounts = hideAmounts,
            onToggleHideAmounts = { viewModel?.setHideAmounts(!hideAmounts) },
            onPrev = onPrevMonth,
            onNext = onNextMonth,
            onJumpCurrentMonth = onJumpCurrentMonth,
        )
        ShortcutBar(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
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
        if (ui.budgetCents > 0 || ui.categoryAlerts.isNotEmpty()) {
            IosGroupedCard(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (ui.budgetCents > 0) {
                        BudgetStrip(budget = ui.budgetCents, spent = ui.expenseCents)
                    }
                    if (ui.categoryAlerts.isNotEmpty()) {
                        if (ui.budgetCents > 0) {
                            Spacer(Modifier.height(8.dp))
                            IosHairline()
                            Spacer(Modifier.height(8.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ui.categoryAlerts.forEach { alert ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.WarningAmber,
                                        contentDescription = "超支提示",
                                        tint = ExpenseRed,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        "${alert.name}超预算：已花 ${alert.spentCents.toDisplayYuan()} / ${alert.budgetCents.toDisplayYuan()}",
                                        color = ExpenseRed,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CardWhite),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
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

    if (showBudget) {
        IosConfirmDialog(
            title = "月度预算",
            confirmLabel = "保存",
            onDismiss = { showBudget = false },
            onConfirm = {
                onSetBudget(budgetText.yuanToCents() ?: 0L)
                showBudget = false
            },
            content = {
                IosFilledTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                    placeholder = "每月支出预算（元），留空不设",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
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
    isCurrentMonth: Boolean,
    hideAmounts: Boolean,
    onToggleHideAmounts: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onJumpCurrentMonth: () -> Unit,
) {
    val net = income - expense
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SharkGreen)
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "绿豆小账本",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnGreen,
            )
            IconButton(
                onClick = onToggleHideAmounts,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(48.dp),
            ) {
                Icon(
                    if (hideAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (hideAmounts) "显示金额" else "隐藏金额",
                    tint = OnGreen,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.ChevronLeft, "上月", tint = OnGreen)
            }
            Text(
                month,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnGreen,
                maxLines = 1,
            )
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.ChevronRight, "下月", tint = OnGreen)
            }
            if (!isCurrentMonth) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(OnGreen.copy(alpha = 0.14f))
                        .clickable(onClick = onJumpCurrentMonth)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text("回本月", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = OnGreen)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderAmount("收入", income.toDisplayYuan())
            HeaderAmount("支出", expense.toDisplayYuan())
            HeaderAmount("结余", net.toDisplayYuan())
        }
    }
}

@Composable
private fun HeaderAmount(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = OnGreen.copy(alpha = 0.78f), fontSize = 12.sp)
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
            .clip(IosCorner)
            .background(CardWhite)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Shortcut("话语记账", Icons.Outlined.AutoAwesome, Modifier.weight(1f), onAiRecord)
        Shortcut("搜索", Icons.Outlined.Search, Modifier.weight(1f), onSearch)
        Shortcut("预算", Icons.Outlined.AccountBalanceWallet, Modifier.weight(1f), onBudget)
        Shortcut("账户", Icons.Outlined.Payments, Modifier.weight(1f), onAccounts)
        Shortcut("分类", Icons.Outlined.Category, Modifier.weight(1f), onCategories)
    }
}

@Composable
private fun Shortcut(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = Ink, maxLines = 1)
    }
}

@Composable
private fun BudgetStrip(budget: Long, spent: Long) {
    val remain = budget - spent
    val progress = (spent.toFloat() / budget.toFloat()).coerceIn(0f, 1f)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("本月预算 ${budget.toDisplayYuan()}", color = MuteGray, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(
                if (remain >= 0) "剩余 ${remain.toDisplayYuan()}" else "超支 ${(-remain).toDisplayYuan()}",
                color = if (remain >= 0) Ink else ExpenseRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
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