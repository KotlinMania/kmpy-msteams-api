package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyDeprecationWarning
import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpRequest
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.kmpy.lang.PyLogRecord
import io.github.kotlinmania.kmpy.lang.PyLogging
import io.github.kotlinmania.kmpy.lang.PyOtelInMemoryMeterProvider
import io.github.kotlinmania.kmpy.lang.PyOtelInMemoryMetricReader
import io.github.kotlinmania.kmpy.lang.PyOtelMetrics
import io.github.kotlinmania.kmpy.lang.PyOtelSpan
import io.github.kotlinmania.kmpy.lang.PyOtelSpanKind
import io.github.kotlinmania.kmpy.lang.PyOtelStatusCode
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.kmpy.lang.pyAsync
import io.github.kotlinmania.kmpy.lang.pyRequireMap
import io.github.kotlinmania.msteams.api.activities.ActivityParams
import io.github.kotlinmania.msteams.api.activities.SentActivity
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.auth.withOverrides
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.conversation.ConversationClient
import io.github.kotlinmania.msteams.api.clients.conversation.CreateConversationParams
import io.github.kotlinmania.msteams.api.diagnostics.ApiOutboundTelemetryMetadata
import io.github.kotlinmania.msteams.api.models.AgenticIdentity
import io.github.kotlinmania.msteams.api.models.conversation.ConversationResource
import io.github.kotlinmania.msteams.common.ExperimentalWarning
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@Suppress("DEPRECATION", "LargeClass")
class ConversationClientTest {
    private fun simpleProvider(
        tokenValue: String,
        calls: MutableList<List<String?>>? = null,
    ): TokenProviderAdapter =
        object : TokenProviderAdapter() {
            override fun resolve(
                scope: String,
                agenticAppId: String?,
                agenticUserId: String?,
                tenantId: String?,
            ): Any {
                calls?.add(listOf(scope, agenticAppId, agenticUserId, tenantId))
                return tokenValue
            }
        }

    // -------------------------------------------------------------------------
    // TestConversationClient
    // -------------------------------------------------------------------------

    @Test
    fun conversationClientInitialization() {
        val mockHttp = mockHttpClient()
        val client = ConversationClient("https://test.service.url", mockHttp)
        assertSame(mockHttp, client.http)
        assertEquals("https://test.service.url", client.serviceUrl)
        assertNotNull(client.activitiesClient)
        assertNotNull(client.membersClient)
    }

    @Test
    fun conversationClientStripsTrailingSlash() {
        val client = ConversationClient("https://test.service.url/", mockHttpClient())
        assertEquals("https://test.service.url", client.serviceUrl)
        assertEquals("https://test.service.url", client.activitiesClient.serviceUrl)
        assertEquals("https://test.service.url", client.membersClient.serviceUrl)
    }

    @Test
    fun conversationClientInitializationWithOptions() {
        val options = ClientOptions(baseUrl = "https://test.api.com")
        val client = ConversationClient("https://test.service.url", options)
        assertNotNull(client.http)
        assertEquals("https://test.service.url", client.serviceUrl)
    }

    @Test
    fun createConversation() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val params =
                CreateConversationParams(
                    members = listOf(mockAccount()),
                    tenantId = "test_tenant_id",
                    activity = mockActivity(),
                    channelData = mapOf("custom" to "data"),
                )

            val response = client.create(params)

