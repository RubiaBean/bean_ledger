package com.fengdoudou.zdm.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.fengdoudou.zdm.data.categoryKind
import com.fengdoudou.zdm.data.platformKind
import com.fengdoudou.zdm.domain.DealCard
import java.io.File

object CsvExporter {
    fun share(context: Context, cards: List<DealCard>) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "绿豆好价_${System.currentTimeMillis()}.csv")
        file.writeText(build(cards), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "绿豆好价导出")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "导出价格"))
    }

    private fun build(cards: List<DealCard>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("商品,规格,分类,平台,店铺,到手价,标价,优惠,时间")
        cards.forEach { card ->
            card.quotes.sortedBy { it.recordedAt }.forEach { quote ->
                sb.appendLine(
                    listOf(
                        card.product.name,
                        card.product.spec,
                        card.product.categoryKind.label,
                        quote.platformKind.label,
                        quote.shopName,
                        quote.priceCents.toYuanLabel().removePrefix("¥"),
                        quote.listCents?.toYuanLabel()?.removePrefix("¥").orEmpty(),
                        quote.promoNote,
                        quote.recordedAt.toDateTimeLabel(),
                    ).joinToString(",") { cell ->
                        "\"${cell.replace("\"", "\"\"")}\""
                    },
                )
            }
        }
        return sb.toString()
    }
}
