package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpRequest
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.kmpy.lang.PyOtelSpanKind
import io.github.kotlinmania.kmpy.lang.PyOtelStatusCode
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.auth.TokenProviderProtocol
import io.github.kotlinmania.msteams.api.auth.US_GOV
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.BaseClient
import io.github.kotlinmania.msteams.api.diagnostics.ApiOutboundTelemetryMiddleware
import io.github.kotlinmania.msteams.api.models.AgenticIdentity
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class BaseClientTest {
    private data class TokenCall(
        val kind: String,
        val scope: String,
        val appId: String? = null,
        val userId: String? = null,
        val tenantId: String? = null,
    )

    private open class RecordingTokenProvider(
        private val tokenValue: String? = "auth-provider-token",
    ) : TokenProviderAdapter() {
        val calls: MutableList<TokenCall> = mutableListOf()

        override fun resolve(
            scope: String,
            agenticAppId: String?,
            agenticUserId: String?,
            tenantId: String?,
        ): Any? {
            val kind =
                when {
                    agenticUserId != null -> "agentic_user"
                    agenticAppId != null -> "agentic_app"
                    else -> "app"
                }
            calls += TokenCall(kind, scope, agenticAppId, agenticUserId, tenantId)
            return tokenValue
        }
    }

    private class RaisingTokenProvider : RecordingTokenProvider() {
        val exception = RuntimeError("token failure")

        override fun getAppToken(
            scope: String,
            tenantId: String?,
        ): Any? {
            calls += TokenCall("app", scope, null, null, tenantId)
            throw exception
        }

        private class RuntimeError(
            message: String,
        ) : RuntimeException(message)
    }

    private class HarnessClient(
        options: Any? = null,
    ) : BaseClient(options) {
        suspend fun postResource(
            token: Any? = null,
            headers: Map<String, String>? = null,
        ): PyHttpResponse = http.post("/resource", json = mapOf("ok" to true), headers = headers, token = token)
    }

    private class BaseClientRequestRecorder {
        val requests: MutableList<PyHttpRequest> = mutableListOf()

        fun handler(request: PyHttpRequest): PyHttpResponse {
            requests += request
            return PyHttpResponse(
                statusCode = 200,
                json = mapOf("ok" to true),
                headers = mapOf("content-type" to "application/json"),
            )
        }

        val lastRequest: PyHttpRequest
            get() = requests.last()
    }

    private fun createClient(defaultToken: Any? = null): Pair<Client, BaseClientRequestRecorder> {
        val recorder = BaseClientRequestRecorder()
        val client =
            Client(
                ClientOptions(baseUrl = "https://mock.api.com", token = defaultToken),
                http =
                    PyHttpAsyncClient(
                        baseUrl = "https://mock.api.com",
                        transport = PyHttpMockTransport(recorder::handler),
                        timeout = null,
                    ),
            )
        return client to recorder
    }

    private fun createTokenProviderHarness(
        tokenProvider: RecordingTokenProvider,
        defaultAgenticIdentity: AgenticIdentity? = null,
    ): Pair<HarnessClient, BaseClientRequestRecorder> {
        val (httpClient, recorder) = createClient()
        val apiClient =
            ApiClient(
                "https://test.service.url",
                httpClient,
                tokenProvider = tokenProvider,
                agenticIdentity = defaultAgenticIdentity,
            )
        return HarnessClient(apiClient.http) to recorder
    }

    @Test
    fun apiClientUsesHttpTokenForTokenProviderWithoutMutatingSourceClient() {
        val (httpClient, _) = createClient()
        val tokenProvider = RecordingTokenProvider()

        val apiClient = ApiClient("https://test.service.url", httpClient, tokenProvider = tokenProvider)

        assertNull(httpClient.token)
        assertNotNull(apiClient.http.token)
        assertSame(httpClient.http, apiClient.http.http)
        assertEquals(httpClient.interceptors, apiClient.http.interceptors)
    }

    @Test
    fun apiClientRegistersOutboundTelemetryMiddlewareOnceAcrossClones() {
        val apiClient = ApiClient("https://test.service.url")

        val scoped = apiClient.fromServiceUrl("https://override.service.url")

        assertEquals(1, apiClient.http.middlewares.count { it is ApiOutboundTelemetryMiddleware })
        assertEquals(1, scoped.http.middlewares.count { it is ApiOutboundTelemetryMiddleware })
    }

    @Test
    fun apiClientUsesCloudTokenServiceUrlForDefaultSettings() {
        val client = ApiClient("https://test.service.url", cloud = US_GOV)

        assertEquals(US_GOV.tokenServiceUrl, client.backingApiClientSettings.oauthUrl)
    }

    @Test
    fun explicitRequestTokenWinsOverTokenProviderAndHttpClientToken() =
        runTest {
            val (httpClient, recorder) = createClient()
            val tokenProvider = RecordingTokenProvider()
            val apiClient = ApiClient("https://test.service.url", httpClient, tokenProvider = tokenProvider)
            val client = HarnessClient(apiClient.http)

            client.postResource(token = "explicit-token")

            assertEquals(emptyList(), tokenProvider.calls)
            assertEquals("Bearer explicit-token", recorder.lastRequest.headers["authorization"])
        }

    @Test
    fun explicitAuthorizationHeaderWinsOverTokenProvider() =
        runTest {
            val tokenProvider = RecordingTokenProvider()
            val (client, recorder) = createTokenProviderHarness(tokenProvider)

            client.postResource(headers = mapOf("Authorization" to "Bearer explicit-header-token"))

            assertEquals(emptyList(), tokenProvider.calls)
            assertEquals("Bearer explicit-header-token", recorder.lastRequest.headers["authorization"])
        }

    @Test
    fun httpClientTokenConflictsWithTokenProvider() {
        val tokenProvider = RecordingTokenProvider()
        val (httpClient, _) = createClient(defaultToken = "http-client-token")

        val err =
            assertFailsWith<IllegalArgumentException> {
                ApiClient("https://test.service.url", httpClient, tokenProvider = tokenProvider)
            }
        assertTrue("token provider and an HTTP client token" in err.message.orEmpty())
    }

    @Test
    fun tokenProviderTokenIsUsedWhenRequestHasNoAuth() =
        runTest {
            val tokenProvider = RecordingTokenProvider()
            val (client, recorder) = createTokenProviderHarness(tokenProvider)

            client.postResource()

            assertEquals(listOf(TokenCall("app", PUBLIC.botScope)), tokenProvider.calls)
            assertEquals("Bearer auth-provider-token", recorder.lastRequest.headers["authorization"])
        }

    @Test
    fun tokenProviderTokenRecordsAuthOutboundSpan() =
        runTest {
            val cases =
                listOf(
                    null to "app_only",
                    sampleAgenticIdentity() to "agentic_user",
                    sampleAgenticIdentity(userId = null) to "agentic_app",
                )
            for ((agenticIdentity, expectedFlow) in cases) {
                val tokenProvider = RecordingTokenProvider()
                val (client, recorder) = createTokenProviderHarness(tokenProvider, defaultAgenticIdentity = agenticIdentity)

                withRecordingTracer { tracer ->
                    client.postResource()

                    assertNotNull(recorder.lastRequest.headers["authorization"])
                    assertEquals(1, tracer.spans.size)
                    val span = tracer.spans.single()
                    assertEquals("microsoft.teams.auth.outbound", span.name)
                    assertEquals(PyOtelSpanKind.CLIENT, span.kind)
                    assertEquals(false, span.recordExceptionFlag)
                    assertEquals(false, span.setStatusOnExceptionFlag)
                    assertEquals(mapOf<String, Any?>("auth.flow" to expectedFlow), span.attributes)
                }
            }
        }

    @Test
    fun tokenProviderTokenRecordsExceptionBeforeReraising() =
        runTest {
            val tokenProvider = RaisingTokenProvider()
            val (client, _) = createTokenProviderHarness(tokenProvider)

            withRecordingTracer { tracer ->
                val raised =
                    assertFailsWith<RuntimeException> {
                        client.postResource()
                    }
                assertTrue("token failure" in raised.message.orEmpty())
                assertEquals(listOf(TokenCall("app", PUBLIC.botScope)), tokenProvider.calls)
                val span = tracer.spans.single()
                assertEquals(mapOf<String, Any?>("auth.flow" to "app_only"), span.attributes)
                assertEquals(listOf<Throwable>(tokenProvider.exception), span.recordedExceptions)
                assertEquals(PyOtelStatusCode.ERROR, span.statuses.single().statusCode)
            }
        }

    @Test
    fun noAuthorizationIsAddedWhenTokenProviderReturnsNone() =
        runTest {
            val tokenProvider = RecordingTokenProvider(tokenValue = null)
            val (client, recorder) = createTokenProviderHarness(tokenProvider)

            client.postResource()

            assertEquals(listOf(TokenCall("app", PUBLIC.botScope)), tokenProvider.calls)
            assertNull(recorder.lastRequest.headers["authorization"])
        }

    @Test
    fun httpClientTokenIsUsedWhenNoTokenProvider() =
        runTest {
            val (httpClient, recorder) = createClient(defaultToken = "http-client-token")
            val client = HarnessClient(httpClient)

            client.postResource()

            assertEquals("Bearer http-client-token", recorder.lastRequest.headers["authorization"])
        }

    @Test
    fun defaultAgenticIdentityIsUsedWithoutRequestMetadata() =
        runTest {
            val tokenProvider = RecordingTokenProvider(tokenValue = "agentic-user-token")
            val identity = sampleAgenticIdentity()
            val (client, recorder) = createTokenProviderHarness(tokenProvider, defaultAgenticIdentity = identity)

            client.postResource()

            assertEquals(
                listOf(TokenCall("agentic_user", PUBLIC.agentBotScope, "agentic-app-id", "agentic-user-id", "tenant-id")),
                tokenProvider.calls,
            )
            assertEquals("Bearer agentic-user-token", recorder.lastRequest.headers["authorization"])
        }

    @Test
    fun defaultAgenticIdentityIsPassedToTokenProvider() =
        runTest {
            val tokenProvider = RecordingTokenProvider(tokenValue = "agentic-user-token")
            val identity = sampleAgenticIdentity()
            val (client, recorder) = createTokenProviderHarness(tokenProvider, defaultAgenticIdentity = identity)

            client.postResource()

            assertEquals(
                listOf(TokenCall("agentic_user", PUBLIC.agentBotScope, "agentic-app-id", "agentic-user-id", "tenant-id")),
                tokenProvider.calls,
            )
            assertEquals("Bearer agentic-user-token", recorder.lastRequest.headers["authorization"])
        }

    @Test
    fun userBackedAgenticIdentityRequiresUserTokenProviderCapability() =
        runTest {
            val calls = mutableListOf<Pair<String, String?>>()
            val appOnlyProvider =
                object : TokenProviderProtocol {
                    override fun getAppToken(
                        scope: String,
                        tenantId: String?,
                    ): Any? {
                        calls += scope to tenantId
                        return "app-token"
                    }
                }
            val (httpClient, _) = createClient()
            val identity = sampleAgenticIdentity()
            val apiClient =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = appOnlyProvider,
                    agenticIdentity = identity,
                )
            val client = HarnessClient(apiClient.http)

            val err =
                assertFailsWith<IllegalArgumentException> {
                    client.postResource()
                }
            assertTrue("does not implement get_agentic_user_token" in err.message.orEmpty())
            assertEquals(emptyList(), calls)
        }

    @Test
    fun appBackedAgenticIdentityRequiresAppTokenProviderCapability() =
        runTest {
            val calls = mutableListOf<Pair<String, String?>>()
            val appOnlyProvider =
                object : TokenProviderProtocol {
                    override fun getAppToken(
                        scope: String,
                        tenantId: String?,
                    ): Any? {
                        calls += scope to tenantId
                        return "app-token"
                    }
                }
            val (httpClient, _) = createClient()
            val identity = sampleAgenticIdentity(userId = null)
            val apiClient =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = appOnlyProvider,
                    agenticIdentity = identity,
                )
            val client = HarnessClient(apiClient.http)

            val err =
                assertFailsWith<IllegalArgumentException> {
                    client.postResource()
                }
            assertTrue("does not implement get_agentic_app_token" in err.message.orEmpty())
            assertEquals(emptyList(), calls)
        }

    @Test
    fun httpClientTokenStillWinsWithoutTokenProvider() =
        runTest {
            val (httpClient, recorder) = createClient(defaultToken = "http-client-token")
            val client = HarnessClient(httpClient)

            client.postResource()

            assertEquals("Bearer http-client-token", recorder.lastRequest.headers["authorization"])
        }
}
