package com.jizhi.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 「当前诗」不被清空、也不被历史裁剪
 *
 * 当前诗是小组件与首页正指着的那首 —— 它不是「看过的其他诗」。
 * 删掉的话小组件会退回内置默认句，首页也与小组件对不上了。
 *
 * 它的 `createdAt` 还可能很旧：重复拉到同一首时会保留原值，
 * 所以按 `createdAt` 裁剪时它也会被裁掉，必须单独排除。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SentenceDaoCurrentTest {

    private lateinit var db: JiZhiDatabase
    private lateinit var dao: SentenceDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, JiZhiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.sentenceDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun entity(
        id: String,
        createdAt: Long = 0L,
        favorite: Boolean = false
    ) = SentenceEntity(
        id = id,
        content = "内容 $id",
        popularity = 0,
        title = "标题 $id",
        dynasty = "宋",
        author = "作者",
        createdAt = createdAt,
        isFavorite = favorite
    )

    @Test
    fun 清空历史会留下当前诗() = runTest {
        dao.insert(entity("current", createdAt = 1L))
        dao.insert(entity("other", createdAt = 2L))

        dao.deleteAllExcept("current")

        val remaining = dao.getAllSentencesList()
        assertEquals("只应剩下当前诗", 1, remaining.size)
        assertEquals("current", remaining.first().id)
    }

    @Test
    fun 没有当前诗时清空历史会清空全部() = runTest {
        dao.insert(entity("a"))
        dao.insert(entity("b"))

        dao.deleteAllExcept("")

        assertTrue(dao.getAllSentencesList().isEmpty())
    }

    @Test
    fun 历史裁剪不会裁掉当前诗() = runTest {
        // 当前诗的 createdAt 很旧 —— 保留窗口只有 1 条时它本来会被裁掉
        dao.insert(entity("current", createdAt = 1L))
        dao.insert(entity("newest", createdAt = 100L))

        dao.deleteOldData(keepCount = 1, keepId = "current")

        val remaining = dao.getAllSentencesList().map { it.id }
        assertTrue("当前诗应留下", remaining.contains("current"))
        assertTrue("保留窗口内的新句应留下", remaining.contains("newest"))
    }

    @Test
    fun 历史裁剪仍会裁掉窗口外的旧句且不动收藏() = runTest {
        dao.insert(entity("old", createdAt = 1L))
        dao.insert(entity("newest", createdAt = 100L))
        dao.insert(entity("favorite", createdAt = 2L, favorite = true))

        dao.deleteOldData(keepCount = 1, keepId = "current")

        val remaining = dao.getAllSentencesList().map { it.id }
        assertFalse("窗口外的旧句应被裁掉", remaining.contains("old"))
        assertTrue("收藏项永不被裁", remaining.contains("favorite"))
        assertTrue(remaining.contains("newest"))
    }
}
