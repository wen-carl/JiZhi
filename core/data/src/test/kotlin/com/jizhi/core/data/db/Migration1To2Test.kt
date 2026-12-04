package com.jizhi.core.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * v1 → v2 迁移测试。
 *
 * 背景：v0.0.1（已发布的 GitHub Release）用的是 schema v1 —— 列表字段以
 * `|||` 分隔存储，且多一列 `isFromWidget`。迁移到 v2 时必须保住用户的
 * **收藏标记**与**历史记录**：这两样无法从网络重新获取。此前用的是
 * `fallbackToDestructiveMigration()`，等于让所有 v1 用户升级即丢数据。
 *
 * 本测试不依赖 Room 的 `MigrationTestHelper`：直接按导出的 schema JSON
 * 建出 v1 库，跑迁移，再把结果与 schema 2.json 逐列比对 —— 覆盖了
 * Room 自身会做的结构校验。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Migration1To2Test {

    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var db: SupportSQLiteDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val createSql = schemaJson(1).createSql

        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null) // 内存库
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(createSql)
                    }

                    override fun onUpgrade(
                        db: SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int,
                    ) = Unit
                })
                .build()
        )
        db = helper.writableDatabase
    }

    @After
    fun tearDown() {
        helper.close()
    }

    @Test
    fun `迁移后收藏标记与历史时间被保留`() {
        insertV1Row()

        MIGRATION_1_2.migrate(db)

        db.query("SELECT * FROM `sentences`").use { c ->
            assertTrue("迁移后应仍有 1 行", c.moveToFirst())

            assertEquals("s1", c.getString(c.getColumnIndexOrThrow("id")))
            assertEquals("春眠不觉晓", c.getString(c.getColumnIndexOrThrow("content")))
            assertEquals(1, c.getInt(c.getColumnIndexOrThrow("isFavorite")))
            assertEquals(
                CREATED_AT,
                c.getLong(c.getColumnIndexOrThrow("createdAt"))
            )
            assertEquals(100, c.getInt(c.getColumnIndexOrThrow("popularity")))
        }
    }

    @Test
    fun `迁移后列表字段由竖线分隔改为 JSON 且能被 Converters 读回`() {
        insertV1Row()

        MIGRATION_1_2.migrate(db)

        val converters = Converters()
        db.query("SELECT `originContentList`, `translateList` FROM `sentences`").use { c ->
            assertTrue(c.moveToFirst())

            val origin = c.getString(0)
            val translate = c.getString(1)

            assertEquals("""["春眠不觉晓","处处闻啼鸟"]""", origin)
            assertEquals("[]", translate)

            // 关键：迁移后的编码必须与 Converters 的解码端严格匹配，
            // 否则 Room 读回时 JSON 解析会抛异常。
            assertEquals(
                listOf("春眠不觉晓", "处处闻啼鸟"),
                converters.toStringList(origin)
            )
            assertEquals(emptyList<String>(), converters.toStringList(translate))
        }
    }

    @Test
    fun `迁移后表结构与导出的 v2 schema 逐列一致`() {
        insertV1Row()

        MIGRATION_1_2.migrate(db)

        val expected = schemaJson(2)
        val actual = tableColumns(db, "sentences")

        assertEquals(expected.columns.keys, actual.keys)
        expected.columns.forEach { (column, spec) ->
            assertEquals(
                "列 $column 的类型不符",
                spec.affinity,
                actual.getValue(column).first
            )
            assertEquals(
                "列 $column 的 notNull 不符",
                spec.notNull,
                actual.getValue(column).second
            )
        }
    }

    @Test
    fun `迁移后 isFromWidget 列被移除`() {
        insertV1Row()
        assertTrue("v1 库应含 isFromWidget 列", "isFromWidget" in tableColumns(db, "sentences"))

        MIGRATION_1_2.migrate(db)

        assertFalse(
            "v2 已删除 isFromWidget 字段",
            "isFromWidget" in tableColumns(db, "sentences")
        )
    }

    // ---------- 测试夹具 ----------

    private fun insertV1Row() {
        db.execSQL(
            """
            INSERT INTO `sentences` (
                `id`, `content`, `originContentList`, `translateList`, `popularity`,
                `title`, `dynasty`, `author`, `matchTags`, `recommendedReason`,
                `cacheAt`, `createdAt`, `isFavorite`, `isFromWidget`
            ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            """.trimIndent(),
            arrayOf<Any?>(
                "s1",
                "春眠不觉晓",
                "春眠不觉晓|||处处闻啼鸟", // v1 的 ||| 分隔格式
                "",                       // v1 的空列表也是空串
                100,
                "春晓",
                "唐",
                "孟浩然",
                "春天|早春",
                "清晨",
                "2026-01-01",
                CREATED_AT,
                1,   // isFavorite
                0    // isFromWidget
            )
        )
    }

    private fun tableColumns(
        db: SupportSQLiteDatabase,
        table: String,
    ): Map<String, Pair<String, Boolean>> {
        val result = linkedMapOf<String, Pair<String, Boolean>>()
        db.query("PRAGMA table_info(`$table`)").use { c ->
            val nameIdx = c.getColumnIndexOrThrow("name")
            val typeIdx = c.getColumnIndexOrThrow("type")
            val notNullIdx = c.getColumnIndexOrThrow("notnull")
            while (c.moveToNext()) {
                result[c.getString(nameIdx)] =
                    c.getString(typeIdx) to (c.getInt(notNullIdx) != 0)
            }
        }
        return result
    }

    /** 从导出的 Room schema JSON 中读取建表语句与列定义。 */
    private data class Schema(
        val createSql: String,
        val columns: Map<String, ColumnSpec>,
    )

    private data class ColumnSpec(val affinity: String, val notNull: Boolean)

    private fun schemaJson(version: Int): Schema {
        val json = JSONObject(schemaFile(version).readText())
        val entity = json.getJSONObject("database")
            .getJSONArray("entities")
            .getJSONObject(0)

        val tableName = entity.getString("tableName")
        val createSql = entity.getString("createSql").replace("\${TABLE_NAME}", tableName)

        val columns = linkedMapOf<String, ColumnSpec>()
        val fields = entity.getJSONArray("fields")
        for (i in 0 until fields.length()) {
            val field = fields.getJSONObject(i)
            columns[field.getString("columnName")] = ColumnSpec(
                affinity = field.getString("affinity"),
                notNull = field.getBoolean("notNull")
            )
        }
        return Schema(createSql, columns)
    }

    /** 定位导出的 schema JSON：从当前工作目录逐级向上找。 */
    private fun schemaFile(version: Int): File {
        val relativePaths = listOf(
            "schemas/com.jizhi.core.data.db.JiZhiDatabase/$version.json",
            "core/data/schemas/com.jizhi.core.data.db.JiZhiDatabase/$version.json"
        )
        var dir: File? = File(".").absoluteFile
        while (dir != null) {
            for (relative in relativePaths) {
                val candidate = File(dir, relative)
                if (candidate.isFile) return candidate
            }
            dir = dir.parentFile
        }
        error(
            "找不到 schema $version.json；已从 ${File(".").absolutePath} 向上查找：$relativePaths"
        )
    }

    private companion object {
        const val CREATED_AT = 1700000000000L
    }
}
