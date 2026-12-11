package com.fengdoudou.ledger.ui.timerule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.CategoryEntity
import com.fengdoudou.ledger.data.TimeCategoryRule
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.CategoryGlyph
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosNavBar
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosTimePickerDialog
import com.fengdoudou.ledger.ui.theme.LineGray
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg

@Composable
fun TimeRuleScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.timeRuleState.collectAsStateWithLifecycle()
    val categories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TimeCategoryRule?>(null) }
    var pickingCategory by remember { mutableStateOf(false) }
    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .navigationBarsPadding(),
    ) {
        IosNavBar(
            title = "按时默认分类",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = {
                        val first = categories.firstOrNull()
                        editing = TimeCategoryRule(
                            startMinutes = 8 * 60,
                            endMinutes = 9 * 60,
                            categoryId = first?.id ?: 0L,
                            categoryName = first?.name.orEmpty(),
                        )
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Outlined.Add, "新增", tint = IosGreen)
                }
            },
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            IosGroupedCard(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("开启", modifier = Modifier.weight(1f), fontSize = 17.sp, color = Ink)
                    Switch(
                        checked = state.enabled,
                        onCheckedChange = viewModel::setTimeRulesEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CardWhite,
                            checkedTrackColor = SharkGreen,
                            uncheckedTrackColor = LineGray,
                        ),
                    )
                }
            }
            Text(
                "打开记账页时，按当前时间自动选中对应分类。可改时段和分类。",
                color = MuteGray,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            )
            IosGroupedCard(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                if (state.rules.isEmpty()) {
                    Text(
                        "还没有时段，点右上角 + 添加",
                        color = MuteGray,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    state.rules.forEachIndexed { index, rule ->
                        if (index > 0) IosRowDivider()
                        RuleRow(
                            rule = rule,
                            category = rule.resolve(categories),
                            onClick = { editing = rule },
                        )
                    }
                }
            }
        }
    }

    val draft = editing
    if (draft != null) {
        AlertDialog(
            onDismissRequest = {
                editing = null
                pickingCategory = false
            },
            containerColor = CardWhite,
            title = { Text("时段规则", fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = Ink) },
            text = {
                if (pickingCategory) {
                    CategoryPicker(
                        categories = categories,
                        selectedId = draft.resolve(categories)?.id,
                        onPick = { cat ->
                            editing = draft.copy(categoryId = cat.id, categoryName = cat.name)
                            pickingCategory = false
                        },
                    )
                } else {
                    RuleEditor(
                        rule = draft,
                        category = draft.resolve(categories),
                        onPickStart = { pickingStartTime = true },
                        onPickEnd = { pickingEndTime = true },
                        onPickCategory = { pickingCategory = true },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val resolved = draft.resolve(categories)
                        val saved = draft.copy(
                            categoryId = resolved?.id ?: draft.categoryId,
                            categoryName = resolved?.name ?: draft.categoryName,
                        )
                        val next = state.rules.toMutableList()
                        val at = next.indexOfFirst { it.id == saved.id }
                        if (at >= 0) next[at] = saved else next.add(saved)
                        viewModel.saveTimeRules(next.sortedBy { it.startMinutes })
                        editing = null
                        pickingCategory = false
                    },
                ) { Text("保存", color = SharkGreenDark, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                Row {
                    if (state.rules.any { it.id == draft.id }) {
                        TextButton(
                            onClick = {
                                viewModel.saveTimeRules(state.rules.filter { it.id != draft.id })
                                editing = null
                                pickingCategory = false
                            },
                        ) { Text("删除", color = ExpenseRed) }
                    }
                    TextButton(
                        onClick = {
                            editing = null
                            pickingCategory = false
                        },
                    ) { Text("取消", color = SharkGreenDark) }
                }
            },
        )
    }

    if (pickingStartTime && draft != null) {
        IosTimePickerDialog(
            initialHour = draft.startMinutes / 60,
            initialMinute = draft.startMinutes % 60,
            title = "开始时间",
            onDismiss = { pickingStartTime = false },
            onConfirm = { h, m ->
                editing = draft.copy(startMinutes = h * 60 + m)
                pickingStartTime = false
            },
        )
    }

    if (pickingEndTime && draft != null) {
        IosTimePickerDialog(
            initialHour = draft.endMinutes / 60,
            initialMinute = draft.endMinutes % 60,
            title = "结束时间",
            onDismiss = { pickingEndTime = false },
            onConfirm = { h, m ->
                editing = draft.copy(endMinutes = h * 60 + m)
                pickingEndTime = false
            },
        )
    }
}

@Composable
private fun RuleRow(
    rule: TimeCategoryRule,
    category: CategoryEntity?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(rule.label(), fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
        Text(category?.name ?: rule.categoryName, fontSize = 15.sp, color = MuteGray)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MuteGray)
    }
}

@Composable
private fun RuleEditor(
    rule: TimeCategoryRule,
    category: CategoryEntity?,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    onPickCategory: () -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimeChip("开始", rule.startMinutes, onClick = onPickStart)
            Text("～", modifier = Modifier.padding(horizontal = 12.dp), color = Ink)
            TimeChip("结束", rule.endMinutes, onClick = onPickEnd)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onPickCategory)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("分类", fontSize = 16.sp, color = Ink, modifier = Modifier.weight(1f))
            if (category != null) {
                CategoryGlyph(category, size = 28.dp)
            }
            Text(
                category?.name ?: rule.categoryName.ifBlank { "请选择" },
                fontSize = 15.sp,
                color = MuteGray,
                modifier = Modifier.padding(start = 8.dp),
            )
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MuteGray)
        }
    }
}

@Composable
private fun TimeChip(label: String, minutes: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
    ) {
        Text(label, fontSize = 12.sp, color = MuteGray)
        Text(TimeCategoryRule.formatMinutes(minutes), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
    }
}

@Composable
private fun CategoryPicker(
    categories: List<CategoryEntity>,
    selectedId: Long?,
    onPick: (CategoryEntity) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(categories, key = { it.id }) { cat ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onPick(cat) }
                    .background(if (cat.id == selectedId) IosGreenSoft else CardWhite)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryGlyph(cat, size = 32.dp, selected = cat.id == selectedId)
                Text(cat.name, modifier = Modifier.padding(start = 10.dp), fontSize = 16.sp, color = Ink)
            }
        }
    }
}