package com.abcworld.submanager.data.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import androidx.core.content.edit

class HolidayRepository(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences("holiday_cache", Context.MODE_PRIVATE)
    }

    suspend fun getHolidays(year: Int): Set<LocalDate> = withContext(Dispatchers.IO) {
        val fetchedKey = "fetched_$year"
        val datesKey = "dates_$year"
        val lastFetched = prefs.getLong(fetchedKey, 0L)

        if (System.currentTimeMillis() - lastFetched < CACHE_DURATION_MS) {
            val cached = prefs.getString(datesKey, null)
            if (!cached.isNullOrEmpty()) return@withContext parseDates(cached)
        }

        return@withContext try {
            val conn = URL("https://date.nager.at/api/v3/PublicHolidays/$year/KR")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            val json = JSONArray(conn.inputStream.bufferedReader().readText())
            conn.disconnect()

            val csv = buildString {
                for (i in 0 until json.length()) {
                    if (isNotEmpty()) append(",")
                    append(json.getJSONObject(i).getString("date"))
                }
            }
            prefs.edit {
                putString(datesKey, csv)
                    .putLong(fetchedKey, System.currentTimeMillis())
            }
            parseDates(csv)
        } catch (e: Exception) {
            // API 실패 시 만료된 캐시라도 사용
            val cached = prefs.getString(datesKey, null)
            if (!cached.isNullOrEmpty()) parseDates(cached) else emptySet()
        }
    }

    private fun parseDates(csv: String): Set<LocalDate> =
        csv.split(",").mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }.toSet()

    companion object {
        private const val CACHE_DURATION_MS = 7L * 24 * 60 * 60 * 1000
    }
}
