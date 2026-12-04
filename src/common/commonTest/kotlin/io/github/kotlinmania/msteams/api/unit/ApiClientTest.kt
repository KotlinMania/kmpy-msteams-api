package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyDeprecationWarning
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.clients.AGENTIC_IDENTITY_CLEAR
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.reaction.ReactionClient
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ApiClientTest {
    private fun simpleTokenProvider(value: String = "agentic-user-token"): TokenProviderAdapter =
        object : TokenProviderAdapter() {
            override fun resolve(
                scope: String,
                agenticAppId: String?,
                agenticUserId: String?,
                tenantId: String?,
            ): Any? = value
        }

    @Suppress("DEPRECATION")
    @Test
    fun reactionsFirstAccessCreatesReactionClient() {
        val mockHttp = mockHttpClient()
        val client = ApiClient("https://mock.service.url", mockHttp)
        assertNull(client.backingReactions)

        val reactions = PyWarnings.catchWarnings(record = false) { client.reactions }

        assertNotNull(reactions)
    }

    @Suppress("DEPRECATION")
    @Test
    fun reactionsInheritsAgenticIdentityAuthDefaults() {
        val mockHttp = mockHttpClient()
        val identity = sampleAgenticIdentity()
        val client =
            ApiClient(
                "https://mock.service.url",
                mockHttp,
                tokenProvider = simpleTokenProvider(),
                agenticIdentity = identity,
            )

        val reactions = PyWarnings.catchWarnings(record = false) { client.reactions }

        assertNotNull(client.http.token)
        assertSame(client.http, reactions.http)
    }

    @Suppress("DEPRECATION")
    @Test
    fun reactionsSecondAccessReturnsCachedClient() {
        val client = ApiClient("https://mock.service.url", mockHttpClient())
        PyWarnings.catchWarnings(record = false) {
            val first = client.reactions
            val second = client.reactions
            assertSame(first, second)
        }
    }

    @Test
    fun httpSetterUpdatesAllSubClients() {
        val client = ApiClient("https://mock.service.url", mockHttpClient())
        val newHttp = Client(ClientOptions(baseUrl = "https://new.service.url"))

        client.http = newHttp

        assertSame(newHttp, client.backingHttp)
        assertSame(newHttp, client.backingBots.http)
        assertSame(newHttp, client.conversations.http)
        assertSame(newHttp, client.users.http)
        assertSame(newHttp, client.teams.http)
        assertSame(newHttp, client.meetings.http)
    }

    @Test
    fun httpSetterWithoutReactionsDoesNotError() {
        val client = ApiClient("https://mock.service.url", mockHttpClient())
        assertNull(client.backingReactions)

        val newHttp = Client(ClientOptions(baseUrl = "https://new.service.url"))
        client.http = newHttp

        assertSame(newHttp, client.backingHttp)
        assertNull(client.backingReactions)
    }

    @Suppress("DEPRECATION")
    @Test
    fun httpSetterAlsoUpdatesReactionsWhenInstantiated() {
        val client = ApiClient("https://mock.service.url", mockHttpClient())
        PyWarnings.catchWarnings(record = false) { client.reactions }
        assertNotNull(client.backingReactions)

        val newHttp = Client(ClientOptions(baseUrl = "https://new.service.url"))
        client.http = newHttp

        assertSame(newHttp, checkNotNull(client.backingReactions).http)
        assertSame(newHttp, client.backingHttp)
    }

    @Suppress("DEPRECATION")
    @Test
    fun reactionsAccessorWarns() {
        val client = ApiClient("https://mock.service.url", mockHttpClient())
        PyWarnings.catchWarnings(record = true) { w ->
            PyWarnings.simplefilter("always")
            val reactions = client.reactions
            assertNotNull(reactions)
            assertTrue(w.any { it.warning is PyDeprecationWarning })
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun botsAccessorWarns() {
        val client = ApiClient("https://mock.service.url", mockHttpClient())
        PyWarnings.catchWarnings(record = true) { w ->
            PyWarnings.simplefilter("always")
            val bots = client.bots
            assertNotNull(bots.signIn)
            assertTrue(w.any { it.warning is PyDeprecationWarning })
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun deprecatedReactionsAddStillRoutes() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val client = ApiClient("https://mock.service.url", httpClient)
            var reactions: ReactionClient? = null
            PyWarnings.catchWarnings(record = true) { w ->
                PyWarnings.simplefilter("always")
                reactions = client.reactions
                assertTrue(w.any { it.warning is PyDeprecationWarning })
            }

            checkNotNull(reactions).add("conv-1", "act-1", "like")

            val req = assertNotNull(capture.lastRequest)
            assertEquals("PUT", req.method)
            assertEquals(
                "https://mock.service.url/v3/conversations/conv-1/activities/act-1/reactions/like",
                req.url.toString(),
            )
        }

    @Test
    fun clonePreservesDefaultsWhenOmitted() {
        val identity = sampleAgenticIdentity()
        val client = ApiClient("https://mock.service.url", mockHttpClient(), agenticIdentity = identity)

        val clone = client.clone()

        assertEquals("https://mock.service.url", clone.serviceUrl)
        assertSame(identity, clone.backingDefaultAgenticIdentity)
        assertSame(client.backingApiClientSettings, clone.backingApiClientSettings)
        assertSame(client.backingCloud, clone.backingCloud)
    }

    @Test
    fun cloneReusesUnderlyingHttpClientWhenAgenticIdentityIsUnchanged() {
        val identity = sampleAgenticIdentity()
        val client =
            ApiClient(
                "https://mock.service.url",
                mockHttpClient(),
                tokenProvider = simpleTokenProvider(),
                agenticIdentity = identity,
            )

        val clone = client.fromServiceUrl("https://override.service.url")

        assertNotSame(client.http, clone.http)
        assertSame(client.http.http, clone.http.http)
        assertSame(identity, clone.backingDefaultAgenticIdentity)
    }

    @Test
    fun cloneReplacesHttpClientWhenAgenticIdentityChanges() {
        val defaultIdentity = sampleAgenticIdentity("default-app-id", "default-user-id", "default-tenant-id")
        val overrideIdentity = sampleAgenticIdentity("override-app-id", "override-user-id", "override-tenant-id")
        val client =
            ApiClient(
                "https://mock.service.url",
                mockHttpClient(),
                tokenProvider = simpleTokenProvider(),
                agenticIdentity = defaultIdentity,
            )

        val clone = client.forAgenticIdentity(overrideIdentity)

        assertNotSame(client.http, clone.http)
        assertSame(client.http.http, clone.http.http)
        assertSame(overrideIdentity, clone.backingDefaultAgenticIdentity)
    }

    @Test
    fun clonePreservesAgenticIdentityWithExplicitNone() {
        val identity = sampleAgenticIdentity()
        val client = ApiClient("https://mock.service.url", mockHttpClient(), agenticIdentity = identity)

        val clone = client.clone(agenticIdentity = null)

        assertSame(identity, clone.backingDefaultAgenticIdentity)
    }

    @Test
    fun cloneCanOverrideServiceUrlAndClearAgenticIdentity() {
        val identity = sampleAgenticIdentity()
        val client = ApiClient("https://mock.service.url", mockHttpClient(), agenticIdentity = identity)

        val clone = client.clone(serviceUrl = "https://override.service.url/", agenticIdentity = AGENTIC_IDENTITY_CLEAR)

        assertEquals("https://override.service.url", clone.serviceUrl)
        assertNull(clone.backingDefaultAgenticIdentity)
    }

    @Test
    fun scopedHelpersCreateExpectedClones() {
        val identity = sampleAgenticIdentity()
        val client = ApiClient("https://mock.service.url", mockHttpClient())

        val serviceScoped = client.fromServiceUrl("https://override.service.url/")
        val identityScoped = client.forAgenticIdentity(identity)

        assertEquals("https://override.service.url", serviceScoped.serviceUrl)
        assertSame(identity, identityScoped.backingDefaultAgenticIdentity)
    }

    @Test
    fun cloneUsesScopedAgenticIdentityForAuth() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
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
            val defaultIdentity = sampleAgenticIdentity("default-app-id", "default-user-id", "default-tenant-id")
            val overrideIdentity = sampleAgenticIdentity("override-app-id", "override-user-id", "override-tenant-id")
            val client =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = provider,
                    agenticIdentity = defaultIdentity,
                )

            client.forAgenticIdentity(overrideIdentity).conversations.createActivity(
                "test_conversation_id",
                mockActivity(),
            )

            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "override-app-id", "override-user-id", "override-tenant-id")),
                calls,
            )
            assertNotNull(assertNotNull(capture.lastRequest).headers["authorization"])
        }

    @Test
    fun cloneUsesTokenForEachScopedAgenticIdentity() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val identity1 = sampleAgenticIdentity("agentic-app-id-1", "agentic-user-id-1", "tenant-id")
            val identity2 = sampleAgenticIdentity("agentic-app-id-2", "agentic-user-id-2", "tenant-id")
            val provider =
                object : TokenProviderAdapter() {
                    override fun resolve(
                        scope: String,
                        agenticAppId: String?,
                        agenticUserId: String?,
                        tenantId: String?,
                    ): Any {
                        calls += listOf(scope, agenticAppId, agenticUserId, tenantId)
                        return when (agenticAppId) {
                            identity1.agenticAppId -> "token-1"
                            identity2.agenticAppId -> "token-2"
                            else -> "default-token"
                        }
                    }
                }
            val client = ApiClient("https://test.service.url", httpClient, tokenProvider = provider)

            client.forAgenticIdentity(identity1).conversations.createActivity("test_conversation_id", mockActivity())
            val firstRequest = assertNotNull(capture.lastRequest)
            client.forAgenticIdentity(identity2).conversations.createActivity("test_conversation_id", mockActivity())
            val secondRequest = assertNotNull(capture.lastRequest)

            assertEquals<List<List<String?>>>(
                listOf(
                    listOf(PUBLIC.agentBotScope, "agentic-app-id-1", "agentic-user-id-1", "tenant-id"),
                    listOf(PUBLIC.agentBotScope, "agentic-app-id-2", "agentic-user-id-2", "tenant-id"),
                ),
                calls,
            )
            assertEquals("Bearer token-1", firstRequest.headers["authorization"])
            assertEquals("Bearer token-2", secondRequest.headers["authorization"])
        }

    @Test
    fun chainedCloneUsesTokenForNewScopedAgenticIdentity() =
        runTest {
            val (httpClient, capture) = requestCaptureClient()
            val calls = mutableListOf<List<String?>>()
            val identity1 = sampleAgenticIdentity("agentic-app-id-1", "agentic-user-id-1", "tenant-id")
            val identity2 = sampleAgenticIdentity("agentic-app-id-2", "agentic-user-id-2", "tenant-id")
            val provider =
                object : TokenProviderAdapter() {
                    override fun resolve(
                        scope: String,
                        agenticAppId: String?,
                        agenticUserId: String?,
                        tenantId: String?,
                    ): Any {
                        calls += listOf(scope, agenticAppId, agenticUserId, tenantId)
                        return when (agenticAppId) {
                            identity1.agenticAppId -> "token-1"
                            identity2.agenticAppId -> "token-2"
                            else -> "default-token"
                        }
                    }
                }
            val client = ApiClient("https://test.service.url", httpClient, tokenProvider = provider)

            client
                .fromServiceUrl("https://override.service.url")
                .forAgenticIdentity(identity1)
                .conversations
                .createActivity("test_conversation_id", mockActivity())
            val firstRequest = assertNotNull(capture.lastRequest)

            client
                .forAgenticIdentity(identity1)
                .forAgenticIdentity(identity2)
                .conversations
                .createActivity("test_conversation_id", mockActivity())
            val secondRequest = assertNotNull(capture.lastRequest)

            assertEquals<List<List<String?>>>(
                listOf(
                    listOf(PUBLIC.agentBotScope, "agentic-app-id-1", "agentic-user-id-1", "tenant-id"),
                    listOf(PUBLIC.agentBotScope, "agentic-app-id-2", "agentic-user-id-2", "tenant-id"),
                ),
                calls,
            )
            assertEquals("Bearer token-1", firstRequest.headers["authorization"])
            assertTrue(firstRequest.url.toString().startsWith("https://override.service.url/"))
            assertEquals("Bearer token-2", secondRequest.headers["authorization"])
            assertTrue(secondRequest.url.toString().startsWith("https://test.service.url/"))
        }

    @Test
    fun cloneNonePreservesScopedAgenticIdentity() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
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
                        return "bot-token"
                    }
                }
            val defaultIdentity = sampleAgenticIdentity("default-app-id", "default-user-id", "default-tenant-id")
            val client =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = provider,
                    agenticIdentity = defaultIdentity,
                )

            client.clone(agenticIdentity = null).conversations.createActivity("test_conversation_id", mockActivity())

            assertEquals<List<List<String?>>>(
                listOf(listOf(PUBLIC.agentBotScope, "default-app-id", "default-user-id", "default-tenant-id")),
                calls,
            )
        }

    @Test
    fun cloneClearClearsScopedAgenticIdentity() =
        runTest {
            val (httpClient, _) = requestCaptureClient()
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
                        return "bot-token"
                    }
                }
            val defaultIdentity = sampleAgenticIdentity("default-app-id", "default-user-id", "default-tenant-id")
            val client =
                ApiClient(
                    "https://test.service.url",
                    httpClient,
                    tokenProvider = provider,
                    agenticIdentity = defaultIdentity,
                )

            client
                .clone(agenticIdentity = AGENTIC_IDENTITY_CLEAR)
                .conversations
                .createActivity("test_conversation_id", mockActivity())

            assertEquals(listOf(listOf<String?>(PUBLIC.botScope, null, null, null)), calls)
        }

    @Test
    fun httpClientTokenConflictsWithTokenProviderOnCloneWithToken() {
        val (httpClient, _) = requestCaptureClient()
        val withToken = httpClient.clone(ClientOptions(token = "http-client-token"), shareHttp = true)

        val err =
            assertFailsWith<IllegalArgumentException> {
                ApiClient(
                    "https://test.service.url",
                    withToken,
                    tokenProvider = simpleTokenProvider(),
                    agenticIdentity = sampleAgenticIdentity(),
                )
            }
        assertTrue("token provider and an HTTP client token" in err.message.orEmpty())
    }
}
