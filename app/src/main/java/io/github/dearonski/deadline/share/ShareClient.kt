package io.github.dearonski.deadline.share

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.time.Instant
import java.time.format.DateTimeParseException

data class SharedTask(
    val code: String,
    val title: String,
    val subject: String,
    val deadlineAt: Long,
    val note: String,
    val expiresAt: Long,
)

sealed interface ShareError {
    data object NoServer : ShareError
    data object InvalidCode : ShareError
    data object NotFound : ShareError
    data object Expired : ShareError
    data object Network : ShareError
    data object LocalNetworkDenied : ShareError
    data class Server(val status: Int) : ShareError
}

sealed interface ShareResult<out T> {
    data class Success<T>(val value: T) : ShareResult<T>
    data class Failure(val error: ShareError) : ShareResult<Nothing>
}

object ShareCode {
    const val LENGTH = 6
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun normalize(raw: String): String? {
        val code = raw.filterNot { it.isWhitespace() || it == '-' }.uppercase()
        return code.takeIf { it.length == LENGTH && it.all(ALPHABET::contains) }
    }
}

@Serializable
private data class CreateShareRequest(
    val title: String,
    val subject: String,
    val deadlineAt: String,
    val note: String,
)

@Serializable
private data class ShareResponse(
    val code: String,
    val title: String,
    val subject: String,
    val deadlineAt: String,
    val note: String = "",
    val expiresAt: String,
)

@Serializable
private data class ErrorResponse(val error: String = "")

class ShareClient(
    private val baseUrl: () -> String,
    private val localNetworkBlocked: (String) -> Boolean = { false },
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun share(title: String, subject: String, deadlineAt: Long, note: String): ShareResult<SharedTask> {
        val body = json.encodeToString(
            CreateShareRequest(title, subject, Instant.ofEpochMilli(deadlineAt).toString(), note),
        )
        return call("POST", "/api/v1/shares", body) { parseShare(it) }
    }

    suspend fun find(code: String): ShareResult<SharedTask> {
        val normalized = ShareCode.normalize(code) ?: return ShareResult.Failure(ShareError.InvalidCode)
        return call("GET", "/api/v1/shares/$normalized", body = null) { parseShare(it) }
    }

    suspend fun checkHealth(): ShareResult<Unit> = call("GET", "/health", body = null) { }

    private fun parseShare(text: String): SharedTask {
        val response = json.decodeFromString<ShareResponse>(text)
        return SharedTask(
            code = response.code,
            title = response.title,
            subject = response.subject,
            deadlineAt = Instant.parse(response.deadlineAt).toEpochMilli(),
            note = response.note,
            expiresAt = Instant.parse(response.expiresAt).toEpochMilli(),
        )
    }

    private suspend fun <T> call(
        method: String,
        path: String,
        body: String?,
        parse: (String) -> T,
    ): ShareResult<T> = withContext(dispatcher) {
        val base = baseUrl().trim().trimEnd('/')
        if (base.isNotEmpty() && localNetworkBlocked(base)) {
            return@withContext ShareResult.Failure(ShareError.LocalNetworkDenied)
        }
        val url = runCatching { URI(base + path).toURL() }.getOrNull()
            ?: return@withContext ShareResult.Failure(ShareError.NoServer)
        val connection = try {
            url.openConnection() as HttpURLConnection
        } catch (_: IOException) {
            return@withContext ShareResult.Failure(ShareError.Network)
        }
        try {
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = connection.responseCode
            val stream = if (status < 400) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            when {
                status in 200..299 -> ShareResult.Success(parse(text))
                status == 400 && errorCode(text) == "invalid_code" -> ShareResult.Failure(ShareError.InvalidCode)
                status == 404 -> ShareResult.Failure(ShareError.NotFound)
                status == 410 -> ShareResult.Failure(ShareError.Expired)
                else -> ShareResult.Failure(ShareError.Server(status))
            }
        } catch (_: IOException) {
            ShareResult.Failure(ShareError.Network)
        } catch (_: SerializationException) {
            ShareResult.Failure(ShareError.Server(0))
        } catch (_: IllegalArgumentException) {
            ShareResult.Failure(ShareError.Server(0))
        } catch (_: DateTimeParseException) {
            ShareResult.Failure(ShareError.Server(0))
        } finally {
            connection.disconnect()
        }
    }

    private fun errorCode(text: String): String =
        runCatching { json.decodeFromString<ErrorResponse>(text).error }.getOrDefault("")

    private companion object {
        const val TIMEOUT_MS = 10_000
    }
}
