package io.github.dearonski.deadline.share

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.time.Instant

class ShareClientTest {
    private lateinit var server: HttpServer
    private var lastRequest: Pair<String, String>? = null
    private val responses = mutableMapOf<String, Pair<Int, String>>()

    private val shareJson = """
        {"code":"K7M2QX","title":"Лабораторная работа № 4","subject":"Базы данных",
         "deadlineAt":"2026-12-20T20:59:00.000Z","note":"Отчёт в СДО","expiresAt":"2026-12-23T12:00:00.000Z","extra":1}
    """.trimIndent()

    @Before
    fun startServer() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            lastRequest = exchange.requestMethod + " " + path to exchange.requestBody.readBytes().decodeToString()
            val (status, body) = responses[path] ?: (404 to """{"error":"not_found"}""")
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
    }

    @After
    fun stopServer() = server.stop(0)

    private fun client(url: String = "http://127.0.0.1:${server.address.port}/") =
        ShareClient(baseUrl = { url }, dispatcher = Dispatchers.Unconfined)

    @Test
    fun `share posts the task and parses the code`() = runBlocking {
        responses["/api/v1/shares"] = 201 to shareJson
        val deadline = Instant.parse("2026-12-20T20:59:00Z").toEpochMilli()

        val result = client().share("Лабораторная работа № 4", "Базы данных", deadline, "Отчёт в СДО")

        assertEquals(
            ShareResult.Success(
                SharedTask(
                    code = "K7M2QX",
                    title = "Лабораторная работа № 4",
                    subject = "Базы данных",
                    deadlineAt = deadline,
                    note = "Отчёт в СДО",
                    expiresAt = Instant.parse("2026-12-23T12:00:00Z").toEpochMilli(),
                ),
            ),
            result,
        )
        assertEquals("POST /api/v1/shares", lastRequest?.first)
        assertEquals(
            """{"title":"Лабораторная работа № 4","subject":"Базы данных","deadlineAt":"2026-12-20T20:59:00Z","note":"Отчёт в СДО"}""",
            lastRequest?.second,
        )
    }

    @Test
    fun `find normalizes the code before asking the server`() = runBlocking {
        responses["/api/v1/shares/K7M2QX"] = 200 to shareJson
        val result = client().find(" k7m-2qx ")
        assertEquals("K7M2QX", (result as ShareResult.Success).value.code)
        assertEquals("GET /api/v1/shares/K7M2QX", lastRequest?.first)
    }

    @Test
    fun `find rejects a malformed code without a request`() = runBlocking {
        assertEquals(ShareResult.Failure(ShareError.InvalidCode), client().find("K7M2Q0"))
        assertNull(lastRequest)
    }

    @Test
    fun `server errors map to share errors`() = runBlocking {
        responses["/api/v1/shares/P4WN8R"] = 410 to """{"error":"expired","message":"This code has expired"}"""
        responses["/api/v1/shares/AAAAAA"] = 404 to """{"error":"not_found"}"""
        responses["/api/v1/shares/BBBBBB"] = 500 to """{"error":"internal_error"}"""
        responses["/api/v1/shares/CCCCCC"] = 200 to "<html>not json</html>"

        assertEquals(ShareResult.Failure(ShareError.Expired), client().find("P4WN8R"))
        assertEquals(ShareResult.Failure(ShareError.NotFound), client().find("AAAAAA"))
        assertEquals(ShareResult.Failure(ShareError.Server(500)), client().find("BBBBBB"))
        assertEquals(ShareResult.Failure(ShareError.Server(0)), client().find("CCCCCC"))
    }

    @Test
    fun `missing server and unreachable server are reported separately`() = runBlocking {
        assertEquals(ShareResult.Failure(ShareError.NoServer), client(url = "").checkHealth())
        val port = server.address.port
        server.stop(0)
        assertEquals(ShareResult.Failure(ShareError.Network), client("http://127.0.0.1:$port").checkHealth())
    }

    @Test
    fun `share code normalization`() {
        assertEquals("K7M2QX", ShareCode.normalize("k7m-2qx"))
        assertNull(ShareCode.normalize("K7M2QXX"))
        assertNull(ShareCode.normalize("K7M2QO"))
    }
}
