package com.fengdoudou.ledger.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromType(value: RecordType): String = value.name

    @TypeConverter
    fun toType(value: String): RecordType = RecordType.valueOf(value)

    @TypeConverter
    fun fromFrequency(value: RecurringFrequency): String = value.name

    @TypeConverter
    fun toFrequency(value: String): RecurringFrequency = RecurringFrequency.valueOf(value)
}
