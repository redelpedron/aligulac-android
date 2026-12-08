package app.aligulacandroid.data.api

import java.io.IOException

sealed class AligulacApiException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** Non-2xx response other than 429. [problem] is the RFC 7807 body when the server sent one. */
    class Http(val status: Int, val problem: ProblemDto?) :
        AligulacApiException("HTTP $status" + (problem?.title?.let { ": $it" } ?: ""))

    /** The server (or our own gate, acting on its headers) says to wait [retryAfterSeconds]. */
    class RateLimited(val retryAfterSeconds: Long) :
        AligulacApiException("Rate limited; retry in ${retryAfterSeconds}s")

    class Network(cause: IOException) :
        AligulacApiException("Network error: ${cause.message ?: cause::class.simpleName}", cause)

    /** 2xx response whose body didn't match the expected shape. */
    class Malformed(cause: Throwable) :
        AligulacApiException("Unexpected response: ${cause.message?.lineSequence()?.firstOrNull()}", cause)
}
