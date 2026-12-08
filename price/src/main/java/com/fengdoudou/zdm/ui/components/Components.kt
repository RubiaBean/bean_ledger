package com.fengdoudou.zdm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fengdoudou.zdm.data.QuoteEntity
import com.fengdoudou.zdm.data.ShopPlatform
import com.fengdoudou.zdm.data.platformKind
import com.fengdoudou.zdm.domain.DealCard
import com.fengdoudou.zdm.domain.Verdict
import com.fengdoudou.zdm.domain.chartPoints
import com.fengdoudou.zdm.ui.theme.ZdmColors
import com.fengdoudou.zdm.util.toDayLabel
import com.fengdoudou.zdm.util.toYuanLabel
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Verdict.tone(): Pair<Color, Color> = when (this) {
    Verdict.HISTORIC_LOW -> ZdmColors.Red to Color.White
    Verdict.NEAR_LOW -> ZdmColors.Amber to Color.White
    Verdict.GOOD -> ZdmColors.Good to Color.White
    Verdict.FAIR -> ZdmColors.Blue to Color.White
    Verdict.HIGH -> ZdmColors.Muted to Color.White
    Verdict.WAIT -> ZdmColors.Amber to Color.White
}

fun ShopPlatform.color(): Color = when (this) {
    ShopPlatform.JD -> Color(0xFFE23B2F)
    ShopPlatform.TMALL -> Color(0xFFFF0036)
    ShopPlatform.TAOBAO -> Color(0xFFFF6A00)
    ShopPlatform.PDD -> Color(0xFFC81E1E)
    ShopPlatform.DOUYIN -> Color(0xFF161823)
    ShopPlatform.SUNING -> Color(0xFFFF6600)
    ShopPlatform.OFFICIAL -> Color(0xFF1F6B4A)
    ShopPlatform.OTHER -> ZdmColors.Muted
}

@Composable
fun VerdictChip(verdict: Verdict, ready: Boolean) {
    val (bg, fg) = if (!ready) ZdmColors.Line to ZdmColors.Muted else verdict.tone()
    Text(
        text = if (ready) verdict.label else "样本少",
        color = fg,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun PriceText(cents: Long, size: Int = 28) {
    Text(
        text = cents.toYuanLabel(),
        color = ZdmColors.Red,
        fontSize = size.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier,
    )
}

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = ZdmColors.Card),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ZdmColors.Line),
        ) {
            Box(Modifier.padding(16.dp)) { content() }
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = ZdmColors.Card),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ZdmColors.Line),
        ) {
            Box(Modifier.padding(16.dp)) { content() }
        }
    }
}

@Composable
fun RedButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ZdmColors.Red, contentColor = Color.White),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun YuanField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onValue: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValue(raw.filter { it.isDigit() || it == '.' }.let { filtered ->
                val dot = filtered.indexOf('.')
                if (dot < 0) filtered else filtered.substring(0, dot + 1) + filtered.substring(dot + 1).replace(".", "").take(2)
            })
        },
        label = { Text(label) },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        prefix = { Text("¥") },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
        ),
        colors = fieldColors(),
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ZdmColors.Red,
    cursorColor = ZdmColors.Red,
    focusedLabelColor = ZdmColors.Red,
)

