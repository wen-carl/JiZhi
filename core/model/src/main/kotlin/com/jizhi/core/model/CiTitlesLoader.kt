package com.jizhi.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream

/**
 * 词牌库 JSON 结构
 */
@Serializable
data class CiTitlesDto(
    /** 唯一裸词牌名 */
    val titles: List<String> = emptyList(),
    /** 别名 -> 规范词牌名 */
    val variants: Map<String, String> = emptyMap()
)

/**
 * 词牌库加载器
 *
 * 数据文件位于模块自身的 resources 根目录，打包后随 APK 的 java resources 一起分发，
 * 运行时以 classpath 方式读取。
 */
object CiTitlesLoader {

    /** 资源路径 */
    const val RESOURCE_PATH = "/ci_titles.json"

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * 从流中加载
     */
    fun load(stream: InputStream): CiTitles {
        val dto = json.decodeFromString<CiTitlesDto>(stream.readBytes().decodeToString())
        return CiTitles(
            titles = dto.titles.toSet(),
            variants = dto.variants
        )
    }

    /**
     * 从模块资源中加载
     *
     * 加载失败时降级为空库（判定退化为「只看句长」），不抛异常打断使用方。
     */
    fun loadDefault(): CiTitles = try {
        val stream = CiTitlesLoader::class.java.getResourceAsStream(RESOURCE_PATH)
        if (stream == null) CiTitles.EMPTY else stream.use { load(it) }
    } catch (e: Exception) {
        CiTitles.EMPTY
    }
}
