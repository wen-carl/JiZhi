package com.jizhi.core.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Headers

/**
 * GitHub Release 查询
 *
 * 「检查更新」靠它拿到线上最新的 tag 与 APK 资产。
 */
interface GitHubReleaseApiService {

    /**
     * 最新的一次 Release
     *
     * 只取 latest —— 用户不会关心历史版本，检查更新只需要知道「现在最新是哪个」。
     */
    @GET("repos/wen-carl/JiZhi/releases/latest")
    @Headers("Accept: application/vnd.github+json")
    suspend fun latestRelease(): GitHubReleaseDto
}

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("body") val body: String? = null,
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)
