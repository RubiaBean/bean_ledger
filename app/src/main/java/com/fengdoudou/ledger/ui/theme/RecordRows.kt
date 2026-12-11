package com.fengdoudou.ledger.ui.theme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fengdoudou.ledger.data.DayGroup
import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.util.toDayTitle
import com.fengdoudou.ledger.util.toLocalDate
import com.fengdoudou.ledger.ui.theme.LocalHideAmounts
import com.fengdoudou.ledger.util.toDisplayYuan

/** 微信会话列表：左 12、头像 48、间距 12、分割线从文字齐平。 */
private val ListInset = 12.dp
private val ListIcon = 36.dp
private val ListIconGap = 12.dp
private val ListDividerStart = ListInset + ListIcon + ListIconGap

@Composable
fun LedgerDayHeader(group: DayGroup) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(DayBar)
            .padding(horizontal = ListInset, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(group.dayStart.toLocalDate().toDayTitle(), color = MuteGray, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        if (group.expenseCents > 0) {
            Text("支出: ${group.expenseCents.toDisplayYuan()}", color = MuteGray, fontSize = 12.sp)
        }
        if (group.incomeCents > 0) {
            Text("  收入: ${group.incomeCents.toDisplayYuan()}", color = MuteGray, fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LedgerRecordRow(
    item: RecordWithCategory,
    onOpen: (Long) -> Unit,
    onLongPress: (RecordWithCategory) -> Unit,
    showDivider: Boolean = true,
    subtitle: String? = recordSubtitle(item),
) {
    Column(Modifier.background(CardWhite)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .combinedClickable(
                    onClick = { onOpen(item.record.id) },
                    onLongClick = { onLongPress(item) },
                )
                .padding(horizontal = ListInset, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryGlyph(item.category, size = ListIcon)
            Column(Modifier.padding(start = ListIconGap).weight(1f)) {
                Text(
                    item.displayTitle(),
                    fontSize = 16.sp,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        color = MuteGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val masked = LocalHideAmounts.current
            val sign = when {
                masked -> ""
                item.record.type == RecordType.EXPENSE -> "-"
                item.record.type == RecordType.INCOME -> "+"
                else -> ""
            }
            val amountColor = when {
                masked -> Ink
                item.record.type == RecordType.INCOME -> IncomeGreen
                item.record.type == RecordType.TRANSFER -> MuteGray
                else -> Ink
            }
            Text(
                "$sign${item.record.amountCents.toDisplayYuan()}",
                color = amountColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        if (showDivider) {
            IosHairline(Modifier.padding(start = ListDividerStart))
        }
    }
}

private fun recordSubtitle(item: RecordWithCategory): String? {
    val parts = buildList {
        if (item.record.type != RecordType.TRANSFER) add(item.account.name)
        if (item.record.coffeeNo.isNotBlank()) add("编号 ${item.record.coffeeNo}")
        if (item.record.note.isNotBlank()) add(item.record.note)
        if (item.record.photoPath.isNotBlank()) add("有照片")
    }
    return parts.joinToString(" · ").ifBlank { null }
}
