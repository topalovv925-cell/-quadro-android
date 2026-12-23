package com.quadro.vpn.core.network

import android.os.Build
import com.quadro.vpn.core.parser.LinkParser
import com.quadro.vpn.data.model.ServerNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object SubscriptionFetcher {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchFromUrl(
        url: String,
        providerId: String = "sub",
        deviceId: String? = null
    ): Result<List<ServerNode>> =
        withContext(Dispatchers.IO) {
            try {
                val requestBuilder = Request.Builder()
                    .url(url.trim())
                    .header("User-Agent", "Quadro/1.0.0/android")
                    .header("X-Device-OS", "Android")
                    .header("X-Ver-OS", Build.VERSION.RELEASE ?: "13")
                    .header("X-Device-Model", "${Build.MANUFACTURER} ${Build.MODEL}")

                if (!deviceId.isNullOrBlank()) {
                    requestBuilder.header("X-HWID", deviceId)
                }

                client.newCall(requestBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            Exception("Ошибка сервера: HTTP ${response.code}")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    val nodes = LinkParser.parseSubscriptionBody(body, providerId)
                    if (nodes.isEmpty()) {
                        Result.failure(Exception("В подписке не найдено поддерживаемых серверов"))
                    } else {
                        Result.success(nodes)
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
