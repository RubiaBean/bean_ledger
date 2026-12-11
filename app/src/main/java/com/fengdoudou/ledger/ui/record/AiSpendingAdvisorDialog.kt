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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fengdoudou.ledger.ai.AiSpendingAdvice
import com.fengdoudou.ledger.ui.LedgerViewModel
import com.fengdoudou.ledger.ui.theme.CardWhite
import com.fengdoudou.ledger.ui.theme.ExpenseRed
import com.fengdoudou.ledger.ui.theme.Ink
import com.fengdoudou.ledger.ui.theme.IosFill
import com.fengdoudou.ledger.ui.theme.IosFilledTextField
import com.fengdoudou.ledger.ui.theme.IosGreen
import com.fengdoudou.ledger.ui.theme.MuteGray
import com.fengdoudou.ledger.ui.theme.SharkGreenDark
import kotlinx.coroutines.launch

@Composable
fun AiSpendingAdvisorDialog(
    amountYuan: Double,
    onDismiss: () -> Unit,
    onGiveUp: () -> Unit = onDismiss,
    viewModel: LedgerViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var itemText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var advice by remember { mutableStateOf<AiSpendingAdvice?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = IosGreen,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    " 绿豆拔草参谋",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = Ink,
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (advice == null) {
                    Text(
                        "准备剁手 ¥%.2f？告诉绿豆你想买什么，结合本月结余帮你评估：".format(amountYuan),
                        fontSize = 13.sp,
                        color = MuteGray,
                    )
                    Spacer(Modifier.height(12.dp))
                    IosFilledTextField(
                        value = itemText,
                        onValueChange = { itemText = it },
                        placeholder = "例如：联名周边 / 新款外套",
                    )

                    if (isLoading) {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = IosGreen,
                                strokeWidth = 2.dp,
                            )
                            Text(
                                " 绿豆正在翻看本月账本并计算...",
                                fontSize = 13.sp,
                                color = MuteGray,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                } else {
                    val currentAdvice = advice!!
                    // Advice Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(IosFill)
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "拔草指数：",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Ink,
                            )
                            repeat(5) { index ->
                                val filled = index < currentAdvice.stars
                                Icon(
                                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = null,
                                    tint = if (filled) ExpenseRed else MuteGray.copy(alpha = 0.5f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            currentAdvice.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (currentAdvice.stars >= 4) ExpenseRed else SharkGreenDark,
                        )

                        Spacer(Modifier.height(8.dp))
                        Text(
                            currentAdvice.analysis,
                            fontSize = 13.sp,
                            color = Ink,
                            lineHeight = 18.sp,
                        )

                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardWhite)
                                .padding(10.dp),
                        ) {
                            Text(
                                "💡 绿豆建议：" + currentAdvice.suggestion,
                                fontSize = 12.sp,
                                color = MuteGray,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (advice == null) {
                TextButton(
                    onClick = {
                        if (itemText.isBlank()) {
                            Toast.makeText(context, "请先输入想买的物品", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        isLoading = true
                        scope.launch {
                            val result = viewModel.adviseImpulseSpending(itemText, amountYuan)
                            isLoading = false
                            result.fold(
                                onSuccess = { res -> advice = res },
                                onFailure = { err ->
                                    Toast.makeText(context, "参谋失败：${err.message}", Toast.LENGTH_LONG).show()
                                },
                            )
                        }
                    },
                    enabled = !isLoading,
                ) {
                    Text("让绿豆分析", color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                }
            } else {
                TextButton(onClick = onGiveUp) {
                    Text("听劝！不买了", color = SharkGreenDark, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (advice == null) "取消" else "还是要买", color = SharkGreenDark)
            }
        },
    )
}
