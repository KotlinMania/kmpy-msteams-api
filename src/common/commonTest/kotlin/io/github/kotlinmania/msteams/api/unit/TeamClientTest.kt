package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpRequest
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.team.TeamClient
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TeamClientTest {
    @Test
    fun getById() =
        runTest {
            val client = TeamClient("https://test.service.url", mockHttpClient())
            val result = client.getById("test_team_id")
            assertEquals("mock_team_id", result.id)
        }

    @Test
    fun getConversations() =
        runTest {
            val client = TeamClient("https://test.service.url", mockHttpClient())
            val result = client.getConversations("test_team_id")
            assertTrue(result.isNotEmpty())
            assertEquals("mock_channel_id_1", result[0].id)
        }

    @Test
    fun teamOperationsUseScopedServiceUrl() =
        runTest {
            val requests = mutableListOf<PyHttpRequest>()
            val http =
                Client(
                    http =
                        PyHttpAsyncClient(
                            transport =
                                PyHttpMockTransport { req ->
                                    requests += req
                                    if (req.url.toString().endsWith("/conversations")) {
                                        PyHttpResponse(
                                            statusCode = 200,
                                            json = mapOf("conversations" to emptyList<Any>()),
                                            headers = mapOf("content-type" to "application/json"),
                                        )
                                    } else {
                                        PyHttpResponse(
                                            statusCode = 200,
                                            json = mapOf("id" to "team-id", "name" to "Team"),
                                            headers = mapOf("content-type" to "application/json"),
                                        )
                                    }
                                },
                        ),
                )
            val client =
                ApiClient("https://test.service.url", http)
                    .fromServiceUrl("https://override.service.url/")
                    .teams

            client.getById("team-id")
            assertEquals("https://override.service.url/v3/teams/team-id", requests[0].url.toString())

            client.getConversations("team-id")
            assertEquals("https://override.service.url/v3/teams/team-id/conversations", requests[1].url.toString())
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
            val client = ApiClient("https://test.service.url", mockHttpClient(), tokenProvider = provider).teams
            client.getById("team-id")
            assertEquals(listOf<Pair<String, String?>>(PUBLIC.botScope to null), calls)
        }

    @Test
    fun getConversationsUsesAgenticIdentity() =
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
                ).teams
            client.getConversations("team-id")
            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "agentic-app-id", "agentic-user-id", "tenant-id")),
                calls,
            )
        }

    @Test
    fun httpClientProperty() {
        val mockHttp = mockHttpClient()
        val client = TeamClient("https://test.service.url", mockHttp)
        assertSame(mockHttp, client.http)

        val newHttpClient = Client(ClientOptions(baseUrl = "https://new.api.com"))
        client.http = newHttpClient
        assertSame(newHttpClient, client.http)
    }

    @Test
    fun teamClientStripsTrailingSlash() {
        val client = TeamClient("https://test.service.url/", mockHttpClient())
        assertEquals("https://test.service.url", client.serviceUrl)
    }
}
