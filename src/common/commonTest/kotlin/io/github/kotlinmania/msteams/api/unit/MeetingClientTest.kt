package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpHeaders
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpRequest
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.meeting.MeetingClient
import io.github.kotlinmania.msteams.api.models.meetings.MeetingNotificationParams
import io.github.kotlinmania.msteams.api.models.meetings.MeetingNotificationSurface
import io.github.kotlinmania.msteams.api.models.meetings.MeetingNotificationValue
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class MeetingClientTest {
    @Test
    fun getById() =
        runTest {
            val client = MeetingClient("https://test.service.url", mockHttpClient())
            val result = client.getById("test_meeting_id")
            assertEquals("mock_meeting_id", result.id)
        }

    @Test
    fun getParticipant() =
        runTest {
            val client = MeetingClient("https://test.service.url", mockHttpClient())
            val result = client.getParticipant("test_meeting_id", "test_participant_id", "tenant-id")
            assertEquals("mock_participant_id", result.user?.id)
        }

    @Test
    fun meetingOperationsUseScopedServiceUrl() =
        runTest {
            val requests = mutableListOf<PyHttpRequest>()
            val http =
                Client(
                    http =
                        PyHttpAsyncClient(
                            transport =
                                PyHttpMockTransport { req ->
                                    requests += req
                                    when {
                                        "/participants/" in req.url.toString() ->
                                            PyHttpResponse(
                                                statusCode = 200,
                                                json = mapOf("user" to mapOf("id" to "participant-id")),
                                                headers = mapOf("content-type" to "application/json"),
                                            )
                                        "/notification" in req.url.toString() ->
                                            PyHttpResponse(
                                                statusCode = 202,
                                                content = ByteArray(0),
                                                headers = PyHttpHeaders(mapOf("content-type" to "application/json")),
                                            )
                                        else ->
                                            PyHttpResponse(
                                                statusCode = 200,
                                                json =
                                                    mapOf(
                                                        "id" to "meeting-id",
                                                        "details" to
                                                            mapOf(
                                                                "id" to "meeting-id",
                                                                "type" to "meetingChat",
                                                                "joinUrl" to "https://teams.microsoft.com/l/meetup-join/meeting-id",
                                                                "title" to "Meeting",
                                                                "msGraphResourceId" to "graph-resource-id",
                                                            ),
                                                    ),
                                                headers = mapOf("content-type" to "application/json"),
                                            )
                                    }
                                },
                        ),
                )
            val client =
                ApiClient("https://test.service.url", http)
                    .fromServiceUrl("https://override.service.url/")
                    .meetings

            client.getById("meeting-id")
            assertEquals("https://override.service.url/v1/meetings/meeting-id", requests[0].url.toString())

            client.getParticipant("meeting-id", "participant-id", "tenant-id")
            assertEquals(
                "https://override.service.url/v1/meetings/meeting-id/participants/participant-id?tenantId=tenant-id",
                requests[1].url.toString(),
            )

            val params =
                MeetingNotificationParams(
                    value =
                        MeetingNotificationValue(
                            recipients = listOf("mock_aad_oid"),
                            surfaces =
                                listOf(
                                    MeetingNotificationSurface(surface = "meetingTabIcon", tabEntityId = "test"),
                                ),
                        ),
                )
            client.sendNotification("meeting-id", params)
            assertEquals(
                "https://override.service.url/v1/meetings/meeting-id/notification",
                requests[2].url.toString(),
            )
            assertEquals(params.modelDump(byAlias = true, excludeNone = true), requests[2].jsonBody())
        }

    @Test
    fun getByIdUsesTokenProviderForBotToken() =
        runTest {
            val calls = mutableListOf<Pair<String, String?>>()
            val provider =
                object : TokenProviderAdapter() {
                    override fun resolve(
                        scope: String,
                        agenticAppId: String?,
                        agenticUserId: String?,
                        tenantId: String?,
                    ): Any {
                        calls += scope to agenticUserId
                        return "bot-token"
                    }
                }
            val client = ApiClient("https://test.service.url", mockHttpClient(), tokenProvider = provider).meetings
            client.getById("meeting-id")

            assertEquals(listOf<Pair<String, String?>>(PUBLIC.botScope to null), calls)
        }

    @Test
    fun getParticipantUsesAgenticIdentity() =
        runTest {
            val calls = mutableListOf<List<String?>>()
            val provider =
                object : TokenProviderAdapter() {
                    override fun resolve(
                        scope: String,
                        agenticAppId: String?,
                        agenticUserId: String?,
                        tenantId: String?,
                    ): Any {
                        calls += listOf(scope, agenticAppId, agenticUserId, tenantId)
                        return "agentic-user-token"
                    }
                }
            val identity = sampleAgenticIdentity()
            val client =
                ApiClient(
                    "https://test.service.url",
                    mockHttpClient(),
                    tokenProvider = provider,
                    agenticIdentity = identity,
                ).meetings
            client.getParticipant("meeting-id", "participant-id", "tenant-id")

            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "agentic-app-id", "agentic-user-id", "tenant-id")),
                calls,
            )
        }

    @Test
    fun httpClientProperty() {
        val mockHttp = mockHttpClient()
        val client = MeetingClient("https://test.service.url", mockHttp)
        assertSame(mockHttp, client.http)

        val newHttpClient = Client(ClientOptions(baseUrl = "https://new.api.com"))
        client.http = newHttpClient
        assertSame(newHttpClient, client.http)
    }

    @Test
    fun meetingClientStripsTrailingSlash() {
        val client = MeetingClient("https://test.service.url/", mockHttpClient())
        assertEquals("https://test.service.url", client.serviceUrl)
    }

    @Test
    fun sendNotificationPartialFailure() =
        runTest {
            val http =
                Client(
                    http =
                        PyHttpAsyncClient(
                            transport =
                                PyHttpMockTransport {
                                    PyHttpResponse(
                                        statusCode = 207,
                                        json =
                                            mapOf(
                                                "recipientsFailureInfo" to
                                                    listOf(
                                                        mapOf(
                                                            "recipientMri" to "8:orgid:mock_recipient",
                                                            "errorCode" to "BadArgument",
                                                            "failureReason" to "Invalid recipient",
                                                        ),
                                                    ),
                                            ),
                                        headers = mapOf("content-type" to "application/json"),
                                    )
                                },
                        ),
                )
            val client = MeetingClient("https://test.service.url", http)
            val params =
                MeetingNotificationParams(
                    value =
                        MeetingNotificationValue(
                            recipients = listOf("mock_aad_oid"),
                            surfaces =
                                listOf(
                                    MeetingNotificationSurface(surface = "meetingTabIcon", tabEntityId = "test"),
                                ),
                        ),
                )

            val result = client.sendNotification("mock_meeting_id", params)
            val nonNull = assertNotNull(result)
            val failures = assertNotNull(nonNull.recipientsFailureInfo)
            assertEquals(1, failures.size)
            assertEquals("BadArgument", failures[0].errorCode)
        }

    @Test
    fun sendNotificationFullSuccess() =
        runTest {
            val http =
                Client(
                    http =
                        PyHttpAsyncClient(
                            transport =
                                PyHttpMockTransport {
                                    PyHttpResponse(
                                        statusCode = 202,
                                        content = ByteArray(0),
                                        headers = PyHttpHeaders(mapOf("content-type" to "application/json")),
                                    )
                                },
                        ),
                )
            val client = MeetingClient("https://test.service.url", http)
            val params =
                MeetingNotificationParams(
                    value =
                        MeetingNotificationValue(
                            recipients = listOf("mock_aad_oid"),
                            surfaces =
                                listOf(
                                    MeetingNotificationSurface(surface = "meetingTabIcon", tabEntityId = "test"),
                                ),
                        ),
                )

            val result = client.sendNotification("mock_meeting_id", params)
            assertNull(result)
        }
}
