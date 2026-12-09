package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class WebDavConfig(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val remoteFileName: String = "brain_adventure_island_backup.json",
    val autoSyncEnabled: Boolean = false
) {
    val isConfigured: Boolean
        get() = serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank()
}

class WebDavSyncService {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun buildRemoteFileUrl(serverUrl: String, remoteFileName: String): String {
        val base = serverUrl.trim().trimEnd('/')
        val file = remoteFileName.trim().ifBlank { "brain_adventure_island_backup.json" }.trimStart('/')
        return if (base.endsWith(".json", ignoreCase = true)) base else "$base/$file"
    }

    suspend fun testConnection(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalArgumentException("请完整填写 WebDAV 地址、账号与密码"))
        }
        try {
            val base = config.serverUrl.trim().trimEnd('/')
            val auth = Credentials.basic(config.username.trim(), config.password)
            val req = Request.Builder()
                .url(base)
                .method("OPTIONS", null)
                .addHeader("Authorization", auth)
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 207 || resp.code == 204 || resp.code == 405) {
                    Result.success("WebDAV 连接成功（HTTP ${resp.code}）")
                } else if (resp.code == 401 || resp.code == 403) {
                    Result.failure(IllegalStateException("WebDAV 账号或应用授权码无效 (${resp.code})"))
                } else {
                    Result.failure(IllegalStateException("连接异常 (HTTP ${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("无法连接 WebDAV 服务器：${e.message ?: "请检查网络与 URL"}"))
        }
    }

    suspend fun uploadBackup(config: WebDavConfig, backupJson: String): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalArgumentException("请先配置 WebDAV 参数"))
        }
        try {
            val url = buildRemoteFileUrl(config.serverUrl, config.remoteFileName)
            val auth = Credentials.basic(config.username.trim(), config.password)
            val req = Request.Builder()
                .url(url)
                .put(backupJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .addHeader("Authorization", auth)
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success("云端同步上传成功（HTTP ${resp.code}）")
                } else if (resp.code == 401 || resp.code == 403) {
                    Result.failure(IllegalStateException("上传鉴权失败 (${resp.code})"))
                } else if (resp.code == 409) {
                    Result.failure(IllegalStateException("远端目录不存在 (409)，请确认 WebDAV 路径已创建"))
                } else {
                    Result.failure(IllegalStateException("上传失败 (HTTP ${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("上传异常：${e.message ?: "请检查网络"}"))
        }
    }

    suspend fun downloadBackup(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(IllegalArgumentException("请先配置 WebDAV 参数"))
        }
        try {
            val url = buildRemoteFileUrl(config.serverUrl, config.remoteFileName)
            val auth = Credentials.basic(config.username.trim(), config.password)
            val req = Request.Builder()
                .url(url)
                .get()
                .addHeader("Authorization", auth)
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful && body.isNotBlank() -> Result.success(body)
                    resp.code == 404 -> Result.failure(IllegalStateException("云端尚无备份文件 (404)，请先执行上传"))
                    resp.code == 401 || resp.code == 403 -> Result.failure(IllegalStateException("下载鉴权失败 (${resp.code})"))
                    else -> Result.failure(IllegalStateException("下载失败 (HTTP ${resp.code})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("下载异常：${e.message ?: "请检查网络"}"))
        }
    }
}
