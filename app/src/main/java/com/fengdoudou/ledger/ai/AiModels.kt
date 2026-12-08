package com.fengdoudou.ledger.ai

import com.fengdoudou.ledger.data.RecordType

enum class AiPersonality(val label: String, val tag: String, val description: String) {
    HEALING("治愈夸夸", "治愈", "温暖治愈又可爱的风格，多鼓励夸奖，善于发现省钱亮点"),
    ROAST("毒舌损友", "毒舌", "幽默犀利的损友风格，一针见血指出乱花钱，让人又气又笑并管住钱包"),
    RATIONAL("理智学霸", "理智", "严谨冷静的财务分析风格，用数据说话，注重预算控制与长期储蓄");

    companion object {
        fun fromName(name: String?): AiPersonality =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: HEALING
    }
}

data class AiParsedRecord(
    val amountCents: Long,
    val type: RecordType = RecordType.EXPENSE,
    val suggestedCategory: String = "",
    val note: String = "",
    val happenedAt: Long? = null,
)

data class AiSpendingAdvice(
    val stars: Int, // 1 到 5 颗星，星数越高越不建议买（拔草指数）
    val title: String, // 简短结论，如："建议先放购物车冷敷3天！"
    val analysis: String, // 一针见血的分析
    val suggestion: String, // 替代或省钱方案
)

sealed class AiResult<out T> {
    data class Success<T>(val data: T) : AiResult<T>()
    data class Error(val message: String) : AiResult<Nothing>()
}