@Composable
fun HomeDealCard(card: DealCard, onClick: () -> Unit) {
    val insight = card.insight
    SoftCard(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.product.emoji, fontSize = 28.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        card.product.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(card.product.spec, color = ZdmColors.Muted, fontSize = 12.sp, maxLines = 1)
                }
                if (insight != null) VerdictChip(insight.verdict, insight.ready)
            }
            if (insight == null) {
                Text("还没有价格", color = ZdmColors.Muted)
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    PriceText(insight.currentCents)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (insight.ready) "指数 ${insight.score}" else "再记几笔",
                        color = ZdmColors.Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    "${insight.shopName} · ${insight.platformLabel} · ${vsAverageText(insight.vsAveragePct)}",
                    color = ZdmColors.Ink,
                    fontSize = 13.sp,
                )
                Text(
                    "30天低 ${insight.low30?.toYuanLabel() ?: "—"}   均价 ${insight.average.toYuanLabel()}",
                    color = ZdmColors.Muted,
                    fontSize = 12.sp,
                )
                card.story?.inflated?.let {
                    Text("疑似先涨后降", color = ZdmColors.Amber, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                card.story?.compared?.let {
                    Text(it, color = ZdmColors.Muted, fontSize = 12.sp)
                }
                card.story?.outlook?.let {
                    Text(it, color = ZdmColors.Ink, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun CompareCard(card: DealCard, onClick: () -> Unit) {
    val insight = card.insight
    val cheapest = card.offers.firstOrNull()?.id
    SoftCard(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.product.emoji, fontSize = 26.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.product.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(card.product.spec, color = ZdmColors.Muted, fontSize = 12.sp, maxLines = 1)
                }
                if (insight != null) VerdictChip(insight.verdict, insight.ready)
            }
            if (card.offers.isEmpty()) {
                Text("还没有价格，点进去记一笔", color = ZdmColors.Muted, fontSize = 13.sp)
            } else {
                card.offers.forEach { offer ->
                    OfferLine(offer, cheapest = offer.id == cheapest)
                }
                if (card.offers.size >= 2) {
                    val spread = card.offers.last().priceCents - card.offers.first().priceCents
                    Text(
                        "平台价差 ${spread.toYuanLabel()} · ${insight?.let { vsAverageText(it.vsAveragePct) } ?: ""}",
                        color = ZdmColors.Muted,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
fun OfferLine(offer: QuoteEntity, cheapest: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(offer.platformKind.color()),
        )
        Spacer(Modifier.width(8.dp))
        Text(offer.platformKind.label, fontSize = 13.sp, modifier = Modifier.width(52.dp))
        Text(
            offer.shopName,
            fontSize = 13.sp,
            color = ZdmColors.Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (cheapest) {
            Text(
                "最低",
                color = ZdmColors.Red,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
        Text(offer.priceCents.toYuanLabel(), fontWeight = FontWeight.SemiBold, color = if (cheapest) ZdmColors.Red else ZdmColors.Ink)
    }
}

@Composable
fun WatchCard(card: DealCard, onClick: () -> Unit) {
    val current = card.insight?.currentCents
    val target = card.product.targetCents
    SoftCard(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.product.emoji, fontSize = 26.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.product.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (current == null) "还没有价格" else "当前 ${current.toYuanLabel()} · ${card.insight?.shopName.orEmpty()}",
                        color = ZdmColors.Muted,
                        fontSize = 12.sp,
                    )
                }
            }
            when {
                target == null -> Text("已关注，还没设目标价", color = ZdmColors.Muted, fontSize = 13.sp)
                current == null -> Text("目标 ${target.toYuanLabel()}", fontSize = 13.sp)
                current <= target -> {
                    Text("已到价，低于目标 ${(target - current).toYuanLabel()}", color = ZdmColors.Good, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                        color = ZdmColors.Good,
                        trackColor = ZdmColors.GoodSoft,
                    )
                }
                else -> {
                    Text("目标 ${target.toYuanLabel()} · 还差 ${(current - target).toYuanLabel()}", fontSize = 13.sp)
                    LinearProgressIndicator(
                        progress = { (target.toFloat() / current.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                        color = ZdmColors.Red,
                        trackColor = ZdmColors.RedSoft,
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryChart(quotes: List<QuoteEntity>, days: Int?, modifier: Modifier = Modifier) {
    val points = remember(quotes, days) { chartPoints(quotes, days) }
    if (points.size < 2) {
        Text("这个范围里价格点还不够画曲线", color = ZdmColors.Muted, fontSize = 13.sp)
        return
    }
    val minPrice = points.minOf { it.second }
    val maxPrice = points.maxOf { it.second }
    val dayFmt = remember { DateTimeFormatter.ofPattern("M/d", Locale.CHINA) }
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(maxPrice.toYuanLabel(), color = ZdmColors.Muted, fontSize = 11.sp)
            Text("最低 ${minPrice.toYuanLabel()}", color = ZdmColors.Red, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(168.dp)
                .padding(vertical = 6.dp),
        ) {
            val span = (maxPrice - minPrice).coerceAtLeast(1L).toFloat()
            val minX = points.first().first.toEpochDay().toFloat()
            val maxX = points.last().first.toEpochDay().toFloat().let { if (it == minX) it + 1f else it }
            fun x(day: Long) = (day - minX) / (maxX - minX) * size.width
            fun y(price: Long) = (1f - (price - minPrice) / span) * size.height
            drawLine(
                color = ZdmColors.Line,
                start = Offset(0f, y(minPrice)),
                end = Offset(size.width, y(minPrice)),
                strokeWidth = 1.dp.toPx(),
            )
            val line = Path()
            val fill = Path()
            points.forEachIndexed { index, (day, price) ->
                val px = x(day.toEpochDay())
                val py = y(price)
                if (index == 0) {
                    line.moveTo(px, py)
                    fill.moveTo(px, py)
                } else {
                    line.lineTo(px, py)
                    fill.lineTo(px, py)
                }
            }
            val lastX = x(points.last().first.toEpochDay())
            val firstX = x(points.first().first.toEpochDay())
            fill.lineTo(lastX, size.height)
            fill.lineTo(firstX, size.height)
            fill.close()
            drawPath(fill, ZdmColors.Red.copy(alpha = 0.12f))
            drawPath(
                line,
                ZdmColors.Red,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            val end = points.last()
            drawCircle(ZdmColors.Red, radius = 4.dp.toPx(), center = Offset(x(end.first.toEpochDay()), y(end.second)))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(points.first().first.format(dayFmt), color = ZdmColors.Muted, fontSize = 11.sp)
            Text(points.last().first.format(dayFmt), color = ZdmColors.Muted, fontSize = 11.sp)
        }
    }
}

fun vsAverageText(percent: Int): String = when {
    percent < 0 -> "比均价低 ${-percent}%"
    percent > 0 -> "比均价高 $percent%"
    else -> "接近均价"
}

@Composable
fun EmptyHint(title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        Text(body, color = ZdmColors.Muted, fontSize = 13.sp)
    }
}