            assertNotNull(response.id)
            assertNotNull(response.activityId)
            assertNotNull(response.serviceUrl)
            val lastRequest = assertNotNull(capture.lastRequest)
            assertEquals("POST", lastRequest.method)
            assertEquals("https://test.service.url/v3/conversations", lastRequest.url.toString())
            assertEquals("test_tenant_id", lastRequest.jsonBody()["tenantId"])
        }

    @Test
    fun createConversationWithoutActivity() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val params = CreateConversationParams(members = listOf(mockAccount()), tenantId = "test_tenant_id")

            val response = client.create(params)

            assertNotNull(response.id)
            assertNull(response.activityId)
            assertNotNull(response.serviceUrl)
            val lastRequest = assertNotNull(capture.lastRequest)
            assertEquals("POST", lastRequest.method)
            assertEquals("https://test.service.url/v3/conversations", lastRequest.url.toString())
        }

    @Test
    fun createConversationUsesScopedServiceUrl() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client =
                ApiClient("https://test.service.url", httpClient)
                    .fromServiceUrl("https://override.service.url/")
                    .conversations
            val params = CreateConversationParams(members = listOf(mockAccount()), tenantId = "test_tenant_id")

            client.create(params)

            val req = assertNotNull(capture.lastRequest)
            assertEquals("POST", req.method)
            assertEquals("https://override.service.url/v3/conversations", req.url.toString())
        }

    @Test
    fun createConversationUsesTokenProviderForBotToken() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val client =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("bot-token", calls),
                ).conversations
            val params = CreateConversationParams(members = listOf(mockAccount()), tenantId = "test_tenant_id")

            client.create(params)

            assertEquals(listOf(listOf<String?>(PUBLIC.botScope, null, null, null)), calls)
            assertEquals("Bearer bot-token", assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun createConversationUsesAgenticIdentity() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val identity = sampleAgenticIdentity()
            val client =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("agentic-user-token", calls),
                    agenticIdentity = identity,
                ).conversations
            val params = CreateConversationParams(members = listOf(mockAccount()), tenantId = "test_tenant_id")

            client.create(params)

            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "agentic-app-id", "agentic-user-id", "tenant-id")),
                calls,
            )
            assertEquals("Bearer agentic-user-token", assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun conversationResourceModelValidateVariants() {
        val full =
            ConversationResource.modelValidate(
                mapOf("id" to "test_id", "activityId" to "test_activity", "serviceUrl" to "https://test.url"),
            )
        assertEquals("test_id", full.id)
        assertEquals("test_activity", full.activityId)
        assertEquals("https://test.url", full.serviceUrl)

        val noAct =
            ConversationResource.modelValidate(mapOf("id" to "test_id", "serviceUrl" to "https://test.url"))
        assertEquals("test_id", noAct.id)
        assertNull(noAct.activityId)
        assertEquals("https://test.url", noAct.serviceUrl)

        val noSvc =
            ConversationResource.modelValidate(mapOf("id" to "test_id", "activityId" to "test_activity"))
        assertEquals("test_id", noSvc.id)
        assertEquals("test_activity", noSvc.activityId)
        assertNull(noSvc.serviceUrl)

        val minimal = ConversationResource.modelValidate(mapOf("id" to "test_id"))
        assertEquals("test_id", minimal.id)
        assertNull(minimal.activityId)
        assertNull(minimal.serviceUrl)
    }

    @Test
    fun activitiesAndMembersOperations() {
        val client = ConversationClient("https://test.service.url", mockHttpClient())
        PyWarnings.catchWarnings(record = false) {
            val activities = client.activities("test_conversation_id")
            assertEquals("test_conversation_id", activities.backingConversationId)
            assertSame(client, activities.backingClient)

            val members = client.members("test_conversation_id")
            assertEquals("test_conversation_id", members.backingConversationId)
            assertSame(client, members.backingClient)
        }
    }

    // -------------------------------------------------------------------------
    // TestConversationActivityOperations
    // -------------------------------------------------------------------------

    @Test
    fun activityCreate() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val activities = PyWarnings.catchWarnings(record = false) { client.activities("test_conversation_id") }

            val result = activities.create(mockActivity())

            assertNotNull(result.id)
            val req = assertNotNull(capture.lastRequest)
            assertEquals("POST", req.method)
            assertEquals("https://test.service.url/v3/conversations/test_conversation_id/activities", req.url.toString())
            assertEquals("message", req.jsonBody()["type"])
        }

    @Test
    fun activityCreateWithScopedServiceUrl() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client =
                ApiClient("https://default.service.url", httpClient)
                    .fromServiceUrl("https://override.service.url/")
            val activities = PyWarnings.catchWarnings(record = false) { client.conversations.activities("test_conversation_id") }

            activities.create(mockActivity())

            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities",
                assertNotNull(capture.lastRequest).url.toString(),
            )
        }

    @Test
    fun activityCreateUsesTokenProviderForBotToken() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val conversations =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("bot-token", calls),
                ).conversations
            val activities = PyWarnings.catchWarnings(record = false) { conversations.activities("test_conversation_id") }

            activities.create(mockActivity())

            assertEquals(listOf(listOf<String?>(PUBLIC.botScope, null, null, null)), calls)
            assertEquals("Bearer bot-token", assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun activityCreateUsesClientAgenticIdentity() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val cloud = withOverrides(PUBLIC, mapOf("agent_bot_scope" to "agentic-user-scope"))
            val identity = sampleAgenticIdentity()
            val conversations =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("agentic-user-token", calls),
                    agenticIdentity = identity,
                    cloud = cloud,
                ).conversations
            val activities = PyWarnings.catchWarnings(record = false) { conversations.activities("test_conversation_id") }

            activities.create(mockActivity())

            assertEquals<List<List<String?>>>(
                listOf(listOf("agentic-user-scope", "agentic-app-id", "agentic-user-id", "tenant-id")),
                calls,
            )
            assertEquals("Bearer agentic-user-token", assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun activityCreateScopedAgenticIdentityOverridesClientDefault() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val defaultIdentity = sampleAgenticIdentity("default-app-id", "default-user-id", "default-tenant-id")
            val overrideIdentity = sampleAgenticIdentity("override-app-id", "override-user-id", "override-tenant-id")
            val conversations =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("override-token", calls),
                    agenticIdentity = defaultIdentity,
                ).forAgenticIdentity(overrideIdentity).conversations
            val activities = PyWarnings.catchWarnings(record = false) { conversations.activities("test_conversation_id") }

            activities.create(mockActivity())

            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "override-app-id", "override-user-id", "override-tenant-id")),
                calls,
            )
            assertEquals("Bearer override-token", assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun flattenedActivityCreateAcceptsServiceUrlAndAgenticIdentityKwargs() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val identity = sampleAgenticIdentity("override-app-id", "override-user-id", "override-tenant-id")
            val client =
                ApiClient(
                    "https://default.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("override-token", calls),
                ).conversations

            client.createActivity(
                "test_conversation_id",
                mockActivity(),
                serviceUrl = "https://override.service.url/",
                agenticIdentity = identity,
            )

            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "override-app-id", "override-user-id", "override-tenant-id")),
                calls,
            )
            val req = assertNotNull(capture.lastRequest)
            assertEquals("https://override.service.url/v3/conversations/test_conversation_id/activities", req.url.toString())
            assertNotNull(req.headers["authorization"])
        }

    @Test
    fun directActivitiesClientMethodsAcceptServiceUrlAndAgenticIdentityKwargs() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val identity = sampleAgenticIdentity("override-app-id", "override-user-id", "override-tenant-id")
            val activitiesClient =
                ApiClient(
                    "https://default.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("override-token", calls),
                ).conversations.activitiesClient
            val serviceUrl = "https://override.service.url/"

            activitiesClient.create("test_conversation_id", mockActivity(), serviceUrl = serviceUrl, agenticIdentity = identity)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities",
                assertNotNull(capture.lastRequest).url.toString(),
            )
            assertNotNull(assertNotNull(capture.lastRequest).headers["authorization"])

            activitiesClient.update(
                "test_conversation_id",
                "activity-id",
                mockActivity(),
                serviceUrl = serviceUrl,
                agenticIdentity = identity,
            )
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id",
                assertNotNull(capture.lastRequest).url.toString(),
            )
            assertNotNull(assertNotNull(capture.lastRequest).headers["authorization"])

            activitiesClient.reply(
                "test_conversation_id",
                "activity-id",
                mockActivity(),
                serviceUrl = serviceUrl,
                agenticIdentity = identity,
            )
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities",
                assertNotNull(capture.lastRequest).url.toString(),
            )
            assertNotNull(assertNotNull(capture.lastRequest).headers["authorization"])

            activitiesClient.delete("test_conversation_id", "activity-id", serviceUrl = serviceUrl, agenticIdentity = identity)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id",
                assertNotNull(capture.lastRequest).url.toString(),
            )
            assertNotNull(assertNotNull(capture.lastRequest).headers["authorization"])

            activitiesClient.getMembers(
                "test_conversation_id",
                "activity-id",
                serviceUrl = serviceUrl,
                agenticIdentity = identity,
            )
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id/members",
                assertNotNull(capture.lastRequest).url.toString(),
            )
            assertNotNull(assertNotNull(capture.lastRequest).headers["authorization"])
            assertEquals<List<List<String?>>>(
                List(5) { listOf(PUBLIC.agentBotScope, "override-app-id", "override-user-id", "override-tenant-id") },
                calls,
            )
        }

    @Test
    fun groupedActivityMethodsAcceptServiceUrlKwarg() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://default.service.url", httpClient)
            val activities = PyWarnings.catchWarnings(record = false) { client.activities("test_conversation_id") }
            val serviceUrl = "https://override.service.url/"

            activities.create(mockActivity(), serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            activities.update("activity-id", mockActivity(), serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            activities.reply("activity-id", mockActivity(), serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            activities.delete("activity-id", serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            activities.getMembers("activity-id", serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id/members",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            activities.createTargeted(mockActivity(), serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities?isTargetedActivity=true",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            activities.updateTargeted("activity-id", mockActivity(), serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id?isTargetedActivity=true",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            activities.deleteTargeted("activity-id", serviceUrl = serviceUrl)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/activity-id?isTargetedActivity=true",
                assertNotNull(capture.lastRequest).url.toString(),
            )
        }

    @Test
    fun activityCreateAgenticIdentityWithoutTokenProviderUsesHttpClientAuth() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val identity = sampleAgenticIdentity()
            val conversations =
                ApiClient("https://test.service.url", httpClient)
                    .forAgenticIdentity(identity)
                    .conversations
            val activities = PyWarnings.catchWarnings(record = false) { conversations.activities("test_conversation_id") }

            activities.create(mockActivity())

            assertNull(assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun activityCreateRecordsDiagnostics() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url/", httpClient)
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))

            val (result, tracer) =
                withRecordingTracer { recordingTracer ->
                    PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                        client.createActivity("conv-1", mockActivity()) to recordingTracer
                    }
                }

            assertEquals("mock_conversation_id", result.id)
            val metrics =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
            assertEquals(
                listOf("create"),
                metrics
                    .filter { it.name == "microsoft.teams.outbound.calls" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] },
            )
            assertTrue(metrics.none { it.name == "microsoft.teams.outbound.errors" })

            val span = tracer.spans.single()
            assertEquals("microsoft.teams.api.client", span.name)
            assertEquals(PyOtelSpanKind.CLIENT, span.kind)
            assertEquals(false, span.recordExceptionFlag)
            assertEquals(false, span.setStatusOnExceptionFlag)
            assertEquals(
                mapOf<String, Any?>(
                    "operation" to "create",
                    "service.url" to "https://test.service.url",
                    "conversation.id" to "conv-1",
                    "activity.type" to "message",
                    "activity.id" to "mock_conversation_id",
                ),
                span.attributes,
            )
            meterProvider.shutdown()
        }

    @Test
    fun requestWithoutMetadataDoesNotRecordApiClientTelemetry() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
            val apiClient = ApiClient("https://test.service.url", httpClient)
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))

            withRecordingTracer { tracer ->
                PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                    apiClient.http.post("https://test.service.url/v3/conversations", json = mapOf("ok" to true))
                }
                assertEquals(emptyList(), tracer.spans)
            }
            val metrics =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
            assertEquals(emptyList(), metrics)
            meterProvider.shutdown()
        }

    @Test
    fun apiClientMiddlewareUsesSuppliedAttributesWithoutDerivingSemantics() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
            val apiClient = ApiClient("https://test.service.url", httpClient)
            val attributes = mapOf("operation" to "create", "custom.attribute" to "custom-value")

            withRecordingTracer { tracer ->
                apiClient.http.post(
                    "https://test.service.url/v3/conversations/conv-1/activities",
                    json = mapOf("ok" to true),
                    kwargs =
                        mapOf(
                            "_metadata" to ApiOutboundTelemetryMetadata(operation = "create", attributes = attributes),
                        ),
                )
                assertEquals(1, tracer.spans.size)
                assertEquals(attributes.toMap<String, Any?>(), tracer.spans[0].attributes)
            }
        }

    @Test
    fun apiClientMiddlewareInvokesResponseHook() =
        runTest {
            val hookResponses = mutableListOf<PyHttpResponse>()
            val httpClient =
                Client(
                    ClientOptions(baseUrl = "https://test.service.url"),
                    http =
                        PyHttpAsyncClient(
                            baseUrl = "https://test.service.url",
                            transport =
                                PyHttpMockTransport {
                                    PyHttpResponse(
                                        statusCode = 200,
                                        json = mapOf("id" to "response-id"),
                                        headers = mapOf("content-type" to "application/json"),
                                    )
                                },
                        ),
                )
            val apiClient = ApiClient("https://test.service.url", httpClient)
            val onResponse: (PyOtelSpan, PyHttpResponse) -> Any? = { span, response ->
                pyAsync {
                    hookResponses += response
                    val body = pyRequireMap(response.json(), "response")
                    span.setAttribute("hook.attribute", body["id"].toString())
                }
            }

            withRecordingTracer { tracer ->
                apiClient.http.post(
                    "/v3/conversations/conv-1/activities",
                    json = mapOf("ok" to true),
                    kwargs =
                        mapOf(
                            "_metadata" to
                                ApiOutboundTelemetryMetadata(
                                    operation = "create",
                                    attributes = mapOf("operation" to "create"),
                                    onResponse = onResponse,
                                ),
                        ),
                )
                assertEquals(1, hookResponses.size)
                assertEquals(
                    mapOf<String, Any?>("operation" to "create", "hook.attribute" to "response-id"),
                    tracer.spans[0].attributes,
                )
                assertEquals(1, tracer.spans[0].endedCount)
            }
        }

    @Test
    fun apiClientMiddlewareSwallowsResponseHookFailure() =
        runTest {
            val expectedResponse =
                PyHttpResponse(
                    statusCode = 200,
                    json = mapOf("id" to "response-id"),
                    headers = mapOf("content-type" to "application/json"),
                )
            val httpClient =
                Client(
                    ClientOptions(baseUrl = "https://test.service.url"),
                    http =
                        PyHttpAsyncClient(
                            baseUrl = "https://test.service.url",
                            transport = PyHttpMockTransport { expectedResponse },
                        ),
                )
            val apiClient = ApiClient("https://test.service.url", httpClient)
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))
            val logRecords = mutableListOf<PyLogRecord>()
            val outboundLogger = PyLogging.getLogger("api.diagnostics._outbound")
            val onResponse: (PyOtelSpan, PyHttpResponse) -> Any? = { _, _ ->
                pyAsync<Any?> {
                    throw RuntimeException("hook failed")
                }
            }

            outboundLogger.onRecord = { rec -> logRecords += rec }
            try {
                withRecordingTracer { tracer ->
                    val result =
                        PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                            apiClient.http.post(
                                "/v3/conversations/conv-1/activities",
                                json = mapOf("ok" to true),
                                kwargs =
                                    mapOf(
                                        "_metadata" to
                                            ApiOutboundTelemetryMetadata(
                                                operation = "create",
                                                attributes = mapOf("operation" to "create"),
                                                onResponse = onResponse,
                                            ),
                                    ),
                            )
                        }
                    assertSame(expectedResponse, result)
                    assertEquals(1, tracer.spans.size)
                    assertEquals(mapOf<String, Any?>("operation" to "create"), tracer.spans[0].attributes)
                    assertEquals(1, tracer.spans[0].endedCount)
                    assertEquals(emptyList(), tracer.spans[0].recordedExceptions)
                    assertEquals(1, logRecords.size)
                    assertEquals("WARNING", logRecords[0].levelName)
                }
            } finally {
                outboundLogger.onRecord = null
                meterProvider.shutdown()
            }

            val errors =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
                    .filter { it.name == "microsoft.teams.outbound.errors" }
            assertEquals(emptyList(), errors)
        }

    @Test
    fun activitySendPathsSetResponseActivityIdFromClientOwnedHooks() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)

            withRecordingTracer { tracer ->
                client.createActivity("conv-1", mockActivity())
                client.updateActivity("conv-1", "act-1", mockActivity())
                client.replyToActivity("conv-1", "act-1", mockActivity())
                client.createTargetedActivity("conv-1", mockActivity())
                client.updateTargetedActivity("conv-1", "act-1", mockActivity())

                assertEquals(
                    listOf<Any?>(
                        "mock_conversation_id",
                        "mock_activity_id",
                        "mock_conversation_id",
                        "mock_conversation_id",
                        "mock_activity_id",
                    ),
                    tracer.spans.map { it.attributes["activity.id"] },
                )
            }
        }

    @Test
    fun activityCreateNestsAuthOutboundUnderApiOutboundSpan() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val client =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("bot-token", calls),
                ).conversations

            withRecordingTracer { tracer ->
                client.createActivity("conv-1", mockActivity())
                assertEquals(listOf(listOf<String?>(PUBLIC.botScope, null, null, null)), calls)
                assertEquals(
                    listOf("microsoft.teams.api.client", "microsoft.teams.auth.outbound"),
                    tracer.spans.take(2).map { it.name },
                )
            }
        }

    @Test
    fun activityCreateAuthFailureRecordsApiClientError() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
            val authError = RuntimeException("token failure")
            val throwingProvider =
                object : TokenProviderAdapter() {
                    override fun resolve(
                        scope: String,
                        agenticAppId: String?,
                        agenticUserId: String?,
                        tenantId: String?,
                    ): Any = throw authError
                }
            val client =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = throwingProvider,
                ).conversations
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))

            withRecordingTracer { tracer ->
                PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                    val raised =
                        assertFailsWith<RuntimeException> {
                            client.createActivity("conv-1", mockActivity())
                        }
                    assertTrue("token failure" in raised.message.orEmpty())
                }
                assertEquals(
                    listOf("microsoft.teams.api.client", "microsoft.teams.auth.outbound"),
                    tracer.spans.take(2).map { it.name },
                )
                assertEquals(listOf<Throwable>(authError), tracer.spans[0].recordedExceptions)
                assertEquals(
                    PyOtelStatusCode.ERROR,
                    tracer.spans[0]
                        .statuses
                        .single()
                        .statusCode,
                )
            }

            val metrics =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
            assertEquals(
                listOf<Any?>("create"),
                metrics
                    .filter { it.name == "microsoft.teams.outbound.calls" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] },
            )
            assertEquals(
                listOf<Any?>("create"),
                metrics
                    .filter { it.name == "microsoft.teams.outbound.errors" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] },
            )
            meterProvider.shutdown()
        }

    @Test
    fun requestAuthorizationHeaderBypassesTokenProviderWithMetadata() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val apiClient =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("bot-token", calls),
                )

            apiClient.http.post(
                "https://test.service.url/v3/conversations",
                headers = mapOf("Authorization" to "******"),
                json = mapOf("ok" to true),
                kwargs = mapOf("_metadata" to ApiOutboundTelemetryMetadata(operation = "create")),
            )

            assertEquals(emptyList(), calls)
            assertEquals("******", assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun activityCreateRecordsDiagnosticsOnError() =
        runTest {
            val error = RuntimeException("send failed")
            val httpClient =
                Client(
                    ClientOptions(baseUrl = "https://mock.api.com"),
                    http =
                        PyHttpAsyncClient(
                            baseUrl = "https://mock.api.com",
                            transport = PyHttpMockTransport { throw error },
                        ),
                )
            val client = ConversationClient("https://test.service.url", httpClient)
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))

            withRecordingTracer { tracer ->
                PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                    val raised =
                        assertFailsWith<RuntimeException> {
                            client.createActivity("conv-1", mockActivity())
                        }
                    assertTrue("send failed" in raised.message.orEmpty())
                }
                assertEquals(listOf<Throwable>(error), tracer.spans[0].recordedExceptions)
                assertEquals(
                    PyOtelStatusCode.ERROR,
                    tracer.spans[0]
                        .statuses
                        .single()
                        .statusCode,
                )
            }

            val metrics =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
            assertEquals(
                listOf<Any?>("create"),
                metrics
                    .filter { it.name == "microsoft.teams.outbound.calls" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] },
            )
            assertEquals(
                listOf<Any?>("create"),
                metrics
                    .filter { it.name == "microsoft.teams.outbound.errors" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] },
            )
            meterProvider.shutdown()
        }

    @Test
    fun targetedActivityOperationsRecordDiagnosticsOperations() =
        runTest {
            val client = ConversationClient("https://test.service.url", mockHttpClient())
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))

            PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                client.createTargetedActivity("conv-1", mockActivity())
                client.updateTargetedActivity("conv-1", "act-1", mockActivity())
                client.deleteTargetedActivity("conv-1", "act-1")
            }

            val calls =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
                    .filter { it.name == "microsoft.teams.outbound.calls" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] }
            assertEquals(listOf<Any?>("create_targeted", "update_targeted", "delete_targeted"), calls)
            meterProvider.shutdown()
        }

    @Test
    fun activityUpdateReplyDeleteAndGetMembers() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val activities = PyWarnings.catchWarnings(record = false) { client.activities("test_conversation_id") }

            val updated = activities.update("test_activity_id", mockActivity())
            assertNotNull(updated.id)
            assertEquals("PUT", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/test_conversation_id/activities/test_activity_id",
                assertNotNull(capture.lastRequest).url.toString(),
            )
            assertEquals("message", assertNotNull(capture.lastRequest).jsonBody()["type"])

            val replied = activities.reply("test_activity_id", mockActivity())
            assertNotNull(replied.id)
            assertEquals("POST", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/test_conversation_id/activities",
                assertNotNull(capture.lastRequest).url.toString(),
            )
            assertEquals("test_activity_id", assertNotNull(capture.lastRequest).jsonBody()["replyToId"])

            activities.delete("test_activity_id")
            assertEquals("DELETE", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/test_conversation_id/activities/test_activity_id",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            val members = activities.getMembers("test_activity_id")
            assertTrue(members.isNotEmpty())
            assertEquals("GET", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/test_conversation_id/activities/test_activity_id/members",
                assertNotNull(capture.lastRequest).url.toString(),
            )
        }

    // -------------------------------------------------------------------------
    // TestConversationMemberOperations
    // -------------------------------------------------------------------------

    @Test
    fun memberGetAllAndGet() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val members = PyWarnings.catchWarnings(record = false) { client.members("test_conversation_id") }

            val allMembers = members.getAll()
            assertTrue(allMembers.isNotEmpty())
            assertEquals("mock_member_id", allMembers[0].id)
            assertEquals("Mock Member", allMembers[0].name)
            assertEquals("mock_aad_object_id", allMembers[0].aadObjectId)
            assertEquals("GET", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/test_conversation_id/members",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            val single = members.get("test_member_id")
            assertEquals("mock_member_id", single.id)
            assertEquals("Mock Member", single.name)
            assertEquals("mock_aad_object_id", single.aadObjectId)
            assertEquals("GET", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/test_conversation_id/members/test_member_id",
                assertNotNull(capture.lastRequest).url.toString(),
            )
        }

    @Test
    fun memberOperationsUseScopedServiceUrl() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val conversations =
                ApiClient("https://test.service.url", httpClient)
                    .fromServiceUrl("https://override.service.url/")
                    .conversations
            val members = PyWarnings.catchWarnings(record = false) { conversations.members("test_conversation_id") }

            members.getAll()
            members.get("test_member_id")
            members.getPaged(pageSize = 10)

            assertEquals(
                listOf(
                    "https://override.service.url/v3/conversations/test_conversation_id/members",
                    "https://override.service.url/v3/conversations/test_conversation_id/members/test_member_id",
                    "https://override.service.url/v3/conversations/test_conversation_id/pagedMembers?pageSize=10",
                ),
                capture.requests.takeLast(3).map { it.url.toString() },
            )
        }

    @Test
    fun memberOperationsUseTokenProviderForBotToken() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val conversations =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("bot-token", calls),
                ).conversations
            val members = PyWarnings.catchWarnings(record = false) { conversations.members("test_conversation_id") }

            members.getAll()
            members.get("test_member_id")
            members.getPaged(pageSize = 10)

            assertEquals(List(3) { listOf<String?>(PUBLIC.botScope, null, null, null) }, calls)
            for (req in capture.requests.takeLast(3)) {
                assertEquals("Bearer bot-token", req.headers["authorization"])
            }
        }

    @Test
    fun memberOperationsUseAgenticIdentity() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val identity = sampleAgenticIdentity()
            val conversations =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("agentic-user-token", calls),
                    agenticIdentity = identity,
                ).conversations
            val members = PyWarnings.catchWarnings(record = false) { conversations.members("test_conversation_id") }

            members.getAll()
            members.get("test_member_id")
            members.getPaged(pageSize = 10)

            assertEquals<List<List<String?>>>(
                List(3) { listOf(PUBLIC.agentBotScope, "agentic-app-id", "agentic-user-id", "tenant-id") },
                calls,
            )
            for (req in capture.requests.takeLast(3)) {
                assertEquals("Bearer agentic-user-token", req.headers["authorization"])
            }
        }

    @Test
    fun memberGetPagedAndGetPagedWithToken() =
        runTest {
            val client = ConversationClient("https://test.service.url", mockHttpClient())
            val members = PyWarnings.catchWarnings(record = false) { client.members("test_conversation_id") }

            val result = members.getPaged()
            assertEquals(1, result.members.size)
            assertEquals("mock_member_id", result.members[0].id)
            assertEquals("mock_continuation_token", result.continuationToken)

            val requests = mutableListOf<PyHttpRequest>()
            val pagedClient =
                ConversationClient(
                    "https://test.service.url",
                    Client(
                        http =
                            PyHttpAsyncClient(
                                transport =
                                    PyHttpMockTransport { req ->
                                        requests += req
                                        PyHttpResponse(
                                            statusCode = 200,
                                            json = mapOf("members" to emptyList<Any>(), "continuationToken" to null),
                                            headers = mapOf("content-type" to "application/json"),
                                        )
                                    },
                            ),
                    ),
                )
            val pagedMembers = PyWarnings.catchWarnings(record = false) { pagedClient.members("test_conversation_id") }
            pagedMembers.getPaged(pageSize = 50, continuationToken = "some_token")
            assertEquals(listOf("50"), requests[0].url.params.getList("pageSize"))
            assertEquals(listOf("some_token"), requests[0].url.params.getList("continuationToken"))
        }

    // -------------------------------------------------------------------------
    // TestConversationClientHttpClientSharing & TestTargetedActivityOperations
    // -------------------------------------------------------------------------

    @Test
    fun httpClientSharingAndPropagation() {
        val mockHttp = mockHttpClient()
        val client = ConversationClient("https://test.service.url", mockHttp)
        assertSame(mockHttp, client.activitiesClient.http)
        assertSame(mockHttp, client.membersClient.http)
        assertSame(mockHttp, client.backingReactionsClient.http)

        val newHttpClient = Client(ClientOptions(baseUrl = "https://new.api.com"))
        client.http = newHttpClient
        assertSame(newHttpClient, client.http)
        assertSame(newHttpClient, client.activitiesClient.http)
        assertSame(newHttpClient, client.membersClient.http)
        assertSame(newHttpClient, client.backingReactionsClient.http)
    }

    @Test
    fun targetedActivityOperations() =
        runTest {
            val client = ConversationClient("https://test.service.url", mockHttpClient())
            val activities = PyWarnings.catchWarnings(record = false) { client.activities("test_conversation_id") }

            val created = activities.createTargeted(mockActivity())
            assertNotNull(created)
            val updated = activities.updateTargeted("test_activity_id", mockActivity())
            assertNotNull(updated)
            activities.deleteTargeted("test_activity_id")
        }

    // -------------------------------------------------------------------------
    // TestConversationClientFlattened & TestConversationClientDeprecatedAccessors
    // -------------------------------------------------------------------------

    @Test
    fun flattenedConversationMethods() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)

            val created = client.createActivity("conv-1", mockActivity())
            assertNotNull(created.id)
            assertEquals("POST", assertNotNull(capture.lastRequest).method)
            assertEquals("https://test.service.url/v3/conversations/conv-1/activities", assertNotNull(capture.lastRequest).url.toString())

            client.updateActivity("conv-1", "act-1", mockActivity())
            assertEquals("PUT", assertNotNull(capture.lastRequest).method)
            assertEquals("https://test.service.url/v3/conversations/conv-1/activities/act-1", assertNotNull(capture.lastRequest).url.toString())

            client.replyToActivity("conv-1", "act-1", mockActivity())
            assertEquals("POST", assertNotNull(capture.lastRequest).method)
            assertEquals("act-1", assertNotNull(capture.lastRequest).jsonBody()["replyToId"])

            client.deleteActivity("conv-1", "act-1")
            assertEquals("DELETE", assertNotNull(capture.lastRequest).method)
            assertEquals("https://test.service.url/v3/conversations/conv-1/activities/act-1", assertNotNull(capture.lastRequest).url.toString())

            val actMembers = client.getActivityMembers("conv-1", "act-1")
            assertTrue(actMembers.isNotEmpty())
            assertEquals("GET", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/conv-1/activities/act-1/members",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            val members = client.getMembers("conv-1")
            assertEquals("mock_member_id", members[0].id)
            assertEquals("GET", assertNotNull(capture.lastRequest).method)

            val member = client.getMemberById("conv-1", "member-1")
            assertEquals("mock_member_id", member.id)
            assertEquals("https://test.service.url/v3/conversations/conv-1/members/member-1", assertNotNull(capture.lastRequest).url.toString())

            val mockPaged = ConversationClient("https://test.service.url", mockHttpClient()).getPagedMembers("conv-1")
            assertEquals(1, mockPaged.members.size)
            assertEquals("mock_member_id", mockPaged.members[0].id)
            assertEquals("mock_continuation_token", mockPaged.continuationToken)

            assertNotNull(client.createTargetedActivity("conv-1", mockActivity()))
            assertNotNull(client.updateTargetedActivity("conv-1", "act-1", mockActivity()))
            client.deleteTargetedActivity("conv-1", "act-1")

            client.addReaction("conv-1", "act-1", "like")
            assertEquals("PUT", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/conv-1/activities/act-1/reactions/like",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            client.deleteReaction("conv-1", "act-1", "like")
            assertEquals("DELETE", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://test.service.url/v3/conversations/conv-1/activities/act-1/reactions/like",
                assertNotNull(capture.lastRequest).url.toString(),
            )
        }

    @Test
    fun deprecatedAccessorsWarn() {
        val client = ConversationClient("https://test.service.url", mockHttpClient())
        PyWarnings.catchWarnings(record = true) { w ->
            PyWarnings.simplefilter("always")
            client.activities("conv-1")
            assertTrue(w.any { it.warning is PyDeprecationWarning })
        }
        PyWarnings.catchWarnings(record = true) { w ->
            PyWarnings.simplefilter("always")
            client.members("conv-1")
            assertTrue(w.any { it.warning is PyDeprecationWarning })
        }
    }

    // -------------------------------------------------------------------------
    // TestReplyChains
    // -------------------------------------------------------------------------

    @Test
    fun replyChainPostingRoutesAndQueries() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)

            client.activitiesClient.backingCreateReplyChain("chat-1", "root-1", mockActivity(), false, null, null)
            var req = assertNotNull(capture.lastRequest)
            assertEquals("POST", req.method)
            assertEquals("https://test.service.url/v3/conversations/chat-1/replyChains/root-1", req.url.toString())
            assertFalse("replyToId" in req.jsonBody())

            client.activitiesClient.backingCreateReplyChain("chat-1", "root-1", mockActivity(), true, null, null)
            req = assertNotNull(capture.lastRequest)
            assertEquals("POST", req.method)
            assertEquals(
                "https://test.service.url/v3/conversations/chat-1/replyChains/root-1?isTargetedActivity=true",
                req.url.toString(),
            )
            assertFalse("replyToId" in req.jsonBody())

            PyWarnings.catchWarningsSuspend(record = false) {
                PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
                val result = client.createTargetedReplyChainActivity("chat-1", "root-1", mockActivity())
                assertNotNull(result)
                req = assertNotNull(capture.lastRequest)
                assertEquals(
                    "https://test.service.url/v3/conversations/chat-1/replyChains/root-1?isTargetedActivity=true",
                    req.url.toString(),
                )

                client.createTargetedReplyChainActivity(
                    "chat-1",
                    "root-1",
                    mockActivity(),
                    serviceUrl = "https://override.service.url/",
                )
                req = assertNotNull(capture.lastRequest)
                assertEquals(
                    "https://override.service.url/v3/conversations/chat-1/replyChains/root-1?isTargetedActivity=true",
                    req.url.toString(),
                )
            }
        }

    @Test
    fun replyChainMethodsAcceptServiceUrlAndAgenticIdentityKwargs() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val identity = sampleAgenticIdentity("override-app-id", "override-user-id", "override-tenant-id")
            val conversations =
                ApiClient(
                    "https://default.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("override-token", calls),
                ).conversations
            val callers: List<Pair<String, suspend (String, String, ActivityParams, String?, AgenticIdentity?) -> SentActivity>> =
                listOf(
                    "" to { c, a, act, s, i -> conversations.backingCreateReplyChainActivity(c, a, act, s, i) },
                    "?isTargetedActivity=true" to
                        { c, a, act, s, i -> conversations.backingCreateTargetedReplyChainActivity(c, a, act, s, i) },
                    "" to { c, a, act, s, i -> conversations.activitiesClient.createReplyChain(c, a, act, s, i) },
                    "?isTargetedActivity=true" to
                        { c, a, act, s, i -> conversations.activitiesClient.createTargetedReplyChain(c, a, act, s, i) },
                )

            for ((query, fn) in callers) {
                fn("chat-1", "root-1", mockActivity(), "https://override.service.url/", identity)
                val req = assertNotNull(capture.lastRequest)
                assertEquals("https://override.service.url/v3/conversations/chat-1/replyChains/root-1$query", req.url.toString())
                assertNotNull(req.headers["authorization"])
            }
            assertEquals<List<List<String?>>>(
                List(4) { listOf(PUBLIC.agentBotScope, "override-app-id", "override-user-id", "override-tenant-id") },
                calls,
            )
        }

    @Test
    fun replyChainRejectsDotSegmentIdBeforeSending() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val cases =
                listOf(
                    Triple(".", "root-1", "conversation_id"),
                    Triple("..", "root-1", "conversation_id"),
                    Triple("chat-1", ".", "activity_id"),
                    Triple("chat-1", "..", "activity_id"),
                )
            for ((convId, actId, name) in cases) {
                val err1 =
                    assertFailsWith<IllegalArgumentException> {
                        client.backingCreateReplyChainActivity(convId, actId, mockActivity())
                    }
                assertEquals("$name must not be a dot segment", err1.message)

                val err2 =
                    assertFailsWith<IllegalArgumentException> {
                        client.backingCreateTargetedReplyChainActivity(convId, actId, mockActivity())
                    }
                assertEquals("$name must not be a dot segment", err2.message)
            }
            assertEquals(emptyList(), capture.requests)
        }

    @Test
    fun replyChainAcceptsIdsThatOnlyContainDotsAndDoesNotModifyActivity() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val activity = mockActivity()
            val before = activity.modelDump()

            client.backingCreateReplyChainActivity("chat-1", "...", activity)
            client.backingCreateReplyChainActivity("a..b", "1.2", activity)

            assertTrue(
                capture.requests[0]
                    .url
                    .toString()
                    .endsWith("/chat-1/replyChains/..."),
            )
            assertTrue(
                capture.requests[1]
                    .url
                    .toString()
                    .endsWith("/a..b/replyChains/1.2"),
            )
            assertEquals(before, activity.modelDump())
        }

    @Test
    fun replyChainEscapesBothIdsAndSlashes() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)

            client.backingCreateReplyChainActivity("19:abc@thread.tacv2", "a:root/id", mockActivity())
            assertEquals(
                "/v3/conversations/19%3Aabc%40thread.tacv2/replyChains/a%3Aroot%2Fid",
                assertNotNull(capture.lastRequest).urlRawPath(),
            )

            client.backingCreateTargetedReplyChainActivity("19:abc@thread.tacv2", "a:root/id", mockActivity())
            assertEquals(
                "/v3/conversations/19%3Aabc%40thread.tacv2/replyChains/a%3Aroot%2Fid?isTargetedActivity=true",
                assertNotNull(capture.lastRequest).urlRawPath(),
            )

            client.backingCreateReplyChainActivity("a:chat/id", "root-1", mockActivity())
            assertTrue(assertNotNull(capture.lastRequest).urlRawPath().startsWith("/v3/conversations/a%3Achat%2Fid/replyChains/root-1"))

            client.backingCreateTargetedReplyChainActivity("a:chat/id", "root-1", mockActivity())
            assertTrue(assertNotNull(capture.lastRequest).urlRawPath().startsWith("/v3/conversations/a%3Achat%2Fid/replyChains/root-1"))
        }

    @Test
    fun replyChainRaisesBeforeSendingWhenAnIdIsBlank() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val cases =
                listOf(
                    Triple("", "root-1", "conversation_id"),
                    Triple("   ", "root-1", "conversation_id"),
                    Triple("chat-1", "", "activity_id"),
                    Triple("chat-1", "   ", "activity_id"),
                )
            for ((convId, actId, name) in cases) {
                val e1 =
                    assertFailsWith<IllegalArgumentException> {
                        client.backingCreateReplyChainActivity(convId, actId, mockActivity())
                    }
                assertTrue("$name must be a non-empty string" in e1.message.orEmpty())

                val e2 =
                    assertFailsWith<IllegalArgumentException> {
                        client.backingCreateTargetedReplyChainActivity(convId, actId, mockActivity())
                    }
                assertTrue("$name must be a non-empty string" in e2.message.orEmpty())
            }

            assertFailsWith<IllegalArgumentException> {
                client.activitiesClient.createReplyChain(" ", "root-1", mockActivity())
            }
            assertFailsWith<IllegalArgumentException> {
                client.activitiesClient.createReplyChain("chat-1", " ", mockActivity())
            }
            assertFailsWith<IllegalArgumentException> {
                client.activitiesClient.createTargetedReplyChain(" ", "root-1", mockActivity())
            }
            assertFailsWith<IllegalArgumentException> {
                client.activitiesClient.createTargetedReplyChain("chat-1", " ", mockActivity())
            }
            assertEquals(emptyList(), capture.requests)
        }

    @Test
    fun replyChainOperationsRecordDiagnosticsAndTargetedSpan() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))

            withRecordingTracer { tracer ->
                PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                    client.backingCreateReplyChainActivity("chat-1", "root-1", mockActivity())
                    client.backingCreateTargetedReplyChainActivity("chat-1", "root-1", mockActivity())
                }
                val attrs = tracer.spans[1].attributes
                assertEquals("create_targeted_reply_chain", attrs["operation"])
                assertEquals("chat-1", attrs["conversation.id"])
            }

            val calls =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
                    .filter { it.name == "microsoft.teams.outbound.calls" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] }
            assertEquals(listOf<Any?>("create_reply_chain", "create_targeted_reply_chain"), calls)
            meterProvider.shutdown()
        }

    // -------------------------------------------------------------------------
    // TestReplyChainPreviewWarning
    // -------------------------------------------------------------------------

    @Test
    fun replyChainPreviewWarningOnPublicMethodsAndAbsentOnSdkHelpers() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)

            val methods: List<Pair<String, suspend () -> SentActivity>> =
                listOf(
                    "create_reply_chain_activity" to { client.createReplyChainActivity("chat-1", "root-1", mockActivity()) },
                    "create_targeted_reply_chain_activity" to
                        { client.createTargetedReplyChainActivity("chat-1", "root-1", mockActivity()) },
                )
            for ((name, fn) in methods) {
                PyWarnings.catchWarningsSuspend(record = true) { w ->
                    PyWarnings.simplefilter("always")
                    fn()
                    fn()
                    val experimental = w.filter { it.warning is ExperimentalWarning }
                    assertEquals(2, experimental.size)
                    // Kotlin does not expose Python __doc__ at runtime, so we verify the diagnostic code in the warning payload.
                    assertTrue(experimental.all { "Diagnostic: ExperimentalTeamsThreading" in it.message })
                    assertTrue(experimental.all { name in it.message })
                }
            }

            val apiConversations = ApiClient("https://default.service.url", httpClient).conversations
            PyWarnings.catchWarningsSuspend(record = true) { w ->
                PyWarnings.simplefilter("always")
                apiConversations.createReplyChainActivity(
                    "chat-1",
                    "root-1",
                    mockActivity(),
                    serviceUrl = "https://override.service.url/",
                )
                assertEquals(1, w.count { it.warning is ExperimentalWarning })
            }

            for (serviceUrl in listOf(null, "https://override.service.url/")) {
                PyWarnings.catchWarningsSuspend(record = true) { w ->
                    PyWarnings.simplefilter("always")
                    apiConversations.backingCreateReplyChainActivity("chat-1", "root-1", mockActivity(), serviceUrl = serviceUrl)
                    apiConversations.backingCreateTargetedReplyChainActivity(
                        "chat-1",
                        "root-1",
                        mockActivity(),
                        serviceUrl = serviceUrl,
                    )
                    assertEquals(0, w.count { it.warning is ExperimentalWarning })
                    assertTrue("/replyChains/root-1" in assertNotNull(capture.lastRequest).url.toString())
                }
            }
        }

    // -------------------------------------------------------------------------
    // TestReply
    // -------------------------------------------------------------------------

    @Test
    fun replyRoutesPayloadsScopingAndDiagnostics() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ConversationClient("https://test.service.url", httpClient)
            val activity = mockActivity()
            val before = activity.modelDump()

            client.activitiesClient.reply("chat-1", "act-1", activity)
            var req = assertNotNull(capture.lastRequest)
            assertEquals("POST", req.method)
            assertEquals("https://test.service.url/v3/conversations/chat-1/activities", req.url.toString())
            assertFalse("replyChains" in req.url.toString())
            assertEquals("act-1", req.jsonBody()["replyToId"])
            assertEquals(before, activity.modelDump())

            client.replyToActivity("chat-1", "act-1", activity)
            assertEquals("act-1", assertNotNull(capture.lastRequest).jsonBody()["replyToId"])

            PyWarnings.catchWarningsSuspend(record = false) {
                client.activities("chat-1").reply("act-3", activity)
            }
            assertEquals("act-3", assertNotNull(capture.lastRequest).jsonBody()["replyToId"])

            client.replyToActivity("chat-1", "act-1", activity, serviceUrl = "https://override.service.url/")
            req = assertNotNull(capture.lastRequest)
            assertEquals("https://override.service.url/v3/conversations/chat-1/activities", req.url.toString())
            assertEquals("act-1", req.jsonBody()["replyToId"])

            client.backingCreateReplyChainActivity("chat-1", "root-1", activity)
            assertFalse("replyToId" in assertNotNull(capture.lastRequest).jsonBody())
            client.backingCreateTargetedReplyChainActivity("chat-1", "root-1", activity)
            assertFalse("replyToId" in assertNotNull(capture.lastRequest).jsonBody())

            val calls = mutableListOf<List<String?>>()
            val identity = sampleAgenticIdentity("override-app-id", "override-user-id", "override-tenant-id")
            val authedConversations =
                ApiClient(
                    "https://default.service.url",
                    httpClient,
                    tokenProvider = simpleProvider("override-token", calls),
                ).conversations
            authedConversations.replyToActivity(
                "chat-1",
                "act-1",
                activity,
                serviceUrl = "https://override.service.url/",
                agenticIdentity = identity,
            )
            authedConversations.activitiesClient.reply(
                "chat-1",
                "act-1",
                activity,
                serviceUrl = "https://override.service.url/",
                agenticIdentity = identity,
            )
            assertEquals<List<List<String?>>>(
                List(2) { listOf(PUBLIC.agentBotScope, "override-app-id", "override-user-id", "override-tenant-id") },
                calls,
            )

            val metricReader = PyOtelInMemoryMetricReader()
            val meterProvider = PyOtelInMemoryMeterProvider(metricReaders = listOf(metricReader))
            PyOtelMetrics.withMeterProviderSuspend(meterProvider) {
                client.replyToActivity("chat-1", "act-1", activity)
            }
            val ops =
                assertNotNull(metricReader.getMetricsData())
                    .resourceMetrics
                    .flatMap { it.scopeMetrics }
                    .flatMap { it.metrics }
                    .filter { it.name == "microsoft.teams.outbound.calls" }
                    .flatMap { it.dataPoints }
                    .map { it.attributes["operation"] }
            assertEquals(listOf<Any?>("reply"), ops)
            meterProvider.shutdown()
        }
}
