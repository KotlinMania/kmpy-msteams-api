package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyContextManager
import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpRequest
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.kmpy.lang.PyOtelSpan
import io.github.kotlinmania.kmpy.lang.PyOtelSpanKind
import io.github.kotlinmania.kmpy.lang.PyOtelStatus
import io.github.kotlinmania.kmpy.lang.PyOtelTrace
import io.github.kotlinmania.kmpy.lang.PyOtelTracer
import io.github.kotlinmania.kmpy.lang.PyOtelTracerProvider
import io.github.kotlinmania.kmpy.lang.pyJsonLoads
import io.github.kotlinmania.kmpy.lang.pyRequireMap
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import io.github.kotlinmania.msteams.api.auth.AgenticAppTokenProviderProtocol
import io.github.kotlinmania.msteams.api.auth.AgenticUserTokenProviderProtocol
import io.github.kotlinmania.msteams.api.auth.ClientCredentials
import io.github.kotlinmania.msteams.api.auth.TokenCredentials
import io.github.kotlinmania.msteams.api.auth.TokenProviderProtocol
import io.github.kotlinmania.msteams.api.models.Account
import io.github.kotlinmania.msteams.api.models.AgenticIdentity
import io.github.kotlinmania.msteams.api.models.conversation.ConversationResource
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions

fun PyHttpRequest.urlRawPath(): String {
    val raw = url.toString().substringBefore('#')
    val schemeEnd = raw.indexOf("://")
    if (schemeEnd < 0) return raw
    val pathStart = raw.indexOf('/', schemeEnd + 3)
    return if (pathStart < 0) "/" else raw.substring(pathStart)
}

fun PyHttpRequest.urlPath(): String = urlRawPath().substringBefore('?')

fun PyHttpRequest.jsonBody(): Map<String, Any?> = pyRequireMap(pyJsonLoads(content.decodeToString()), "request")

