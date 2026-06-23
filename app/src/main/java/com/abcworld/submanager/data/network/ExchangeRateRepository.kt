package com.abcworld.submanager.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ExchangeRateRepository {

    companion object {
        private var cachedRate: Double? = null
        private var cacheTime: Long = 0
        private const val CACHE_DURATION_MS = 3_600_000L // 1시간
        private const val API_URL = "https://open.er-api.com/v6/latest/USD"
    }

    suspend fun getUsdToKrwRate(): Result<Double> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cachedRate?.let {
            if (now - cacheTime < CACHE_DURATION_MS) return@withContext Result.success(it)
        }
        runCatching {
            val conn = URL(API_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            val rate = JSONObject(body).getJSONObject("rates").getDouble("KRW")
            cachedRate = rate
            cacheTime = now
            rate
        }
    }
}
