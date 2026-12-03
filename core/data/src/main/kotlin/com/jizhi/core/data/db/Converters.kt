package com.jizhi.core.data.db

import androidx.room.TypeConverter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Room 类型转换器
 *
 * 列表字段以 JSON 文本落库。
 * 旧版本曾用 `|||` 分隔符存储，本次直接改为 JSON，
 * 配合 destructive migration 重建数据库。
 */
class Converters {

    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(String.serializer())

    @TypeConverter
    fun fromStringList(list: List<String>?): String =
        json.encodeToString(listSerializer, list ?: emptyList())

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isEmpty()) emptyList() else json.decodeFromString(listSerializer, value)
}
