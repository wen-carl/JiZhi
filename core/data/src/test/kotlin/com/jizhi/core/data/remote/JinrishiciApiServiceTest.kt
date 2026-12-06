package com.jizhi.core.data.remote

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * 网络栈测试
 *
 * 走完整的 Retrofit + OkHttp + kotlinx.serialization 链路，
 * 请求打到本地的 MockWebServer —— 不碰真实网络。
 *
 * 存在的理由：Retrofit 3.0 声明的依赖是 OkHttp 4.12，
 * 而项目用的是 OkHttp 5（5.0.0 起拆成 JVM / Android 独立构件）。
 * 「编译通过」不等于「运行通过」—— 二进制不兼容只有在真跑一次请求时才暴露。
 */
class JinrishiciApiServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var api: JinrishiciApiService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/").toString())
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(
                Json { ignoreUnknownKeys = true }
                    .asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(JinrishiciApiService::class.java)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun 取今日诗句并解析成领域模型() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body(
                    """
                    {
                      "status": "success",
                      "data": {
                        "id": "sentence-1",
                        "content": "帘外五更风",
                        "popularity": 42,
                        "origin": {
                          "title": "好事近",
                          "dynasty": "宋代",
                          "author": "李清照",
                          "content": ["帘外五更风，消受晓寒时节。"],
                          "translate": ["Outside the curtain, the fifth watch wind"]
                        },
                        "matchTags": ["写景", "愁思"],
                        "recommendedReason": "名句",
                        "cacheAt": "2026-12-05"
                      },
                      "token": "server-token",
                      "ipAddress": "127.0.0.1"
                    }
                    """.trimIndent()
                )
                .build()
        )

        val response = api.getSentence("user-token")

        assertEquals("success", response.status)
        assertEquals("server-token", response.token)

        val sentence = response.data!!.toDomain()
        assertEquals("sentence-1", sentence.id)
        assertEquals("帘外五更风", sentence.content)
        assertEquals(42, sentence.popularity)
        assertEquals("好事近", sentence.title)
        assertEquals("李清照", sentence.author)
        // 「代」后缀在转领域模型时被去掉
        assertEquals("宋", sentence.dynasty)
        assertEquals(listOf("帘外五更风，消受晓寒时节。"), sentence.originContentList)
        assertEquals(listOf("Outside the curtain, the fifth watch wind"), sentence.translateList)
        assertEquals("写景,愁思", sentence.matchTags)
    }

    @Test
    fun 请求带上用户令牌头() = runTest {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"status":"success","data":null,"token":"t"}""")
                .build()
        )

        api.getSentence("user-token")

        val recorded = server.takeRequest()
        assertEquals("user-token", recorded.headers["X-User-Token"])
        assertEquals("/sentence", recorded.url.encodedPath)
    }

    @Test
    fun 服务端返回错误状态时抛出HttpException() {
        server.enqueue(
            MockResponse.Builder()
                .code(500)
                .body("""{"status":"failed","errCode":100,"errMessage":"boom"}""")
                .build()
        )

        // Retrofit 的 suspend 函数返回非 Response<T> 时，
        // 非 2xx 响应直接抛 HttpException（仓库层用 catch (e: Exception) 兜住）
        val error = assertThrows(HttpException::class.java) {
            runBlocking { api.getSentence("user-token") }
        }

        assertEquals(500, error.response()!!.code())
    }
}
