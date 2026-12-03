package com.jizhi.core.data.remote

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 序列化契约测试
 *
 * 锁定 API 的 JSON 结构 —— 换成 kotlinx.serialization 后，
 * 字段名必须与接口返回的 key 逐字一致。
 */
class SentenceResponseTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `解析真实的今日诗词响应`() {
        val raw = """
            {
              "status": "success",
              "data": {
                "id": "5b8b9572e116fb3714e7356f",
                "content": "帘外五更风，消受晓寒时节。",
                "popularity": 64600,
                "origin": {
                  "title": "好事近·帘外五更风",
                  "dynasty": "清代",
                  "author": "纳兰性德",
                  "content": ["帘外五更风，消受晓寒时节。刚剩秋辇一半，拥透帘残月。"],
                  "translate": null
                },
                "matchTags": ["凌晨", "晚上", "寒冷"],
                "recommendedReason": "",
                "cacheAt": "2026-12-03T00:31:12.158777113"
              },
              "token": "Cbmu+37QY25svZQQQpwjc/tFospHb0gi",
              "ipAddress": "123.139.248.161",
              "warning": null
            }
        """.trimIndent()

        val response = json.decodeFromString<SentenceResponse>(raw)

        assertEquals("success", response.status)
        assertEquals("Cbmu+37QY25svZQQQpwjc/tFospHb0gi", response.token)
        assertEquals("123.139.248.161", response.ipAddress)

        val data = response.data!!
        assertEquals("5b8b9572e116fb3714e7356f", data.id)
        assertEquals("帘外五更风，消受晓寒时节。", data.content)
        assertEquals(64600, data.popularity)
        assertEquals(listOf("凌晨", "晚上", "寒冷"), data.matchTags)
        assertEquals("2026-12-03T00:31:12.158777113", data.cacheAt)

        val origin = data.origin!!
        assertEquals("好事近·帘外五更风", origin.title)
        assertEquals("清代", origin.dynasty)
        assertEquals("纳兰性德", origin.author)
        assertEquals(1, origin.content!!.size)
        assertNull(origin.translate)
    }

    @Test
    fun `未知字段不会导致解析失败`() {
        val raw = """{"status":"success","data":null,"futureField":123}"""
        val response = json.decodeFromString<SentenceResponse>(raw)
        assertEquals("success", response.status)
        assertNull(response.data)
    }

    @Test
    fun `解析 token 响应`() {
        val raw = """{"status":"success","data":"abc123"}"""
        val response = json.decodeFromString<TokenResponse>(raw)
        assertEquals("success", response.status)
        assertEquals("abc123", response.data)
    }

    @Test
    fun `错误响应带错误信息`() {
        val raw = """{"status":"error","errCode":1001,"errMessage":"参数错误"}"""
        val response = json.decodeFromString<SentenceResponse>(raw)
        assertEquals("error", response.status)
        assertEquals(1001, response.errCode)
        assertEquals("参数错误", response.errMessage)
    }

    @Test
    fun `缺失可选字段时使用默认值`() {
        val raw = """{"status":"success"}"""
        val response = json.decodeFromString<SentenceResponse>(raw)
        assertEquals("success", response.status)
        assertEquals("", response.token)
        assertNull(response.data)
        assertNull(response.errCode)
        assertTrue(response.ipAddress.isEmpty())
    }
}
