package com.example.clockapp.data.local

import androidx.room.TypeConverter

class ClockTypeConverters {
    @TypeConverter
    fun fromDaySet(days: Set<Int>?): String {
        if (days.isNullOrEmpty()) return ""
        return days.joinToString(",")
    }

    @TypeConverter
    fun toDaySet(value: String?): Set<Int> {
        if (value.isNullOrBlank()) return emptySet()
        return value.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
    }
}
