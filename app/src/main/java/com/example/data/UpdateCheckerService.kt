package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class UpdateCheckResult(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestTag: String,
    val releaseNotes: String,
    val downloadUrl: String
)

class UpdateCheckerService {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun isNewerVersion(remoteTag: String, currentVersionName: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val localParts = parseVersionParts(currentVersionName)
        val len = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until len) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.split('.', '-', '_')
            .mapNotNull { seg -> seg.filter { it.isDigit() }.toIntOrNull() }
    }

    suspend fun checkLatestRelease(
        currentVersionName: String,
        repoOwner: String = "yuangr",
        repoName: String = "brain-adventure-island"
    ): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
            val req = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("User-Agent", "BrainAdventureIsland-Android")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@withContext Result.success(
                        UpdateCheckResult(
                            hasUpdate = false,
                            currentVersion = currentVersionName,
                            latestTag = "v$currentVersionName",
                            releaseNotes = "当前尚未在 GitHub Releases 发布正式标签版本（v*），你正在使用最新 CI 构建版本。",
                            downloadUrl = "https://github.com/$repoOwner/$repoName/releases"
                        )
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("检查更新失败 (HTTP ${resp.code})"))
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                val tag = root.optString("tag_name", currentVersionName)
                val notes = root.optString("body", "优化学习体验并修复已知问题。").take(260)
                val htmlUrl = root.optString("html_url", "https://github.com/$repoOwner/$repoName/releases")
                val assets = root.optJSONArray("assets")
                val apkUrl = if (assets != null) {
                    (0 until assets.length())
                        .mapNotNull { assets.optJSONObject(it) }
                        .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                        ?.optString("browser_download_url")
                        ?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val hasUpdate = isNewerVersion(tag, currentVersionName)
                Result.success(
                    UpdateCheckResult(
                        hasUpdate = hasUpdate,
                        currentVersion = currentVersionName,
                        latestTag = tag,
                        releaseNotes = notes,
                        downloadUrl = apkUrl ?: htmlUrl
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("网络异常，无法连接 GitHub 检查更新：${e.message ?: ""}"))
        }
    }
}
