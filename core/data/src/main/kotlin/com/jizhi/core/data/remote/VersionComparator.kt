package com.jizhi.core.data.remote

/**
 * 版本号比较
 *
 * 线上 Release 的 tag 与 App 里的 `VERSION_NAME` 都是 `x.y.z` 形态
 * （`00.00.04` 这种两位补零的写法来自发版脚本）。
 *
 * 必须按数值比：字符串比较会把 `00.00.10` 判成比 `00.00.09` 小，
 * 用户从 00.00.09 升到 00.00.10 之后就再也收不到更新提示了。
 */
object VersionComparator {

    /** 把 "v1.2.3" / "01.02.03" 统一成 "1.2.3"；认不出来时原样返回 */
    fun normalize(raw: String): String {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        val parts = trimmed.split(".")
        if (parts.size != 3) return trimmed
        val numbers = parts.map { it.toIntOrNull() ?: return trimmed }
        return numbers.joinToString(".")
    }

    /** 远端版本是否比当前版本新；任一方无法解析时返回 false */
    fun isNewer(remoteTag: String, currentVersion: String): Boolean {
        val remote = parse(remoteTag) ?: return false
        val current = parse(currentVersion) ?: return false
        return remote > current
    }

    /**
     * 解析成可比较的数值
     *
     * 权重与发版脚本的「两位补零、上限 99」规则对齐：
     * `x * 10000 + y * 100 + z`，最大 999999。
     */
    private fun parse(version: String): Long? {
        val trimmed = version.trim().removePrefix("v").removePrefix("V")
        val parts = trimmed.split(".")
        if (parts.size != 3) return null
        val x = parts[0].toIntOrNull() ?: return null
        val y = parts[1].toIntOrNull() ?: return null
        val z = parts[2].toIntOrNull() ?: return null
        if (x < 0 || y < 0 || z < 0) return null
        return x * 10_000L + y * 100L + z
    }
}
