package com.jizhi.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * 数据库迁移。
 *
 * ## v1 → v2
 *
 * v1 是 v0.0.1（GitHub Release 已发布版本）使用的结构，与 v2 有两处差异：
 *
 * 1. **列表字段的存储格式**：v1 用 `|||` 分隔符（见 91bc5a9 的 Converters），
 *    v2 改为 JSON 数组。
 * 2. **多一列 `isFromWidget`**：该字段在 v2 中已删除（其读写点从未被使用）。
 *
 * 迁移**必须保留用户的收藏标记（`isFavorite`）与历史记录（`createdAt`）**——
 * 这两样无法从网络重新获取，此前用 `fallbackToDestructiveMigration()` 一把
 * 重建数据库，等于让所有 v1 用户在升级时丢掉收藏与历史。
 *
 * 由于 v1 的 `|||` 串无法用纯 SQL 正确转成 JSON 数组（需要处理引号、
 * 反斜杠等转义），这里在 Kotlin 侧逐行转换后再写回。
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1) 按 v2 结构建新表（表名先避开旧的 sentences）
        db.execSQL(CREATE_SENTENCES_V2)

        // 2) 逐行搬运，同时把 ||| 串转成 JSON 数组
        copyRows(db)

        // 3) 删旧表，新表改名到位
        db.execSQL("DROP TABLE `sentences`")
        db.execSQL("ALTER TABLE `sentences_v2` RENAME TO `sentences`")
    }
}

/** v2 的 sentences 表结构，与导出的 schema 2.json 逐字一致。 */
private const val CREATE_SENTENCES_V2 =
    "CREATE TABLE IF NOT EXISTS `sentences_v2` (" +
        "`id` TEXT NOT NULL, " +
        "`content` TEXT NOT NULL, " +
        "`originContentList` TEXT NOT NULL, " +
        "`translateList` TEXT NOT NULL, " +
        "`popularity` INTEGER NOT NULL, " +
        "`title` TEXT NOT NULL, " +
        "`dynasty` TEXT NOT NULL, " +
        "`author` TEXT NOT NULL, " +
        "`matchTags` TEXT NOT NULL, " +
        "`recommendedReason` TEXT NOT NULL, " +
        "`cacheAt` TEXT NOT NULL, " +
        "`createdAt` INTEGER NOT NULL, " +
        "`isFavorite` INTEGER NOT NULL, " +
        "PRIMARY KEY(`id`))"

/** v1 与 v2 都存在的列（v1 多出的 isFromWidget 在此被丢弃）。 */
private const val SHARED_COLUMNS =
    "id, content, originContentList, translateList, popularity, title, " +
        "dynasty, author, matchTags, recommendedReason, cacheAt, createdAt, isFavorite"

/** v1 的列表分隔符。 */
private const val LEGACY_SEPARATOR = "|||"

private val json = Json { ignoreUnknownKeys = true }
private val listSerializer = ListSerializer(String.serializer())

/**
 * 把 v1 的 `|||` 分隔串转成 v2 的 JSON 数组文本。
 *
 * 编码方式必须与 [Converters.fromStringList] 完全一致，否则 Room 读回时
 * 会因为 JSON 解析失败而抛异常。
 */
private fun encodeLegacyList(raw: String): String {
    val list = if (raw.isEmpty()) emptyList() else raw.split(LEGACY_SEPARATOR)
    return json.encodeToString(listSerializer, list)
}

/** 把 v1 的每一行搬进 v2 的新表。 */
private fun copyRows(db: SupportSQLiteDatabase) {
    val insert = db.compileStatement(
        "INSERT INTO `sentences_v2` ($SHARED_COLUMNS) " +
            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"
    )
    try {
        db.query("SELECT $SHARED_COLUMNS FROM `sentences`").use { cursor ->
            while (cursor.moveToNext()) {
                insert.clearBindings()
                insert.bindString(1, cursor.getString(0))   // id
                insert.bindString(2, cursor.getString(1))   // content
                insert.bindString(3, encodeLegacyList(cursor.getString(2)))
                insert.bindString(4, encodeLegacyList(cursor.getString(3)))
                insert.bindLong(5, cursor.getLong(4))       // popularity
                insert.bindString(6, cursor.getString(5))   // title
                insert.bindString(7, cursor.getString(6))   // dynasty
                insert.bindString(8, cursor.getString(7))   // author
                insert.bindString(9, cursor.getString(8))   // matchTags
                insert.bindString(10, cursor.getString(9))  // recommendedReason
                insert.bindString(11, cursor.getString(10)) // cacheAt
                insert.bindLong(12, cursor.getLong(11))      // createdAt
                insert.bindLong(13, cursor.getInt(12).toLong()) // isFavorite
                insert.executeInsert()
            }
        }
    } finally {
        insert.close()
    }
}
