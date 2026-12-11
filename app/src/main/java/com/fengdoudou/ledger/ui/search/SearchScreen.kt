package com.fengdoudou.ledger.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosConfirmDialog
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.IosSegmentedControl
import com.fengdoudou.ledger.ui.theme.LedgerRecordRow
import com.fengdoudou.ledger.ui.theme.LocalHideAmounts
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.MaskedYuan
import com.fengdoudou.ledger.util.toDisplayYuan
import com.fengdoudou.ledger.util.toIso
import com.fengdoudou.ledger.util.toLocalDate
import com.fengdoudou.ledger.util.toYuanString

@Composable
fun SearchScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onOpenRecord: (Long) -> Unit,
) {
    val query by viewModel.currentSearchQuery.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<RecordWithCategory?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val filtered = remember(results, filterIndex) {
        when (filterIndex) {
            1 -> results.filter { it.record.type == RecordType.EXPENSE }
            2 -> results.filter { it.record.type == RecordType.INCOME }
            else -> results
        }
    }
    val expSum = remember(filtered) {
        filtered.filter { it.record.type == RecordType.EXPENSE }.sumOf { it.record.amountCents }
    }
    val incSum = remember(filtered) {
        filtered.filter { it.record.type == RecordType.INCOME }.sumOf { it.record.amountCents }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    viewModel.setSearchQuery("")
                    onBack()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回", tint = IosGreen)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(IosFill)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text("搜索分类、备注或编号", color = MuteGray, fontSize = 15.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = viewModel::setSearchQuery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focus),
                        textStyle = TextStyle(fontSize = 16.sp, color = Ink),
                        singleLine = true,
                        cursorBrush = SolidColor(IosGreen),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.setSearchQuery("") },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(Icons.Outlined.Close, "清空", tint = MuteGray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        IosSegmentedControl(
            options = listOf("全部", "支出", "收入"),
            selectedIndex = filterIndex,
            onSelect = { filterIndex = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        when {
            query.isBlank() -> {
                Text(
                    "输入分类名、备注或咖啡编号，比如「餐饮」「午饭」",
                    color = MuteGray,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(24.dp),
                )
            }
            filtered.isEmpty() -> {
                Text(
                    "没有找到相关账单",
                    color = MuteGray,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(24.dp),
                )
            }
            else -> {
                val summary = buildString {
                    append("共 ${filtered.size} 笔")
                    if (expSum > 0L) append(" · 支出 ${expSum.toDisplayYuan()}")
                    if (incSum > 0L) append(" · 收入 ${incSum.toDisplayYuan()}")
                }
                Text(
                    summary,
                    color = MuteGray,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 6.dp),
                )
                IosGroupedCard(
                    Modifier
                        .padding(horizontal = 16.dp)
                        .weight(1f),
                ) {
                    LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
                        itemsIndexed(filtered, key = { _, item -> item.record.id }) { index, item ->
                            LedgerRecordRow(
                                item = item,
                                onOpen = onOpenRecord,
                                onLongPress = { pendingDelete = it },
                                showDivider = index != filtered.lastIndex,
                                subtitle = listOfNotNull(
                                    item.record.happenedAt.toLocalDate().toIso(),
                                    item.account.name,
                                    item.record.note.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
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
                viewModel.deleteRecord(item.record.id)
                pendingDelete = null
            },
        )
    }
}