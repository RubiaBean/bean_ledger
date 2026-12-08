package com.fengdoudou.ledger.ui.timerule

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.SharkGreen
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import com.fengdoudou.ledger.ui.theme.SoftBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeRuleScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.timeRuleState.collectAsStateWithLifecycle()
    val categories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<TimeCategoryRule?>(null) }
    var pickingCategory by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = SoftBg,
        topBar = {
            TopAppBar(
                title = { Text("按时默认分类", fontWeight = FontWeight.SemiBold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回", tint = OnGreen)
                    }
                },
                actions = {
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
                    ) {
                        Icon(Icons.Outlined.Add, "新增", tint = OnGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SharkGreen,
                    titleContentColor = OnGreen,
                    navigationIconContentColor = OnGreen,
                    actionIconContentColor = OnGreen,
                ),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            IosGroupedCard(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
            IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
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
            title = { Text("时段规则", fontWeight = FontWeight.SemiBold) },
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
                        onChange = { editing = it },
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
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
    onChange: (TimeCategoryRule) -> Unit,
    onPickCategory: () -> Unit,
) {
    val context = LocalContext.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TimeChip("开始", rule.startMinutes) { minutes ->
                TimePickerDialog(context, { _, h, m ->
                    onChange(rule.copy(startMinutes = h * 60 + m))
                }, minutes / 60, minutes % 60, true).show()
            }
            Text("～", modifier = Modifier.padding(horizontal = 8.dp), color = Ink)
            TimeChip("结束", rule.endMinutes) { minutes ->
                TimePickerDialog(context, { _, h, m ->
                    onChange(rule.copy(endMinutes = h * 60 + m))
                }, minutes / 60, minutes % 60, true).show()
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
private fun TimeChip(label: String, minutes: Int, onClick: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .clickable { onClick(minutes) }
            .padding(vertical = 4.dp, horizontal = 2.dp),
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
                    .clickable { onPick(cat) }
                    .background(if (cat.id == selectedId) SharkGreen.copy(alpha = 0.18f) else CardWhite)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryGlyph(cat, size = 32.dp, selected = cat.id == selectedId)
                Text(cat.name, modifier = Modifier.padding(start = 10.dp), fontSize = 16.sp, color = Ink)
            }
        }
    }
}
