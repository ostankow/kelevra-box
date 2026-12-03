package io.nekohasekai.sfa

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object TrialRegistration {
    suspend fun register(): String = withContext(Dispatchers.IO) {
        val connection = URL("https://vpn.195-10-227-82.sslip.io/panel/api/v1/trial")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000
            connection.readTimeout = 30000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            val body = JSONObject().put("device_id", Kelevra.deviceId).toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode != 200) {
                throw java.io.IOException("Не удалось зарегистрироваться. Повторите попытку через минуту.")
            }
            val result = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            val code = result.getString("code")
            require(code.matches(Regex("[A-Za-z0-9_-]{3,80}"))) { "Сервер вернул неверный код" }
            code
        } finally {
            connection.disconnect()
        }
    }
}
