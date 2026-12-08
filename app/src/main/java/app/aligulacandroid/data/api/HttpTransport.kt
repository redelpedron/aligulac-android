package app.aligulacandroid.data.api

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class HttpResponse(
    val code: Int,
    headers: Map<String, String>,
    val body: String,
) {
    private val headers = headers.mapKeys { it.key.lowercase() }

    fun header(name: String): String? = headers[name.lowercase()]
}

/**
 * The only seam between [AligulacApi] and the network. Unit tests supply a fake, so they never
 * load OkHttp's Android artifact on the plain JVM.
 */
interface HttpTransport {
    @Throws(IOException::class)
    suspend fun get(url: String, headers: Map<String, String>): HttpResponse
}

class OkHttpTransport(private val client: OkHttpClient) : HttpTransport {
    override suspend fun get(url: String, headers: Map<String, String>): HttpResponse =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .apply { headers.forEach { (name, value) -> header(name, value) } }
                .build()
            client.newCall(request).execute().use { response ->
                HttpResponse(
                    code = response.code,
                    headers = response.headers.names().associateWith { response.headers[it].orEmpty() },
                    body = response.body.string(),
                )
            }
        }
}
