package com.jizhi.core.data.repo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jizhi.core.data.db.JiZhiDatabase
import com.jizhi.core.data.db.SentenceEntity
import com.jizhi.core.data.prefs.WidgetCache
import com.jizhi.core.data.remote.JinrishiciApiService
import com.jizhi.core.data.remote.SentenceResponse
import com.jizhi.core.data.remote.TokenResponse
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 单条删除时，「当前诗」指针不能悬空
 *
 * 「当前诗」是小组件与首页正指着的那首 —— DataStore 里只存它的 id，
 * 诗的正文与收藏状态都在 Room 里。
 *
 * 删掉它却把指针留着，小组件与首页按这个 id 去库里查就会查不到：
 * 小组件静默退回内置默认句，首页与小组件也对不上了。
 *
 * 「清空历史」与「历史裁剪」都保护了当前诗（见 SentenceDaoCurrentTest），
 * 单条删除这条路径此前是漏的 —— 它直接 DELETE，没碰指针。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DefaultSentenceRepositoryDeleteTest {

    private lateinit var db: JiZhiDatabase
    private lateinit var widgetCache: WidgetCache
    private lateinit var repository: DefaultSentenceRepository

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, JiZhiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        widgetCache = WidgetCache(context)
        // 用 Unconfined：它立即执行，不排队，因而不会与 runTest 的调度器
        // 撞上「Detected use of different schedulers」
        val dispatcher = UnconfinedTestDispatcher()
        repository = DefaultSentenceRepository(
            context = context,
            sentenceDao = db.sentenceDao(),
            apiService = UnusedApiService,
            widgetCache = widgetCache,
            ioDispatcher = dispatcher
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun entity(id: String) = SentenceEntity(
        id = id,
        content = "内容 $id",
        popularity = 0,
        title = "标题 $id",
        dynasty = "宋",
        author = "作者",
        createdAt = 1L,
        isFavorite = false
    )

    @Test
    fun 删掉当前诗会一并清掉指针() = runTest {
        db.sentenceDao().insert(entity("current"))
        widgetCache.saveCurrentSentenceId("current")

        repository.deleteSentence("current")

        assertEquals(
            "指针不该指向已删除的诗 —— 否则小组件与首页按它查库会查不到",
            "",
            widgetCache.getCurrentSentenceId()
        )
        assertTrue("诗本身应已从库里删掉", db.sentenceDao().getSentenceById("current") == null)
    }

    @Test
    fun 删掉别的诗不动当前诗指针() = runTest {
        db.sentenceDao().insert(entity("current"))
        db.sentenceDao().insert(entity("other"))
        widgetCache.saveCurrentSentenceId("current")

        repository.deleteSentence("other")

        assertEquals("当前诗指针不该被动", "current", widgetCache.getCurrentSentenceId())
        assertTrue(
            "当前诗本身应仍在库里",
            db.sentenceDao().getSentenceById("current") != null
        )
    }

    /**
     * 该测试路径不触网 —— Retrofit 接口的最小实现
     *
     * 两个方法都直接抛错：真被调到就说明路径走偏了，而不是静默返回假数据。
     */
    private object UnusedApiService : JinrishiciApiService {
        override suspend fun getToken(): TokenResponse =
            error("该测试不应发起网络请求")

        override suspend fun getSentence(token: String): SentenceResponse =
            error("该测试不应发起网络请求")
    }
}
