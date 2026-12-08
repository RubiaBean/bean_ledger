package com.fengdoudou.ledger.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.data.label
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object CsvExporter {
    private val timeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    fun share(context: Context, records: List<RecordWithCategory>) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "绿豆小账本_${System.currentTimeMillis()}.csv")
        file.writeText(buildCsv(records), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "绿豆小账本导出")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "导出账单"))
    }

    private fun buildCsv(records: List<RecordWithCategory>): String {
        val zone = ZoneId.systemDefault()
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("日期,类型,分类,账户,转入账户,金额,备注,编号")
        records.forEach { item ->
            val date = Instant.ofEpochMilli(item.record.happenedAt).atZone(zone).format(timeFmt)
            val type = item.record.type.label()
            val amount = item.record.amountCents.toYuanString()
            val note = item.record.note.replace("\"", "\"\"")
            val to = item.toAccount?.name.orEmpty()
            val coffeeNo = item.record.coffeeNo.replace("\"", "\"\"")
            sb.appendLine("$date,$type,${item.category.name},${item.account.name},$to,$amount,\"$note\",\"$coffeeNo\"")
        }
        return sb.toString()
    }
}
