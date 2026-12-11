package com.fengdoudou.ledger.ui.recurring

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.AccountEntity
import com.fengdoudou.ledger.data.CategoryEntity
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.data.RecurringEntity
import com.fengdoudou.ledger.data.RecurringFrequency
import com.fengdoudou.ledger.data.RecurringWithRefs
import com.fengdoudou.ledger.data.label
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.AccountGlyph
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.CategoryGlyph
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.IncomeGreen
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosFilledTextField
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosNavBar
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosSegmentedControl
import com.fengdoudou.ledger.ui.theme.LineGray
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.toIso
import com.fengdoudou.ledger.util.toLocalDate
import com.fengdoudou.ledger.util.toYuanString
import com.fengdoudou.ledger.util.yuanToCents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun RecurringScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
) {
    val rules by viewModel.recurringRules.collectAsStateWithLifecycle()
    val expenseCats by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCats by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val accounts by viewModel.accountBalances.collectAsStateWithLifecycle()
    val accountList = remember(accounts) {
        accounts.map { it.account }.filter { it.name != "现金" && it.icon != "cash" }
    }
    var editing by remember { mutableStateOf<RecurringEntity?>(null) }
    var deletingId by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .navigationBarsPadding(),
    ) {
        IosNavBar(
            title = "周期记账",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        val firstAcc = accountList.firstOrNull()?.id ?: 1L
                        val firstCat = expenseCats.firstOrNull()?.id ?: 1L
                        editing = RecurringEntity(
                            amountCents = 0L,
                            type = RecordType.EXPENSE,
                            categoryId = firstCat,
                            accountId = firstAcc,
                            frequency = RecurringFrequency.MONTHLY,
                            nextAt = viewModel.startOfDay(LocalDate.now()),
                            enabled = true,
                        )
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Outlined.Add, "新增", tint = IosGreen)
                }
            },
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                "到期后会在打开绿豆小账本时自动入账，适合房租、会员、工资等固定账单。",
                color = MuteGray,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            )
            IosGroupedCard(
                Modifier
                    .padding(horizontal = 16.dp)
                    .weight(1f, fill = false),
            ) {
                if (rules.isEmpty()) {
                    Text(
                        "还没有周期记账，点右上角 + 添加固定账单",
                        color = MuteGray,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(20.dp),
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 4.dp)) {
                        itemsIndexed(rules, key = { _, item -> item.rule.id }) { index, item ->
                            if (index > 0) IosRowDivider(startInset = 64.dp)
                            RecurringRow(
                                item = item,
                                onClick = { editing = item.rule },
                                onToggle = { viewModel.setRecurringEnabled(item.rule.id, it) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    editing?.let { draft ->
        RecurringEditorDialog(
            initial = draft,
            expenseCats = expenseCats,
            incomeCats = incomeCats,
            accounts = accountList,
            onDismiss = { editing = null },
            onSave = { entity ->
                viewModel.saveRecurring(entity) {
                    editing = null
                }
            },
            onTriggerNow = if (draft.id > 0L) {
                {
                    viewModel.triggerRecurringNow(draft.id) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "已立即记入今天账单" else "规则信息不完整，无法入账",
                            Toast.LENGTH_SHORT,
                        ).show()
                        if (ok) editing = null
                    }
                }
            } else {
                null
            },
            onRequestDelete = if (draft.id > 0L) {
                {
                    deletingId = draft.id
                    editing = null
                }
            } else {
                null
            },
        )
    }

    deletingId?.let { id ->
        IosConfirmDialog(
            title = "删除这条周期记账？",
            message = "删除后不再自动入账，已生成过的账单会保留。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { deletingId = null },
            onConfirm = {
                viewModel.deleteRecurring(id) {
                    deletingId = null
                }
            },
        )
    }
}

@Composable
private fun RecurringRow(
    item: RecurringWithRefs,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val rule = item.rule
    val title = when (rule.type) {
        RecordType.TRANSFER -> "${item.account.name} → ${item.toAccount?.name ?: "?"}"
        else -> item.category.name
    }
    val detailParts = buildList {
        add(rule.frequency.label())
        add("下次 ${rule.nextAt.toLocalDate().toIso()}")
        if (rule.type != RecordType.TRANSFER) add(item.account.name)
        if (rule.note.isNotBlank()) add(rule.note)
    }
    val amountPrefix = when (rule.type) {
        RecordType.EXPENSE -> "-"
        RecordType.INCOME -> "+"
        RecordType.TRANSFER -> ""
    }
    val amountColor = when (rule.type) {
        RecordType.INCOME -> IncomeGreen
        RecordType.TRANSFER -> MuteGray
        else -> Ink
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryGlyph(item.category, size = 36.dp)
        Column(
            modifier = Modifier
                .padding(start = 12.dp, end = 8.dp)
                .weight(1f),
        ) {
            Text(title, fontSize = 16.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                detailParts.joinToString(" · "),
                fontSize = 12.sp,
                color = MuteGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            "$amountPrefix${rule.amountCents.toDisplayYuan()}",
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = amountColor,
            modifier = Modifier.padding(end = 10.dp),
        )
        Switch(
            checked = rule.enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CardWhite,
                checkedTrackColor = SharkGreen,
                uncheckedTrackColor = LineGray,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringEditorDialog(
    initial: RecurringEntity,
    expenseCats: List<CategoryEntity>,
    incomeCats: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    onDismiss: () -> Unit,
    onSave: (RecurringEntity) -> Unit,
    onTriggerNow: (() -> Unit)?,
    onRequestDelete: (() -> Unit)?,
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(initial.type) }
    var amountText by remember {
        mutableStateOf(
            initial.amountCents.takeIf { it > 0L }?.let {
                if (it % 100 == 0L) "${it / 100}" else it.toYuanString()
            }.orEmpty(),
        )
    }
    var categoryId by remember { mutableStateOf(initial.categoryId) }
    var accountId by remember { mutableStateOf(initial.accountId) }
    var toAccountId by remember {
        mutableStateOf(
            initial.toAccountId ?: accounts.firstOrNull { it.id != initial.accountId }?.id,
        )
    }
    var frequency by remember { mutableStateOf(initial.frequency) }
    var nextDate by remember { mutableStateOf(initial.nextAt.toLocalDate()) }
    var note by remember { mutableStateOf(initial.note) }
    var pickMode by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val cats = if (type == RecordType.EXPENSE) expenseCats else incomeCats
    val selectedCat = cats.firstOrNull { it.id == categoryId } ?: cats.firstOrNull()
    val selectedAcc = accounts.firstOrNull { it.id == accountId } ?: accounts.firstOrNull()
    val selectedToAcc = accounts.firstOrNull { it.id == toAccountId && it.id != selectedAcc?.id }
        ?: accounts.firstOrNull { it.id != selectedAcc?.id }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Text(
                if (initial.id == 0L) "新增周期记账" else "编辑周期记账",
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = Ink,
            )
        },
        text = {
            when (pickMode) {
                "category" -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(cats, key = { it.id }) { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (cat.id == selectedCat?.id) IosGreenSoft else CardWhite)
                                    .clickable {
                                        categoryId = cat.id
                                        pickMode = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CategoryGlyph(cat, size = 30.dp, selected = cat.id == selectedCat?.id)
                                Text(cat.name, modifier = Modifier.padding(start = 10.dp), fontSize = 16.sp, color = Ink)
                            }
                        }
                    }
                }
                "account", "toAccount" -> {
                    val activeId = if (pickMode == "account") selectedAcc?.id else selectedToAcc?.id
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(accounts, key = { it.id }) { acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (acc.id == activeId) IosGreenSoft else CardWhite)
                                    .clickable {
                                        if (pickMode == "account") accountId = acc.id else toAccountId = acc.id
                                        pickMode = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AccountGlyph(acc, size = 30.dp, selected = acc.id == activeId)
                                Text(acc.name, modifier = Modifier.padding(start = 10.dp), fontSize = 16.sp, color = Ink)
                            }
                        }
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        IosSegmentedControl(
                            options = listOf("支出", "收入", "转账"),
                            selectedIndex = when (type) {
                                RecordType.EXPENSE -> 0
                                RecordType.INCOME -> 1
                                RecordType.TRANSFER -> 2
                            },
                            onSelect = { idx ->
                                val nextType = when (idx) {
                                    0 -> RecordType.EXPENSE
                                    1 -> RecordType.INCOME
                                    else -> RecordType.TRANSFER
                                }
                                type = nextType
                                if (nextType != RecordType.TRANSFER) {
                                    val targetCats = if (nextType == RecordType.EXPENSE) expenseCats else incomeCats
                                    if (targetCats.none { it.id == categoryId }) {
                                        categoryId = targetCats.firstOrNull()?.id ?: categoryId
                                    }
                                }
                            },
                        )
                        IosFilledTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                            placeholder = "金额（元）",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                        IosSegmentedControl(
                            options = listOf("每天", "每周", "每月"),
                            selectedIndex = when (frequency) {
                                RecurringFrequency.DAILY -> 0
                                RecurringFrequency.WEEKLY -> 1
                                RecurringFrequency.MONTHLY -> 2
                            },
                            onSelect = { idx ->
                                frequency = when (idx) {
                                    0 -> RecurringFrequency.DAILY
                                    1 -> RecurringFrequency.WEEKLY
                                    else -> RecurringFrequency.MONTHLY
                                }
                            },
                        )
                        if (type != RecordType.TRANSFER) {
                            PickerLine(
                                label = "分类",
                                value = selectedCat?.name ?: "请选择",
                                onClick = { pickMode = "category" },
                            )
                        }
                        PickerLine(
                            label = if (type == RecordType.TRANSFER) "转出账户" else "账户",
                            value = selectedAcc?.name ?: "请选择",
                            onClick = { pickMode = "account" },
                        )
                        if (type == RecordType.TRANSFER) {
                            PickerLine(
                                label = "转入账户",
                                value = selectedToAcc?.name ?: "请选择",
                                onClick = { pickMode = "toAccount" },
                            )
                        }
                        PickerLine(
                            label = "下次入账",
                            value = nextDate.toIso(),
                            onClick = { showDatePicker = true },
                        )
                        IosFilledTextField(
                            value = note,
                            onValueChange = { note = it.take(30) },
                            placeholder = "备注（例如：房租、视频会员）",
                        )
                        if (onTriggerNow != null || onRequestDelete != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                if (onTriggerNow != null) {
                                    TextButton(onClick = onTriggerNow) {
                                        Text("立即记一笔", color = SharkGreenDark, fontWeight = FontWeight.Medium)
                                    }
                                }
                                if (onRequestDelete != null) {
                                    TextButton(onClick = onRequestDelete) {
                                        Text("删除规则", color = ExpenseRed, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (pickMode == null) {
                TextButton(
                    onClick = {
                        val cents = amountText.yuanToCents()
                        if (cents == null || cents <= 0L) {
                            Toast.makeText(context, "请输入大于 0 的金额", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        val accId = selectedAcc?.id ?: run {
                            Toast.makeText(context, "请选择账户", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        if (type == RecordType.TRANSFER && (selectedToAcc == null || selectedToAcc.id == accId)) {
                            Toast.makeText(context, "请选择不同的转入账户", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        val catId = if (type == RecordType.TRANSFER) {
                            expenseCats.firstOrNull { it.name == "转账" }?.id ?: expenseCats.firstOrNull()?.id ?: 1L
                        } else {
                            selectedCat?.id ?: 1L
                        }
                        onSave(
                            initial.copy(
                                amountCents = cents,
                                type = type,
                                categoryId = catId,
                                accountId = accId,
                                toAccountId = if (type == RecordType.TRANSFER) selectedToAcc?.id else null,
                                note = note.trim(),
                                frequency = frequency,
                                nextAt = nextDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            ),
                        )
                    },
                ) { Text("保存", color = SharkGreenDark, fontWeight = FontWeight.SemiBold) }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (pickMode != null) pickMode = null else onDismiss()
                },
            ) { Text(if (pickMode != null) "返回" else "取消", color = SharkGreenDark) }
        },
    )

    if (showDatePicker) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = nextDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let {
                        nextDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("确定", color = SharkGreenDark, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消", color = SharkGreenDark) }
            },
        ) {
            DatePicker(state = picker)
        }
    }
}

@Composable
private fun PickerLine(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 15.sp, color = Ink, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, color = MuteGray)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MuteGray, modifier = Modifier.size(18.dp))
    }
}