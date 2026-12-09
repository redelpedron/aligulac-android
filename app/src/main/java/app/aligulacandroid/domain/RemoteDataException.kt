package app.aligulacandroid.domain

import java.io.IOException

/** Why data could not be fetched from a remote source: the Aligulac API or the TL.net calendar feed. */
sealed class RemoteDataException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** Non-2xx response other than 429. [title] is the RFC 7807 title when the server sent one. */
    class Http(val status: Int, val title: String?) :
        RemoteDataException("HTTP $status" + (title?.let { ": $it" } ?: ""))

    /** The server (or our own gate, acting on its headers) says to wait [retryAfterSeconds]. */
    class RateLimited(val retryAfterSeconds: Long) :
        RemoteDataException("Rate limited; retry in ${retryAfterSeconds}s")

    class Network(cause: IOException) :
        RemoteDataException("Network error: ${cause.message ?: cause::class.simpleName}", cause)

    /** 2xx response whose body didn't match the expected shape. */
    class Malformed(cause: Throwable) :
        RemoteDataException("Unexpected response: ${cause.message?.lineSequence()?.firstOrNull()}", cause)
}
