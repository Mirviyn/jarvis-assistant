package com.jarvis.assistant.ai

import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class WeatherClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    fun fetch(lat: Double, lon: Double, callback: (String) -> Unit) {
        val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=auto"

        client.newCall(Request.Builder().url(url).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback("Сэр, метеорологические датчики недоступны.")
            }
            override fun onResponse(call: Call, response: Response) {
                try {
                    val json = JSONObject(response.body?.string() ?: "")
                    val cur = json.getJSONObject("current")
                    val daily = json.getJSONObject("daily")
                    val temp = Math.round(cur.getDouble("temperature_2m")).toInt()
                    val feels = Math.round(cur.getDouble("apparent_temperature")).toInt()
                    val wind = Math.round(cur.getDouble("wind_speed_10m")).toInt()
                    val code = cur.getInt("weather_code")
                    val desc = describeWeather(code)
                    val precip = daily.getJSONArray("precipitation_probability_max").getInt(0)
                    val tMax = Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0)).toInt()
                    val tMin = Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0)).toInt()

                    val sb = StringBuilder("За окном $desc, $temp градусов, ощущается как $feels. ")
                    sb.append("Максимум днём $tMax, минимум ночью $tMin. ")
                    if (precip >= 50) sb.append("Вероятность осадков $precip процентов — зонт был бы уместен, сэр. ")
                    else if (precip >= 20) sb.append("Возможны осадки, $precip процентов. ")
                    if (wind >= 12) sb.append("Ветер до $wind метров в секунду.")
                    callback(sb.toString().trim())
                } catch (e: Exception) {
                    callback("Сэр, я не разобрал данные погоды.")
                }
            }
        })
    }

    private fun describeWeather(code: Int): String = when (code) {
        0 -> "ясно"
        1, 2 -> "переменная облачность"
        3 -> "пасмурно"
        45, 48 -> "туман"
        in 51..57 -> "моросит"
        in 61..65, 80..82 -> "дождь"
        66, 67 -> "ледяной дождь"
        in 71..77, 85, 86 -> "снег"
        in 95..99 -> "гроза"
        else -> "неопределённая погода"
    }
}
