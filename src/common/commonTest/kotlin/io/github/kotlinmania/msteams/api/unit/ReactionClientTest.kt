package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.auth.withOverrides
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.reaction.ReactionClient
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame

@Suppress("DEPRECATION")
class ReactionClientTest {
    @Test
    fun reactionClientInitialization() {
        val mockHttp = mockHttpClient()
        val client = ReactionClient("https://test.service.url", mockHttp)
        assertSame(mockHttp, client.http)
        assertEquals("https://test.service.url", client.serviceUrl)
    }

    @Test
    fun reactionClientStripsTrailingSlash() {
        val client = ReactionClient("https://test.service.url/", mockHttpClient())
        assertEquals("https://test.service.url", client.serviceUrl)
    }

    @Test
    fun reactionClientInitializationWithOptions() {
        val client = ReactionClient("https://test.service.url")
        assertNotNull(client.http)
        assertEquals("https://test.service.url", client.serviceUrl)
    }

    @Test
    fun addReaction() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val serviceUrl = "https://test.service.url"
            val client = ReactionClient(serviceUrl, httpClient)

            client.add("test_conversation_id", "test_activity_id", "like")

            val req = assertNotNull(capture.lastRequest)
            assertEquals("PUT", req.method)
            assertEquals(
                "$serviceUrl/v3/conversations/test_conversation_id/activities/test_activity_id/reactions/like",
                req.url.toString(),
            )
        }

    @Test
    fun reactionOperationsUseScopedServiceUrl() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ReactionClient("https://override.service.url/", httpClient)

            client.add("test_conversation_id", "test_activity_id", "like")
            assertEquals("PUT", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/test_activity_id/reactions/like",
                assertNotNull(capture.lastRequest).url.toString(),
            )

            client.delete("test_conversation_id", "test_activity_id", "like")
            assertEquals("DELETE", assertNotNull(capture.lastRequest).method)
            assertEquals(
                "https://override.service.url/v3/conversations/test_conversation_id/activities/test_activity_id/reactions/like",
                assertNotNull(capture.lastRequest).url.toString(),
            )
        }

    @Test
    fun addReactionUsesAgenticIdentity() =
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
            val cloud = withOverrides(PUBLIC, mapOf("agent_bot_scope" to "agentic-user-scope"))
            val identity = sampleAgenticIdentity()
            val client =
                PyWarnings.catchWarnings(record = false) {
                    ApiClient(
                        "https://test.service.url",
                        mockHttpClient(),
                        tokenProvider = provider,
                        agenticIdentity = identity,
                        cloud = cloud,
                    ).reactions
                }

            client.add("test_conversation_id", "test_activity_id", "like")

            assertEquals<List<List<String?>>>(
                listOf(listOf("agentic-user-scope", "agentic-app-id", "agentic-user-id", "tenant-id")),
                calls,
            )
        }

    @Test
    fun addReactionUsesTokenProviderForBotToken() =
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
            val client =
                PyWarnings.catchWarnings(record = false) {
                    ApiClient("https://test.service.url", mockHttpClient(), tokenProvider = provider).reactions
                }

            client.add("test_conversation_id", "test_activity_id", "like")

            assertEquals(listOf<Pair<String, String?>>(PUBLIC.botScope to null), calls)
        }

    @Test
    fun addHeartReaction() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val serviceUrl = "https://test.service.url"
            val client = ReactionClient(serviceUrl, httpClient)

            client.add("test_conversation_id", "test_activity_id", "heart")

            val req = assertNotNull(capture.lastRequest)
            assertEquals("PUT", req.method)
            assertEquals(
                "$serviceUrl/v3/conversations/test_conversation_id/activities/test_activity_id/reactions/heart",
                req.url.toString(),
            )
        }

    @Test
    fun deleteReaction() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val serviceUrl = "https://test.service.url"
            val client = ReactionClient(serviceUrl, httpClient)

            client.delete("test_conversation_id", "test_activity_id", "like")

            val req = assertNotNull(capture.lastRequest)
            assertEquals("DELETE", req.method)
            assertEquals(
                "$serviceUrl/v3/conversations/test_conversation_id/activities/test_activity_id/reactions/like",
                req.url.toString(),
            )
        }

    @Test
    fun deleteReactionUsesScopedAgenticIdentity() =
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
                PyWarnings.catchWarnings(record = false) {
                    ApiClient(
                        "https://test.service.url",
                        mockHttpClient(),
                        tokenProvider = provider,
                        agenticIdentity = identity,
                    ).reactions
                }

            client.delete("test_conversation_id", "test_activity_id", "like")

            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "agentic-app-id", "agentic-user-id", "tenant-id")),
                calls,
            )
        }

    @Test
    fun deleteLaughReaction() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val serviceUrl = "https://test.service.url"
            val client = ReactionClient(serviceUrl, httpClient)

            client.delete("test_conversation_id", "test_activity_id", "laugh")

            val req = assertNotNull(capture.lastRequest)
            assertEquals("DELETE", req.method)
            assertEquals(
                "$serviceUrl/v3/conversations/test_conversation_id/activities/test_activity_id/reactions/laugh",
                req.url.toString(),
            )
        }
}
