package com.nammashaale.inventory.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun fromStatus(status: AssetStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): AssetStatus = AssetStatus.valueOf(value)
}
