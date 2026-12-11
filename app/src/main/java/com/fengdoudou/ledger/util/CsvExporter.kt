package com.fengdoudou.ledger.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.core.content.FileProvider
import com.fengdoudou.ledger.data.RecordWithCategory
import com.fengdoudou.ledger.data.label
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object CsvExporter {
    private val timeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    suspend fun writeExportFile(context: Context, records: List<RecordWithCategory>): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "绿豆小账本_${System.currentTimeMillis()}.csv")
            file.writeText(buildCsv(records), Charsets.UTF_8)
            file
        }

    fun share(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "绿豆小账本导出")
            clipData = ClipData.newRawUri("csv", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "导出账单")
        if (context !is android.app.Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canResolve = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null ||
            context.packageManager.resolveActivity(chooser, PackageManager.MATCH_DEFAULT_ONLY) != null
        if (!canResolve) {
            Toast.makeText(context, "没有可分享的应用", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching { context.startActivity(chooser) }.onFailure {
            Toast.makeText(context, "无法打开分享面板", Toast.LENGTH_SHORT).show()
        }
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
