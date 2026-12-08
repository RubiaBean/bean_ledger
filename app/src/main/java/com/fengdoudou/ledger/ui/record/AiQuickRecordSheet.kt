package com.fengdoudou.ledger.ui.record

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fengdoudou.ledger.ai.AiParsedRecord
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.IncomeGreen
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.util.toDisplayYuan
import kotlinx.coroutines.launch

@Composable
fun AiQuickRecordDialog(
    onDismiss: () -> Unit,
    viewModel: LedgerViewModel,
    onSuccess: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var parsedList by remember { mutableStateOf<List<AiParsedRecord>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = IosGreen,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    " 绿豆大白话记账",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Ink,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (parsedList.isEmpty()) {
                    Text(
                        "像跟朋友聊天一样，输入一句话（支持单笔、多笔、AA制）：",
                        fontSize = 13.sp,
                        color = MuteGray,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                "例如：\n• 晚上和朋友吃火锅260AA每人130\n• 早餐包子6块，中午外卖25\n• 发工资了到账8500",
                                fontSize = 13.sp,
                                color = MuteGray.copy(alpha = 0.7f),
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IosGreen,
                            focusedLabelColor = IosGreen,
                            cursorColor = IosGreen,
                            focusedContainerColor = IosFill,
                            unfocusedContainerColor = IosFill,
                        ),
                    )

                    if (isLoading) {
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = IosGreen,
                                strokeWidth = 2.dp,
                            )
                            Text(
                                " 绿豆正在解析账单...",
                                fontSize = 13.sp,
                                color = MuteGray,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        "绿豆为你识别出 ${parsedList.size} 笔账单，请核对：",
                        fontSize = 13.sp,
                        color = MuteGray,
                    )
                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        parsedList.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(IosFill)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (item.type == RecordType.EXPENSE) ExpenseRed.copy(alpha = 0.12f) else IncomeGreen.copy(alpha = 0.12f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        if (item.type == RecordType.EXPENSE) "支出" else "收入",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.type == RecordType.EXPENSE) ExpenseRed else IncomeGreen,
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .padding(start = 10.dp)
                                        .weight(1f),
                                ) {
                                    Text(
                                        item.suggestedCategory.ifBlank { "默认" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Ink,
                                    )
                                    if (item.note.isNotBlank()) {
                                        Text(
                                            item.note,
                                            fontSize = 12.sp,
                                            color = MuteGray,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Text(
                                    item.amountCents.toDisplayYuan(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.type == RecordType.EXPENSE) Ink else IncomeGreen,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (parsedList.isEmpty()) {
                Button(
                    onClick = {
                        if (inputText.isBlank()) {
                            Toast.makeText(context, "请先输入记账内容", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isLoading = true
                        scope.launch {
                            val res = viewModel.parseNaturalLanguage(inputText)
                            isLoading = false
                            res.fold(
                                onSuccess = { list ->
                                    if (list.isEmpty()) {
                                        Toast.makeText(context, "未识别出有效金额，请补充金额信息", Toast.LENGTH_SHORT).show()
                                    } else {
                                        parsedList = list
                                    }
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, "解析失败：${err.message}", Toast.LENGTH_LONG).show()
                                },
                            )
                        }
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = IosGreen),
                ) {
                    Text("智能识别", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = {
                        viewModel.batchInsertAiRecords(parsedList) {
                            Toast.makeText(context, "已成功记入 ${parsedList.size} 笔账单！🎉", Toast.LENGTH_SHORT).show()
                            onSuccess()
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IosGreen),
                ) {
                    Text("确认记入 (${parsedList.size}笔)", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (parsedList.isNotEmpty()) {
                        parsedList = emptyList()
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text(if (parsedList.isNotEmpty()) "重新输入" else "取消", color = MuteGray)
            }
        },
    )
}
