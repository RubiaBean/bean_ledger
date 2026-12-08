package com.fengdoudou.ledger.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.IosGroupedCard
import com.fengdoudou.ledger.ui.theme.LedgerRecordRow
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.SoftBg
import com.fengdoudou.ledger.util.toIso
import com.fengdoudou.ledger.util.toLocalDate
import com.fengdoudou.ledger.util.toDisplayYuan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onOpenRecord: (Long) -> Unit,
) {
    val query by viewModel.currentSearchQuery.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<RecordWithCategory?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftBg)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                viewModel.setSearchQuery("")
                onBack()
            }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "返回", tint = IosGreen)
            }
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus),
                placeholder = { Text("搜索分类或备注", color = MuteGray) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = IosFill,
                    unfocusedContainerColor = IosFill,
                    cursorColor = IosGreen,
                ),
            )
        }

        when {
            query.isBlank() -> {
                Text(
                    "输入分类名或备注，比如「餐饮」「午饭」",
                    color = MuteGray,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(24.dp),
                )
            }
            results.isEmpty() -> {
                Text(
                    "没有找到相关账单",
                    color = MuteGray,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(24.dp),
                )
            }
            else -> {
                IosGroupedCard(Modifier.padding(horizontal = 16.dp)) {
                    LazyColumn {
                        itemsIndexed(results, key = { _, item -> item.record.id }) { index, item ->
                            LedgerRecordRow(
                                item = item,
                                onOpen = onOpenRecord,
                                onLongPress = { pendingDelete = it },
                                showDivider = index != results.lastIndex,
                                subtitle = listOfNotNull(
                                    item.record.happenedAt.toLocalDate().toIso(),
                                    item.record.note.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                            )
                        }
                    }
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
                    viewModel.deleteRecord(item.record.id)
                    pendingDelete = null
                }) { Text("删除", color = ExpenseRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            },
        )
    }
}
