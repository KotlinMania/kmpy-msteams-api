package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyDeprecationWarning
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.kmpy.lang.pyAsync
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.auth.TokenCredentials
import io.github.kotlinmania.msteams.api.auth.TokenProviderProtocol
import io.github.kotlinmania.msteams.api.auth.US_GOV
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.ApiClientSettings
import io.github.kotlinmania.msteams.api.clients.bot.BotClient
import io.github.kotlinmania.msteams.api.clients.bot.GetBotSignInResourceParams
import io.github.kotlinmania.msteams.api.clients.bot.GetBotSignInUrlParams
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@Suppress("DEPRECATION")
class BotClientTest {
    @Test
    fun botTokenGetWithClientCredentials() =
        runTest {
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }
            val response = client.token.get(mockClientCredentials())
            assertEquals("Bearer", response.tokenType)
            assertNotNull(response.accessToken)
            assertTrue(response.expiresIn > 0)
        }

    @Test
    fun botTokenGetWithTokenCredentials() =
        runTest {
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }
            val response = client.token.get(mockTokenCredentials())
            assertEquals("Bearer", response.tokenType)
            assertNotNull(response.accessToken)
            assertEquals(-1, response.expiresIn)
        }

    @Test
    fun botTokenGetGraphWithClientCredentials() =
        runTest {
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }
            val response = client.token.getGraph(mockClientCredentials())
            assertEquals("Bearer", response.tokenType)
            assertNotNull(response.accessToken)
            assertTrue(response.expiresIn > 0)
        }

    @Test
    fun botTokenGetGraphWithTokenCredentials() =
        runTest {
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }
            val response = client.token.getGraph(mockTokenCredentials())
            assertEquals("Bearer", response.tokenType)
            assertNotNull(response.accessToken)
            assertEquals(-1, response.expiresIn)
        }

    @Test
    fun botTokenGetWithNamedTokenProvider() =
        runTest {
            for (methodName in listOf("get", "get_graph")) {
                val calls = mutableListOf<Pair<String, String?>>()
                val provider =
                    object : TokenProviderProtocol {
                        override fun getAppToken(
                            scope: String,
                            tenantId: String?,
                        ): Any =
                            pyAsync {
                                calls += scope to tenantId
                                "named-token"
                            }
                    }
                val credentials = TokenCredentials(clientId = "client-id", tenantId = "tenant-id", token = provider)
                val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }

                val response =
                    if (methodName == "get") {
                        client.token.get(credentials)
                    } else {
                        client.token.getGraph(credentials)
                    }

                val expectedScope =
                    if (methodName == "get") {
                        "https://api.botframework.com/.default"
                    } else {
                        "https://graph.microsoft.com/.default"
                    }
                assertEquals("named-token", response.accessToken)
                assertEquals(listOf<Pair<String, String?>>(expectedScope to "tenant-id"), calls)
            }
        }

    @Test
    fun botTokenGetRejectsEmptyNamedToken() =
        runTest {
            val emptyProvider =
                object : TokenProviderProtocol {
                    override fun getAppToken(
                        scope: String,
                        tenantId: String?,
                    ): Any? = null
                }
            val credentials = TokenCredentials(clientId = "client-id", token = emptyProvider)
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }

            val err =
                assertFailsWith<IllegalArgumentException> {
                    client.token.get(credentials)
                }
            assertTrue("returned no app token" in err.message.orEmpty())
        }

    @Test
    fun botTokenGetWithCallableProvider() =
        runTest {
            val calls = mutableListOf<Pair<String, String?>>()
            val tokenProvider: (Any, String?) -> Any? = { rawScope, tenantId ->
                val scope = rawScope.toString()
                calls += scope to tenantId
                "token"
            }
            val credentials = TokenCredentials(clientId = "client-id", tenantId = "tenant-id", token = tokenProvider)
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }

            val response = client.token.get(credentials)

            assertEquals("token", response.accessToken)
            assertEquals(listOf<Pair<String, String?>>("https://api.botframework.com/.default" to "tenant-id"), calls)
        }

    @Test
    fun botSignInGetUrl() =
        runTest {
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }
            val params = GetBotSignInUrlParams(state = "test_state", codeChallenge = "test_challenge")
            val url = client.signIn.getUrl(params)
            assertTrue("mock-signin.url" in url)
        }

    @Test
    fun botSignInGetResource() =
        runTest {
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }
            val params = GetBotSignInResourceParams(state = "test_state", codeChallenge = "test_challenge")
            val response = client.signIn.getResource(params)
            assertNotNull(response.signInLink)
            assertTrue(response.signInLink.startsWith("http"))
            assertNotNull(response.tokenExchangeResource)
        }

    @Test
    fun botSignInUsesTokenProviderForBotToken() =
        runTest {
            val (captureHttp, capture) = requestCaptureClient()
            val calls = mutableListOf<Pair<String, String?>>()
            val provider =
                object : TokenProviderProtocol {
                    override fun getAppToken(
                        scope: String,
                        tenantId: String?,
                    ): Any {
                        calls += scope to tenantId
                        return "bot-token"
                    }
                }
            val client = ApiClient("https://test.service.url", captureHttp, tokenProvider = provider)
            val params = GetBotSignInResourceParams(state = "test_state", codeChallenge = "test_challenge")

            val bots = PyWarnings.catchWarnings(record = false) { client.bots }
            bots.signIn.getResource(params)

            assertEquals(listOf<Pair<String, String?>>("https://api.botframework.com/.default" to null), calls)
            val request = assertNotNull(capture.lastRequest)
            assertEquals("Bearer bot-token", request.headers["authorization"])
        }

    @Test
    fun httpClientSharing() {
        val mockHttp = mockHttpClient()
        val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttp) }
        assertSame(mockHttp, client.token.http)
        assertSame(mockHttp, client.signIn.http)
    }

    @Test
    fun httpClientUpdatePropagates() {
        val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient()) }
        val newHttpClient = Client(ClientOptions(baseUrl = "https://new.api.com"))
        client.http = newHttpClient
        assertSame(newHttpClient, client.token.http)
        assertSame(newHttpClient, client.signIn.http)
    }

    @Test
    fun botSignInGetResourceWithRegionalEndpoint() =
        runTest {
            val regionalSettings = ApiClientSettings(oauthUrl = "https://europe.token.botframework.com")
            val client = PyWarnings.catchWarnings(record = false) { BotClient(mockHttpClient(), regionalSettings) }
            val params = GetBotSignInResourceParams(state = "test_state", codeChallenge = "test_challenge")
            val response = client.signIn.getResource(params)
            assertNotNull(response.signInLink)
            assertTrue(response.signInLink.startsWith("http"))
        }

    @Test
    fun botTokenClientReceivesCloud() {
        val client =
            PyWarnings.catchWarnings(record = true) { w ->
                PyWarnings.simplefilter("always")
                val botClient = BotClient(cloud = US_GOV)
                assertTrue(w.any { it.warning is PyDeprecationWarning })
                botClient
            }
        assertSame(US_GOV, client.token.backingCloud)
        assertEquals("https://api.botframework.us/.default", client.token.backingCloud.botScope)
        assertEquals("https://login.microsoftonline.us", client.token.backingCloud.loginEndpoint)
    }

    @Test
    fun botSignInClientUsesCloudTokenServiceUrl() {
        val client = PyWarnings.catchWarnings(record = false) { BotClient(cloud = US_GOV) }
        assertEquals(US_GOV.tokenServiceUrl, client.signIn.backingApiClientSettings.oauthUrl)
    }

    @Test
    fun botTokenClientDefaultsToPublic() {
        val client = PyWarnings.catchWarnings(record = false) { BotClient() }
        assertSame(PUBLIC, client.token.backingCloud)
    }

    @Test
    fun apiClientPassesCloudToBotClient() {
        val api = ApiClient("https://example.com", cloud = US_GOV)
        val bots = PyWarnings.catchWarnings(record = false) { api.bots }
        assertSame(US_GOV, bots.token.backingCloud)
    }
}