fun mockTransport(): PyHttpMockTransport =
    PyHttpMockTransport { request ->
        val url = request.url.toString()
        val responseData: Any =
            when {
                "GetAadTokens" in url ->
                    mapOf(
                        "https://graph.microsoft.com" to
                            mapOf(
                                "connectionName" to "test_connection",
                                "token" to "mock_graph_token_123",
                                "expiration" to "2024-12-01T12:00:00Z",
                            ),
                        "https://api.botframework.com" to
                            mapOf(
                                "connectionName" to "test_connection",
                                "token" to "mock_botframework_token_123",
                                "expiration" to "2024-12-01T12:00:00Z",
                            ),
                    )
                "GetTokenStatus" in url ->
                    listOf(
                        mapOf(
                            "channelId" to "test_channel_id",
                            "connectionName" to "test_connection",
                            "hasToken" to true,
                            "serviceProviderDisplayName" to "Test Provider",
                        ),
                    )
                "exchange" in url ->
                    mapOf(
                        "connectionName" to "test_connection",
                        "token" to "mock_exchanged_token_123",
                        "expiration" to "2024-12-01T12:00:00Z",
                    )
                "GetToken" in url ->
                    mapOf(
                        "connectionName" to "test_connection",
                        "token" to "mock_access_token_123",
                        "expiration" to "2024-12-01T12:00:00Z",
                    )
                "GetSignInUrl" in url -> "https://mock-signin.url/auth"
                "GetSignInResource" in url ->
                    mapOf(
                        "signInLink" to "https://mock-signin.url/auth",
                        "tokenExchangeResource" to mapOf("id" to "mock_resource_id"),
                    )
                "/v3/teams/" in url && "/conversations" in url ->
                    mapOf(
                        "conversations" to
                            listOf(
                                mapOf("id" to "mock_channel_id_1", "name" to "General", "type" to "standard"),
                                mapOf("id" to "mock_channel_id_2", "name" to "Random", "type" to "standard"),
                            ),
                    )
                "/conversations/" in url && "/pagedMembers" in url ->
                    mapOf(
                        "members" to
                            listOf(
                                mapOf(
                                    "id" to "mock_member_id",
                                    "name" to "Mock Member",
                                    "aadObjectId" to "mock_aad_object_id",
                                ),
                            ),
                        "continuationToken" to "mock_continuation_token",
                    )
                "/notification" in url && request.method == "POST" ->
                    mapOf(
                        "recipientsFailureInfo" to
                            listOf(
                                mapOf(
                                    "recipientMri" to "8:orgid:mock_recipient",
                                    "errorCode" to "BadArgument",
                                    "failureReason" to "Invalid recipient",
                                ),
                            ),
                    )
                "/conversations/" in url && url.endsWith("/members") ->
                    listOf(
                        mapOf(
                            "id" to "mock_member_id",
                            "name" to "Mock Member",
                            "aadObjectId" to "mock_aad_object_id",
                        ),
                    )
                "/conversations/" in url && "/members/" in url && request.method == "GET" ->
                    mapOf(
                        "id" to "mock_member_id",
                        "name" to "Mock Member",
                        "aadObjectId" to "mock_aad_object_id",
                    )
                "/conversations" in url && request.method == "POST" -> {
                    val hasActivity =
                        runCatching {
                            val body = pyJsonLoads(request.content.decodeToString()) as? Map<*, *>
                            body?.get("activity") != null
                        }.getOrDefault(false)
                    buildMap {
                        put("id", "mock_conversation_id")
                        put("serviceUrl", "https://mock.service.url")
                        if (hasActivity) {
                            put("activityId", "mock_activity_id")
                            put("type", "message")
                        }
                    }
                }
                "/activities" in url && request.method == "POST" ->
                    mapOf(
                        "id" to "mock_activity_id",
                        "type" to "message",
                        "text" to "Mock activity response",
                    )
                "/activities" in url && request.method == "PUT" ->
                    mapOf(
                        "id" to "mock_activity_id",
                        "type" to "message",
                        "text" to "Updated mock activity",
                    )
                "oauth2/v2.0/token" in url ->
                    mapOf(
                        "token_type" to "Bearer",
                        "expires_in" to 3600,
                        "access_token" to "mock_oauth_token_123",
                    )
                "/v1/meetings/" in url && "/participants/" in url ->
                    mapOf(
                        "user" to
                            mapOf(
                                "id" to "mock_participant_id",
                                "name" to "Mock Participant",
                                "aadObjectId" to "mock_participant_aad_id",
                            ),
                        "meeting" to
                            mapOf(
                                "id" to "mock_meeting_id",
                                "title" to "Mock Meeting",
                                "type" to "meetingChat",
                            ),
                        "conversation" to
                            mapOf(
                                "id" to "mock_conversation_id",
                                "conversationType" to "groupChat",
                                "tenantId" to "mock_tenant_id",
                            ),
                    )
                "/v1/meetings/" in url ->
                    mapOf(
                        "id" to "mock_meeting_id",
                        "details" to
                            mapOf(
                                "id" to "mock_meeting_id",
                                "title" to "Mock Meeting",
                                "type" to "meetingChat",
                                "joinUrl" to "https://teams.microsoft.com/l/meetup-join/mock_meeting",
                                "msGraphResourceId" to "mock_graph_resource_id",
                            ),
                        "conversation" to
                            mapOf(
                                "id" to "mock_conversation_id",
                                "conversationType" to "groupChat",
                                "tenantId" to "mock_tenant_id",
                            ),
                        "organizer" to
                            mapOf(
                                "id" to "mock_organizer_id",
                                "name" to "Mock Organizer",
                                "aadObjectId" to "mock_organizer_aad_id",
                            ),
                    )
                "/v3/teams/" in url ->
                    mapOf(
                        "id" to "mock_team_id",
                        "name" to "Mock Team",
                        "type" to "standard",
                        "aadGroupId" to "mock_aad_group_id",
                        "channelCount" to 5,
                        "memberCount" to 15,
                    )
                "/reactions/" in url -> mapOf("ok" to true)
                else ->
                    mapOf(
                        "ok" to true,
                        "url" to url,
                        "method" to request.method,
                        "headers" to request.headers.toMap(),
                    )
            }
        PyHttpResponse(statusCode = 200, json = responseData, headers = mapOf("content-type" to "application/json"))
    }

fun mockHttpClient(transport: PyHttpMockTransport = mockTransport()): Client =
    Client(
        ClientOptions(baseUrl = "https://mock.api.com"),
        http =
            PyHttpAsyncClient(
                baseUrl = "https://mock.api.com",
                transport = transport,
                timeout = null,
            ),
    )

class RequestCapture {
    val requests: MutableList<PyHttpRequest> = mutableListOf()

