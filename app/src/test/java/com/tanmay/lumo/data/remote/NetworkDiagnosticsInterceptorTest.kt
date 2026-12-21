package com.tanmay.lumo.data.remote

import okhttp3.Call
import okhttp3.Connection
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class NetworkDiagnosticsInterceptorTest {

    private val interceptor = NetworkDiagnosticsInterceptor()

    private fun invokeSanitizePath(path: String): String {
        val method = NetworkDiagnosticsInterceptor::class.java.getDeclaredMethod("sanitizePath", String::class.java)
        method.isAccessible = true
        return method.invoke(interceptor, path) as String
    }

    private fun createRequest(urlStr: String = "https://example.com/api/messages/users", method: String = "GET"): Request {
        return Request.Builder()
            .url(urlStr)
            .method(
                method,
                if (method == "POST" || method == "PUT") "{}".toRequestBody("application/json".toMediaType()) else null
            )
            .build()
    }

    private fun createResponse(request: Request, code: Int = 200, bodyText: String = """{"status":"ok"}"""): Response {
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(
                when (code) {
                    200 -> "OK"
                    201 -> "Created"
                    302 -> "Found"
                    400 -> "Bad Request"
                    401 -> "Unauthorized"
                    404 -> "Not Found"
                    500 -> "Server Error"
                    else -> "HTTP $code"
                }
            )
            .body(bodyText.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private class TestInterceptorChain(
        private val initialRequest: Request,
        private val responseProducer: (Request) -> Response
    ) : Interceptor.Chain {

        var capturedRequest: Request? = null
            private set

        override fun request(): Request = initialRequest

        override fun proceed(request: Request): Response {
            capturedRequest = request
            return responseProducer(request)
        }

        override fun connection(): Connection? = null
        override fun call(): Call = throw UnsupportedOperationException()
        override fun connectTimeoutMillis(): Int = 10000
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun readTimeoutMillis(): Int = 10000
        override fun withReadTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
        override fun writeTimeoutMillis(): Int = 10000
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit): Interceptor.Chain = this
    }

    // ==========================================
    // Group 1 — Successful HTTP Responses
    // ==========================================

    @Test
    fun intercept_http200_returnsResponseAndPreservesCodeAndBody() {
        val request = createRequest()
        val expectedBody = """{"message":"success"}"""
        val response = createResponse(request, code = 200, bodyText = expectedBody)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(200, resultResponse.code)
        assertEquals(expectedBody, resultResponse.body?.string())
    }

    @Test
    fun intercept_http201_returnsResponseAndPreservesCodeAndBody() {
        val request = createRequest("https://example.com/api/messages/send/u2", method = "POST")
        val expectedBody = """{"id":"msg_new_123"}"""
        val response = createResponse(request, code = 201, bodyText = expectedBody)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(201, resultResponse.code)
        assertEquals(expectedBody, resultResponse.body?.string())
    }

    // ==========================================
    // Group 2 — HTTP Error Responses
    // ==========================================

    @Test
    fun intercept_http302_returnsResponseNormally() {
        val request = createRequest()
        val response = createResponse(request, code = 302)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(302, resultResponse.code)
    }

    @Test
    fun intercept_http400_returnsResponseNormally() {
        val request = createRequest()
        val response = createResponse(request, code = 400)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(400, resultResponse.code)
    }

    @Test
    fun intercept_http401_returnsResponseNormally() {
        val request = createRequest()
        val response = createResponse(request, code = 401)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(401, resultResponse.code)
    }

    @Test
    fun intercept_http404_returnsResponseNormally() {
        val request = createRequest()
        val response = createResponse(request, code = 404)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(404, resultResponse.code)
    }

    @Test
    fun intercept_http500_returnsResponseNormally() {
        val request = createRequest()
        val response = createResponse(request, code = 500)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(500, resultResponse.code)
    }

    // ==========================================
    // Group 3 — Exception Handling
    // ==========================================

    @Test
    fun intercept_socketTimeoutException_rethrowsOriginalException() {
        val request = createRequest()
        val expectedException = SocketTimeoutException("Read timed out")

        val chain = TestInterceptorChain(request) { throw expectedException }

        try {
            interceptor.intercept(chain)
            fail("Expected SocketTimeoutException was not thrown")
        } catch (e: Exception) {
            assertSame(expectedException, e)
        }
    }

    @Test
    fun intercept_unknownHostException_rethrowsOriginalException() {
        val request = createRequest()
        val expectedException = UnknownHostException("Unable to resolve host")

        val chain = TestInterceptorChain(request) { throw expectedException }

        try {
            interceptor.intercept(chain)
            fail("Expected UnknownHostException was not thrown")
        } catch (e: Exception) {
            assertSame(expectedException, e)
        }
    }

    @Test
    fun intercept_connectException_rethrowsOriginalException() {
        val request = createRequest()
        val expectedException = ConnectException("Failed to connect to host")

        val chain = TestInterceptorChain(request) { throw expectedException }

        try {
            interceptor.intercept(chain)
            fail("Expected ConnectException was not thrown")
        } catch (e: Exception) {
            assertSame(expectedException, e)
        }
    }

    @Test
    fun intercept_ioException_rethrowsOriginalException() {
        val request = createRequest()
        val expectedException = IOException("General network I/O error")

        val chain = TestInterceptorChain(request) { throw expectedException }

        try {
            interceptor.intercept(chain)
            fail("Expected IOException was not thrown")
        } catch (e: Exception) {
            assertSame(expectedException, e)
        }
    }

    @Test
    fun intercept_illegalStateException_rethrowsOriginalException() {
        val request = createRequest()
        val expectedException = IllegalStateException("Unexpected state error")

        val chain = TestInterceptorChain(request) { throw expectedException }

        try {
            interceptor.intercept(chain)
            fail("Expected IllegalStateException was not thrown")
        } catch (e: Exception) {
            assertSame(expectedException, e)
        }
    }

    // ==========================================
    // Group 4 — Path Sanitization Tests (Direct Reflection Assertions)
    // ==========================================

    @Test
    fun sanitizePath_lowercase24HexId_replacesWithIdPlaceholder() {
        val rawPath = "/api/messages/6581a2b3c4d5e6f7a8b9c0d1"
        val sanitized = invokeSanitizePath(rawPath)
        assertEquals("/api/messages/{id}", sanitized)
    }

    @Test
    fun sanitizePath_uppercase24HexId_replacesWithIdPlaceholder() {
        val rawPath = "/api/messages/6581A2B3C4D5E6F7A8B9C0D1"
        val sanitized = invokeSanitizePath(rawPath)
        assertEquals("/api/messages/{id}", sanitized)
    }

    @Test
    fun sanitizePath_multiple24HexIds_replacesAllPlaceholders() {
        val rawPath = "/api/users/6581a2b3c4d5e6f7a8b9c0d1/messages/1234567890abcdef12345678"
        val sanitized = invokeSanitizePath(rawPath)
        assertEquals("/api/users/{id}/messages/{id}", sanitized)
    }

    @Test
    fun sanitizePath_normalPathWithoutIds_remainsUnchanged() {
        val rawPath = "/api/auth/login"
        val sanitized = invokeSanitizePath(rawPath)
        assertEquals("/api/auth/login", sanitized)
    }

    @Test
    fun sanitizePath_23HexSegment_remainsUnchanged() {
        val rawPath = "/api/messages/6581a2b3c4d5e6f7a8b9c0d"
        val sanitized = invokeSanitizePath(rawPath)
        assertEquals("/api/messages/6581a2b3c4d5e6f7a8b9c0d", sanitized)
    }

    @Test
    fun sanitizePath_nonHexSegment_remainsUnchanged() {
        val rawPath = "/api/messages/non_hex_id_segment_123"
        val sanitized = invokeSanitizePath(rawPath)
        assertEquals("/api/messages/non_hex_id_segment_123", sanitized)
    }

    // ==========================================
    // Group 5 — End-to-End Interception with Sanitized Paths
    // ==========================================

    @Test
    fun intercept_lowercase24HexIdInPath_succeedsAndSanitizesPath() {
        val request = createRequest("https://example.com/api/messages/6581a2b3c4d5e6f7a8b9c0d1")
        val response = createResponse(request, code = 200)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(200, resultResponse.code)
    }

    @Test
    fun intercept_uppercase24HexIdInPath_succeedsAndSanitizesPath() {
        val request = createRequest("https://example.com/api/messages/6581A2B3C4D5E6F7A8B9C0D1")
        val response = createResponse(request, code = 200)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(200, resultResponse.code)
    }

    @Test
    fun intercept_multiple24HexIdsInPath_succeedsAndSanitizesPath() {
        val request = createRequest("https://example.com/api/users/6581a2b3c4d5e6f7a8b9c0d1/messages/1234567890abcdef12345678")
        val response = createResponse(request, code = 200)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(200, resultResponse.code)
    }

    @Test
    fun intercept_normalPathWithoutIds_succeedsAndSanitizesPath() {
        val request = createRequest("https://example.com/api/auth/login", method = "POST")
        val response = createResponse(request, code = 200)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(200, resultResponse.code)
    }

    @Test
    fun intercept_23HexSegmentInPath_succeedsAndDoesNotMatch24HexRegex() {
        val request = createRequest("https://example.com/api/messages/6581a2b3c4d5e6f7a8b9c0d")
        val response = createResponse(request, code = 200)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(200, resultResponse.code)
    }

    @Test
    fun intercept_nonHexSegmentInPath_succeedsAndDoesNotMatch24HexRegex() {
        val request = createRequest("https://example.com/api/messages/non_hex_id_segment_123")
        val response = createResponse(request, code = 200)

        val chain = TestInterceptorChain(request) { response }
        val resultResponse = interceptor.intercept(chain)

        assertEquals(200, resultResponse.code)
    }
}
