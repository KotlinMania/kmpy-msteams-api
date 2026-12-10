package io.github.kotlinmania.msteams.api.clients

import io.github.kotlinmania.httpx2.AsyncClient
import io.github.kotlinmania.httpx2.MockTransport
import io.github.kotlinmania.httpx2.Request
import io.github.kotlinmania.httpx2.Response
import io.github.kotlinmania.kmpy.lang.PyJson
import io.github.kotlinmania.kmpy.lang.pyAsync
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import io.github.kotlinmania.msteams.api.auth.CallerType
import io.github.kotlinmania.msteams.api.auth.TokenProtocol
import io.github.kotlinmania.msteams.api.auth.TokenProviderProtocol
import io.github.kotlinmania.msteams.api.clients.user.GetUserTokenParams
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class StubToken(
    private val raw: String,
) : TokenProtocol {
    override val appId: String = "app-1"
    override val appDisplayName: String? = "Test Bot"
    override val tenantId: String? = "tenant-1"
    override val serviceUrl: String = "https://smba.trafficmanager.net/teams"
    override val from: CallerType = "azure"
    override val fromId: String = "bot-1"
    override val expiration: Long? = null

    override fun isExpired(bufferMs: Int): Boolean = false

    override fun toString(): String = raw
}

class ApiClientTest {
    @Test
    fun testConversationCreateActivityPostsJsonWithBearerToken() =
        runTest {
            val capturedUrls = mutableListOf<String>()
            val capturedAuth = mutableListOf<String?>()
            var capturedBody: Map<*, *>? = null

            val transport =
                MockTransport { req: Request ->
                    capturedUrls.add(req.url.toString())
                    capturedAuth.add(req.headers.get("authorization"))
                    if (req.method == "POST" && req.url.path.endsWith("/activities")) {
                        capturedBody = PyJson.loads(req.content.decodeToString()) as? Map<*, *>
                        Response(201, json = mapOf("id" to "act-123"), request = req)
                    } else {
                        Response(404, request = req)
                    }
                }

            val httpClient =
                Client(
                    options = ClientOptions(),
                    http = AsyncClient(transport = transport),
                )
            val tokenProvider =
                object : TokenProviderProtocol {
                    override fun getAppToken(
                        scope: String,
                        tenantId: String?,
                    ): Any? = pyAsync { StubToken("bot-access-token") }
                }

            val api =
                ApiClient(
                    serviceUrl = "https://smba.trafficmanager.net/teams/",
                    options = httpClient,
                    tokenProvider = tokenProvider,
                )

            val sent =
                api.conversations.activitiesClient.create(
                    "conv-42",
                    MessageActivityInput(text = "Hello Teams from Kotlin"),
                )

            assertEquals("act-123", sent.id)
            assertEquals(1, capturedUrls.size)
            assertEquals(
                "https://smba.trafficmanager.net/teams/v3/conversations/conv-42/activities",
                capturedUrls.first(),
            )
            assertEquals("Bearer bot-access-token", capturedAuth.first())
            assertEquals("Hello Teams from Kotlin", capturedBody?.get("text"))
            assertEquals("message", capturedBody?.get("type"))
        }

    @Test
    fun testUserTokenClientGetTokenOverMockTransport() =
        runTest {
            var requestedPath = ""
            var requestedQuery = ""

            val transport =
                MockTransport { req: Request ->
                    requestedPath = req.url.path
                    requestedQuery = req.url.query.decodeToString()
                    Response(
                        200,
                        json =
                            mapOf(
                                "channelId" to "msteams",
                                "connectionName" to "graph",
                                "token" to "user-graph-jwt",
                                "expiration" to "2099-01-01T00:00:00Z",
                            ),
                        request = req,
                    )
                }

            val httpClient =
                Client(
                    options = ClientOptions(token = "bot-token"),
                    http = AsyncClient(transport = transport),
                )

            val api =
                ApiClient(
                    serviceUrl = "https://smba.trafficmanager.net/teams",
                    options = httpClient,
                )

            val tokenRes =
                api.users.getToken(
                    GetUserTokenParams(
                        channelId = "msteams",
                        userId = "user-9",
                        connectionName = "graph",
                    ),
                )

            assertEquals("user-graph-jwt", tokenRes.token)
            assertEquals("graph", tokenRes.connectionName)
            assertTrue(requestedPath.endsWith("/api/usertoken/GetToken"))
            assertTrue("userId=user-9" in requestedQuery || "user_id=user-9" in requestedQuery)
        }
}
