package com.fengdoudou.ledger

import com.fengdoudou.ledger.data.RecordType
import com.fengdoudou.ledger.util.CsvImporter
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvImporterTest {
    @Test
    fun parse_supportsQuotedNotesNewFormatLegacyFormatAndCountsFailures() {
        val csv = listOf(
            "日期,类型,分类,账户,转入账户,金额,备注,编号",
            "2026-12-10 12:30,支出,餐饮,微信,,28.50,\"午饭,加蛋\",",
            "2026-12-10 08:15,支出,咖啡,支付宝,,18.00,\"瑞幸 \"\"生椰\"\"\",A018",
            "2026-12-11,转账,转账,微信,银行卡,500.00,提现,",
            "无效日期,支出,餐饮,微信,,10.00,坏行,",
        ).joinToString("\n")

        val parsed = CsvImporter.parse(csv)
        assertEquals(3, parsed.rows.size)
        assertEquals(1, parsed.failed)

        assertEquals(RecordType.EXPENSE, parsed.rows[0].type)
        assertEquals(2850L, parsed.rows[0].amountCents)
        assertEquals("午饭,加蛋", parsed.rows[0].note)

        assertEquals("瑞幸 \"生椰\"", parsed.rows[1].note)
        assertEquals("A018", parsed.rows[1].coffeeNo)

        assertEquals(RecordType.TRANSFER, parsed.rows[2].type)
        assertEquals("微信", parsed.rows[2].accountName)
        assertEquals("银行卡", parsed.rows[2].toAccountName)
        assertEquals(50000L, parsed.rows[2].amountCents)
    }

    @Test
    fun parse_supportsLegacyFiveColumnFormat() {
        val csv = """
            日期,类型,分类,金额,备注
            2026-11-01,收入,工资,¥8500.00,10月工资
        """.trimIndent()

        val parsed = CsvImporter.parse(csv)
        assertEquals(1, parsed.rows.size)
        assertEquals(0, parsed.failed)
        assertEquals(RecordType.INCOME, parsed.rows[0].type)
        assertEquals(850000L, parsed.rows[0].amountCents)
        assertEquals("", parsed.rows[0].accountName)
    }
}