    fun handler(request: PyHttpRequest): PyHttpResponse {
        requests += request
        val url = request.url.toString()
        val responseData: Any =
            when {
                "GetAadTokens" in url ->
                    mapOf(
                        "https://graph.microsoft.com" to
                            mapOf(
                                "connectionName" to "test_connection",
                                "token" to "mock_graph_token_123",
                                "expiration" to "2024-12-01T12:00:00Z",
                            ),
                    )
                "/conversations/" in url && url.endsWith("/members") ->
                    listOf(
                        mapOf(
                            "id" to "mock_member_id",
                            "name" to "Mock Member",
                            "aadObjectId" to "mock_aad_object_id",
                        ),
                    )
                "/conversations/" in url && "/members/" in url && request.method == "GET" ->
                    mapOf(
                        "id" to "mock_member_id",
                        "name" to "Mock Member",
                        "aadObjectId" to "mock_aad_object_id",
                    )
                "/conversations" in url && request.method == "GET" ->
                    mapOf(
                        "conversations" to
                            listOf(
                                mapOf(
                                    "id" to "mock_conversation_id",
                                    "conversationType" to "personal",
                                    "isGroup" to true,
                                ),
                            ),
                        "continuationToken" to "mock_continuation_token",
                    )
                "/conversations" in url && request.method == "POST" -> {
                    val hasActivity =
                        if (request.content.isNotEmpty()) {
                            runCatching {
                                val body = pyJsonLoads(request.content.decodeToString()) as? Map<*, *>
                                body?.get("activity") != null
                            }.getOrDefault(true)
                        } else {
                            false
                        }
                    buildMap {
                        put("id", "mock_conversation_id")
                        put("type", "message")
                        put("serviceUrl", "https://mock.service.url")
                        if (hasActivity) {
                            put("activityId", "mock_activity_id")
                        }
                    }
                }
                "/activities" in url && request.method == "POST" ->
                    mapOf(
                        "id" to "mock_activity_id",
                        "type" to "message",
                        "text" to "Mock activity response",
                    )
                "/activities" in url && request.method == "PUT" ->
                    mapOf(
                        "id" to "mock_activity_id",
                        "type" to "message",
                        "text" to "Updated mock activity",
                    )
                "/activities" in url && request.method == "GET" ->
                    listOf(
                        mapOf(
                            "id" to "mock_member_id",
                            "name" to "Mock Member",
                            "aadObjectId" to "mock_aad_object_id",
                        ),
                    )
                else ->
                    mapOf(
                        "ok" to true,
                        "url" to url,
                        "method" to request.method,
                    )
            }
        return PyHttpResponse(statusCode = 200, json = responseData, headers = mapOf("content-type" to "application/json"))
    }

    val lastRequest: PyHttpRequest?
        get() = requests.lastOrNull()

    fun clear() {
        requests.clear()
    }
}

fun requestCaptureClient(): Pair<Client, RequestCapture> {
    val capture = RequestCapture()
    val transport = PyHttpMockTransport(capture::handler)
    val client =
        Client(
            ClientOptions(baseUrl = "https://mock.api.com"),
            http =
                PyHttpAsyncClient(
                    baseUrl = "https://mock.api.com",
                    transport = transport,
                    timeout = null,
                ),
        )
    return client to capture
}

fun mockClientCredentials(): ClientCredentials =
    ClientCredentials(
        clientId = "mock_client_id",
        clientSecret = "mock_client_secret",
        tenantId = "mock_tenant_id",
    )

fun mockTokenCredentials(): TokenCredentials =
    TokenCredentials(
        clientId = "mock_client_id",
        token = { rawScope: Any, _: String? ->
            val scope =
                when (rawScope) {
                    is Iterable<*> -> rawScope.joinToString(",")
                    else -> rawScope.toString()
                }
            "mock_token_for_${scope.replace('/', '_')}"
        },
        tenantId = "mock_tenant_id",
    )

fun mockAccount(): Account =
    Account(
        id = "mock_account_id",
        name = "Mock Account",
        aadObjectId = "mock_aad_object_id",
    )

fun mockActivity(): MessageActivityInput =
    MessageActivityInput(
        type = "message",
        text = "Mock activity text",
        from = Account(id = "sender_id", name = "Sender"),
    )

