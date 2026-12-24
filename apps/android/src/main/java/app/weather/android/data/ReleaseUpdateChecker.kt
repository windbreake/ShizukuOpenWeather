package app.weather.android.data

import app.weather.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val GITHUB_REPO_URL = "https://github.com/windbreake/ShizukuOpenWeather"
internal const val GITHUB_LICENSE_URL = "$GITHUB_REPO_URL/blob/main/LICENSE"
internal const val GITHUB_ISSUES_URL = "$GITHUB_REPO_URL/issues"
internal const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
internal const val AUTHOR_BLOG_URL = "https://neko.nekoshizuku.cn"
internal const val GITHUB_LATEST_RELEASE_API =
    "https://api.github.com/repos/windbreake/ShizukuOpenWeather/releases/latest"

internal enum class UpdateErrorKind {
    NOT_FOUND,
    RATE_LIMITED,
    NO_TAG,
    OTHER,
}

internal sealed interface UpdateCheckResult {
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String,
        val notes: String,
        val publishedAt: String? = null,
    ) : UpdateCheckResult

    data class UpToDate(val currentVersion: String) : UpdateCheckResult

    data class Failed(
        val message: String,
        val errorKind: UpdateErrorKind = UpdateErrorKind.OTHER,
        val fallbackUrl: String = GITHUB_RELEASES_URL,
    ) : UpdateCheckResult
}

internal object ReleaseUpdateChecker {
    suspend fun checkLatest(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val root = JsonHttp.get(
                url = GITHUB_LATEST_RELEASE_API,
                headers = mapOf("Accept" to "application/vnd.github+json"),
            )
            val tagName = root.optString("tag_name").trim()
            val releaseUrl = root.optString("html_url").trim().ifBlank { GITHUB_RELEASES_URL }
            val notes = root.optString("body").trim()
            val publishedAt = root.optString("published_at").trim().take(10).takeIf { it.isNotBlank() }
            if (tagName.isBlank()) {
                return@withContext UpdateCheckResult.Failed(
                    message = "未读取到版本号，请前往 Releases 查看",
                    errorKind = UpdateErrorKind.NO_TAG,
                )
            }
            if (isNewerVersion(latestTag = tagName, currentVersion = currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    latestVersion = tagName,
                    releaseUrl = releaseUrl,
                    notes = notes,
                    publishedAt = publishedAt,
                )
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (error: Exception) {
            val raw = error.message.orEmpty().replace("天气服务请求失败：", "")
            val kind = when {
                "404" in raw -> UpdateErrorKind.NOT_FOUND
                "403" in raw -> UpdateErrorKind.RATE_LIMITED
                else -> UpdateErrorKind.OTHER
            }
            val message = when (kind) {
                UpdateErrorKind.NOT_FOUND -> "仓库尚未发布正式 Release，请稍后查看"
                UpdateErrorKind.RATE_LIMITED -> "GitHub 接口请求受限（HTTP 403），请稍后重试"
                UpdateErrorKind.NO_TAG -> "未读取到版本号，请前往 Releases 查看"
                UpdateErrorKind.OTHER -> raw.ifBlank { "网络异常" }
            }
            UpdateCheckResult.Failed(message = message, errorKind = kind)
        }
    }

    internal fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latestParts = parseVersionParts(latestTag)
        val currentParts = parseVersionParts(currentVersion)
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (index in 0 until maxLen) {
            val latest = latestParts.getOrElse(index) { 0 }
            val current = currentParts.getOrElse(index) { 0 }
            if (latest != current) return latest > current
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return cleaned.split('.')
            .mapNotNull { it.trim().toIntOrNull() }
    }
}
