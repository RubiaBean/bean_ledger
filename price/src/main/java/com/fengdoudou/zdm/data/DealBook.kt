package com.fengdoudou.zdm.data

interface DealBook {
    suspend fun expense(categoryLabel: String, cents: Long, note: String): Long?
    suspend fun income(cents: Long, note: String): Long?
    suspend fun remove(recordId: Long)
    suspend fun monthRemainingCents(): Long?
}

object DealBooks {
    @Volatile
    var current: DealBook? = null
}
