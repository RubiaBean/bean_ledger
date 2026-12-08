package com.fengdoudou.ledger.ui.category

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.CategoryEntity
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.CategoryGlyph
import com.fengdoudou.ledger.ui.theme.CategoryIcons
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGreenSoft
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosRowDivider
import com.fengdoudou.ledger.ui.theme.IosSegmentedControl
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.OnGreen
import com.fengdoudou.ledger.ui.theme.SoftBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
) {
    val expense by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val income by viewModel.incomeCategories.collectAsStateWithLifecycle()
    var type by remember { mutableStateOf(RecordType.EXPENSE) }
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

    Scaffold(
        containerColor = SoftBg,
        topBar = {
            TopAppBar(
                title = { Text("分类", fontWeight = FontWeight.SemiBold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回", tint = OnGreen)
                    }
                },
                actions = {
                    IconButton(onClick = { creating = true }) {
                        Icon(Icons.Outlined.Add, "新增", tint = OnGreen)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = com.fengdoudou.ledger.ui.theme.SharkGreen,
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
            IosSegmentedControl(
                options = listOf("支出", "收入"),
                selectedIndex = if (type == RecordType.EXPENSE) 0 else 1,
                onSelect = {
                    dragging = false
                    selectedId = null
                    type = if (it == 0) RecordType.EXPENSE else RecordType.INCOME
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Text(
                "按住左侧横条拖动排序",
                color = MuteGray,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp),
            )
            IosGroupedCard(
                Modifier
                    .padding(horizontal = 16.dp)
                    .weight(1f)
                    .padding(bottom = 16.dp),
            ) {
                val density = LocalDensity.current
                val rowPx = with(density) { 56.dp.toPx() }
                LazyColumn {
                    items(ordered, key = { it.id }) { cat ->
                        if (ordered.firstOrNull()?.id != cat.id) IosRowDivider()
                        val selected = cat.id == selectedId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (selected) IosGreenSoft else Color.Transparent)
                                .clickable { selectedId = if (selectedId == cat.id) null else cat.id }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.DragHandle,
                                contentDescription = "拖动排序",
                                tint = if (selected) IosGreen else MuteGray,
                                modifier = Modifier
                                    .padding(end = 4.dp)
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
                            CategoryGlyph(cat, size = 32.dp, selected = selected, modifier = Modifier.padding(start = 4.dp))
                            Text(
                                cat.name,
                                modifier = Modifier.padding(start = 10.dp).weight(1f),
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = Ink,
                            )
                            IconButton(onClick = { editing = cat }) {
                                Icon(Icons.Outlined.Edit, "编辑", tint = IosGreen)
                            }
                            IconButton(onClick = { deleting = cat }) {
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
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("删除分类？") },
            text = { Text("将删除「${cat.name}」。已有账单的分类不能删。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(cat.id) { error ->
                        if (error != null) Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                    }
                    deleting = null
                }) { Text("删除", color = ExpenseRed) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消", color = IosGreen) } },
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(8) },
                    label = { Text("名称") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IosGreen,
                        focusedLabelColor = IosGreen,
                        cursorColor = IosGreen,
                    ),
                    shape = RoundedCornerShape(10.dp),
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
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onConfirm(name, emoji.ifBlank { "more" })
            }) { Text("保存", color = IosGreen, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = IosGreen) } },
    )
}
