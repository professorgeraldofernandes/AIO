package br.com.dmakerlabs.aio.analog.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object WifiHttpAnalogClient {
    fun read(endpointUrl: String): String {
        val connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4_000
            readTimeout = 4_000
            doInput = true
        }

        return try {
            val responseCode = connection.responseCode
            val body = (if (responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?.trim()
                .orEmpty()

            if (responseCode !in 200..299) {
                throw IOException("HTTP $responseCode: ${body.ifBlank { "sem corpo" }}")
            }

            if (body.isBlank()) {
                throw IOException("Resposta vazia do endpoint.")
            }

            body
        } finally {
            connection.disconnect()
        }
    }
}