fun mockConversationResource(): ConversationResource =
    ConversationResource(
        id = "mock_conversation_id",
        activityId = "mock_activity_id",
        serviceUrl = "https://mock.service.url",
    )

fun mockConversationResourceWithoutActivity(): ConversationResource =
    ConversationResource(
        id = "mock_conversation_id",
        activityId = null,
        serviceUrl = "https://mock.service.url",
    )

fun mockConversationResourceMinimal(): ConversationResource =
    ConversationResource(
        id = "mock_conversation_id",
        activityId = null,
        serviceUrl = null,
    )

abstract class TokenProviderAdapter :
    TokenProviderProtocol,
    AgenticUserTokenProviderProtocol,
    AgenticAppTokenProviderProtocol {
    abstract fun resolve(
        scope: String,
        agenticAppId: String? = null,
        agenticUserId: String? = null,
        tenantId: String? = null,
    ): Any?

    override fun getAppToken(
        scope: String,
        tenantId: String?,
    ): Any? = resolve(scope = scope, agenticAppId = null, agenticUserId = null, tenantId = tenantId)

    override fun getAgenticUserToken(
        scope: String,
        agenticAppId: String,
        agenticUserId: String,
        tenantId: String?,
    ): Any? =
        resolve(
            scope = scope,
            agenticAppId = agenticAppId,
            agenticUserId = agenticUserId,
            tenantId = tenantId,
        )

    override fun getAgenticAppToken(
        scope: String,
        agenticAppId: String,
        tenantId: String?,
    ): Any? =
        resolve(
            scope = scope,
            agenticAppId = agenticAppId,
            agenticUserId = null,
            tenantId = tenantId,
        )
}

fun sampleAgenticIdentity(
    appId: String = "agentic-app-id",
    userId: String? = "agentic-user-id",
    tenantId: String? = "tenant-id",
): AgenticIdentity =
    AgenticIdentity(
        agenticAppBlueprintId = "blueprint-id",
        agenticAppId = appId,
        agenticUserId = userId,
        tenantId = tenantId,
    )

class RecordingSpan(
    val name: String,
    val kind: PyOtelSpanKind,
    val recordExceptionFlag: Boolean,
    val setStatusOnExceptionFlag: Boolean,
    val attributes: MutableMap<String, Any?> = LinkedHashMap(),
) : PyOtelSpan {
    val recordedExceptions: MutableList<Throwable> = mutableListOf()
    val statuses: MutableList<PyOtelStatus> = mutableListOf()
    var endedCount: Int = 0

    override fun setAttribute(
        key: String,
        value: Any?,
    ) {
        attributes[key] = value
    }

    override fun recordException(exception: Throwable) {
        recordedExceptions += exception
    }

    override fun setStatus(status: PyOtelStatus) {
        statuses += status
    }

    override fun end() {
        endedCount += 1
    }
}

class RecordingTracer : PyOtelTracer {
    val spans: MutableList<RecordingSpan> = mutableListOf()

    override fun startAsCurrentSpan(
        name: String,
        attributes: Map<String, Any?>?,
        kind: PyOtelSpanKind,
        recordException: Boolean,
        setStatusOnException: Boolean,
    ): PyContextManager<PyOtelSpan> {
        val span =
            RecordingSpan(
                name = name,
                kind = kind,
                recordExceptionFlag = recordException,
                setStatusOnExceptionFlag = setStatusOnException,
                attributes = attributes?.toMutableMap() ?: LinkedHashMap(),
            )
        spans += span
        return object : PyContextManager<PyOtelSpan> {
            override fun enter(): PyOtelSpan = span

            override fun exit() {
                span.end()
            }
        }
    }
}

class RecordingTracerProvider(
    val tracer: RecordingTracer = RecordingTracer(),
) : PyOtelTracerProvider {
    val calls: MutableList<Pair<String, String?>> = mutableListOf()

    override fun getTracer(
        instrumentingModuleName: String,
        instrumentingLibraryVersion: String?,
    ): PyOtelTracer {
        calls += instrumentingModuleName to instrumentingLibraryVersion
        return tracer
    }
}

suspend fun <R> withRecordingTracer(block: suspend (RecordingTracer) -> R): R {
    val provider = RecordingTracerProvider()
    return PyOtelTrace.withTracerProviderSuspend(provider) {
        block(provider.tracer)
    }
}
