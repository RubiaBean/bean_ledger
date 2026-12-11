package com.fengdoudou.ledger.ui.category

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.CategoryEntity
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.CategoryGlyph
import com.fengdoudou.ledger.ui.theme.CategoryIcons
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosFilledTextField
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosNavBar
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosSegmentedControl
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.SoftBg

@Composable
fun CategoryScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
) {
    val expense by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val income by viewModel.incomeCategories.collectAsStateWithLifecycle()
    var type by rememberSaveable { mutableStateOf(RecordType.EXPENSE) }
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<CategoryEntity?>(null) }
    val context = LocalContext.current
    val list = if (type == RecordType.EXPENSE) expense else income
    var ordered by remember { mutableStateOf(list) }
    val orderedHolder = remember { mutableStateOf(list) }
    var dragging by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(type, list) {
        if (!dragging) {
            ordered = list
            orderedHolder.value = list
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .navigationBarsPadding(),
    ) {
        IosNavBar(
            title = "分类",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { creating = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Add, "新增", tint = IosGreen)
                }
            },
        )
        Column(modifier = Modifier.fillMaxSize()) {
            IosSegmentedControl(
                options = listOf("支出", "收入"),
                selectedIndex = if (type == RecordType.EXPENSE) 0 else 1,
                onSelect = {
                    dragging = false
                    selectedId = null
                    type = if (it == 0) RecordType.EXPENSE else RecordType.INCOME
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
            Text(
                "按住左侧横条拖动排序",
                color = MuteGray,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 6.dp),
            )
            IosGroupedCard(
                Modifier
                    .padding(horizontal = 16.dp)
                    .weight(1f)
                    .padding(bottom = 16.dp),
            ) {
                val density = LocalDensity.current
                val rowPx = with(density) { 56.dp.toPx() }
                LazyColumn(contentPadding = PaddingValues(bottom = 8.dp)) {
                    items(ordered, key = { it.id }) { cat ->
                        if (ordered.firstOrNull()?.id != cat.id) IosRowDivider(startInset = 88.dp)
                        val selected = cat.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .background(if (selected) IosGreenSoft else Color.Transparent)
                                .clickable { selectedId = if (selectedId == cat.id) null else cat.id }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.DragHandle,
                                contentDescription = "拖动排序",
                                tint = if (selected) IosGreen else MuteGray,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .pointerInput(cat.id) {
                                        var acc = 0f
                                        var from = -1
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                dragging = true
                                                selectedId = cat.id
                                                from = orderedHolder.value.indexOfFirst { it.id == cat.id }
                                                acc = 0f
                                            },
                                            onVerticalDrag = { change, amount ->
                                                change.consume()
                                                acc += amount
                                                val current = orderedHolder.value
                                                val idx = current.indexOfFirst { it.id == cat.id }
                                                if (idx < 0) return@detectVerticalDragGestures
                                                val next = when {
                                                    acc > rowPx * 0.55f && idx < current.lastIndex -> {
                                                        acc -= rowPx
                                                        current.toMutableList().apply { add(idx + 1, removeAt(idx)) }
                                                    }
                                                    acc < -rowPx * 0.55f && idx > 0 -> {
                                                        acc += rowPx
                                                        current.toMutableList().apply { add(idx - 1, removeAt(idx)) }
                                                    }
                                                    else -> return@detectVerticalDragGestures
                                                }
                                                orderedHolder.value = next
                                                ordered = next
                                            },
                                            onDragEnd = {
                                                val to = orderedHolder.value.indexOfFirst { it.id == cat.id }
                                                if (from >= 0 && to >= 0 && from != to) {
                                                    viewModel.reorderCategories(type, from, to)
                                                }
                                                dragging = false
                                            },
                                            onDragCancel = { dragging = false },
                                        )
                                    },
                            )
                            CategoryGlyph(cat, size = 32.dp, selected = selected)
                            Text(
                                cat.name,
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .weight(1f),
                                fontSize = 17.sp,
                                color = Ink,
                            )
                            IconButton(onClick = { editing = cat }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Edit, "编辑", tint = IosGreen)
                            }
                            IconButton(onClick = { deleting = cat }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Outlined.Delete, "删除", tint = ExpenseRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        CategoryEditorDialog(
            title = "新增分类",
            initialName = "",
            initialEmoji = if (type == RecordType.EXPENSE) "more" else "salary",
            onDismiss = { creating = false },
            onConfirm = { name, emoji ->
                viewModel.addCategory(name, emoji, type)
                creating = false
            },
        )
    }
    editing?.let { cat ->
        CategoryEditorDialog(
            title = "编辑分类",
            initialName = cat.name,
            initialEmoji = cat.emoji,
            onDismiss = { editing = null },
            onConfirm = { name, emoji ->
                viewModel.updateCategory(cat.id, name, emoji)
                editing = null
            },
        )
    }
    deleting?.let { cat ->
        IosConfirmDialog(
            title = "删除分类？",
            message = "将删除「${cat.name}」。已有账单或周期规则的分类不能删。",
            confirmLabel = "删除",
            destructive = true,
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteCategory(cat.id) { error ->
                    if (error != null) Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                }
                deleting = null
            },
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    title: String,
    initialName: String,
    initialEmoji: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var emoji by remember { mutableStateOf(initialEmoji) }
    val context = LocalContext.current
    IosConfirmDialog(
        title = title,
        confirmLabel = "保存",
        onDismiss = onDismiss,
        onConfirm = {
            if (name.isBlank()) {
                Toast.makeText(context, "请输入分类名称", Toast.LENGTH_SHORT).show()
            } else {
                onConfirm(name, emoji.ifBlank { "more" })
            }
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IosFilledTextField(
                    value = name,
                    onValueChange = { name = it.take(8) },
                    placeholder = "分类名称（最多 8 字）",
                )
                Text("选择图标", color = MuteGray, fontSize = 13.sp)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(CategoryIcons.catalog, key = { it.key }) { item ->
                        CategoryGlyph(
                            icon = item.icon,
                            selected = item.key == CategoryIcons.specFor(emoji, name).key,
                            size = 40.dp,
                            modifier = Modifier.clickable { emoji = item.key },
                        )
                    }
                }
            }
        },
    )
}