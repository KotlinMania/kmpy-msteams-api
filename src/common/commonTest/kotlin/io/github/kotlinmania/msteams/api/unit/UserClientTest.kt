package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyDeprecationWarning
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.msteams.api.auth.TokenProviderProtocol
import io.github.kotlinmania.msteams.api.auth.US_GOV
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.clients.ApiClientSettings
import io.github.kotlinmania.msteams.api.clients.user.ExchangeUserTokenParams
import io.github.kotlinmania.msteams.api.clients.user.GetUserAADTokenParams
import io.github.kotlinmania.msteams.api.clients.user.GetUserTokenParams
import io.github.kotlinmania.msteams.api.clients.user.GetUserTokenStatusParams
import io.github.kotlinmania.msteams.api.clients.user.SignOutUserParams
import io.github.kotlinmania.msteams.api.clients.user.UserClient
import io.github.kotlinmania.msteams.api.models.tokenexchange.TokenExchangeRequest
import io.github.kotlinmania.msteams.common.http.Client
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@Suppress("DEPRECATION")
class UserClientTest {
    @Test
    fun userTokenGet() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                GetUserTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                    code = "auth_code_123",
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.get(params)
            assertNotNull(response.token)
            assertEquals("mock_access_token_123", response.token)
            assertEquals("test_connection", response.connectionName)
        }

    @Test
    fun userTokenGetUsesTokenProviderForBotToken() =
        runTest {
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
            val client = ApiClient("https://test.service.url", mockHttpClient(), tokenProvider = provider).users
            val params =
                GetUserTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                )

            client.getToken(params)
            assertEquals(listOf<Pair<String, String?>>("https://api.botframework.com/.default" to null), calls)
        }

    @Test
    fun userTokenGetAad() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                GetUserAADTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    resourceUrls = listOf("https://graph.microsoft.com", "https://api.botframework.com"),
                    channelId = "test_channel_id",
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.getAad(params)
            assertNotNull(response["https://graph.microsoft.com"])
            assertNotNull(response["https://api.botframework.com"])
        }

    @Test
    fun userTokenGetStatus() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                GetUserTokenStatusParams(
                    userId = "test_user_id",
                    channelId = "test_channel_id",
                    includeFilter = "*",
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.getStatus(params)
            assertTrue(response.isNotEmpty())
            for (item in response) {
                assertEquals("test_connection", item.connectionName)
                assertEquals(true, item.hasToken)
            }
        }

    @Test
    fun userTokenSignOut() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                SignOutUserParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                )
            PyWarnings.catchWarnings(record = false) { client.token }.signOut(params)
        }

    @Test
    fun userTokenExchange() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                ExchangeUserTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                    exchangeRequest =
                        TokenExchangeRequest(
                            uri = "https://test.resource.com",
                            token = "exchange_token_123",
                        ),
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.exchange(params)
            assertEquals("mock_exchanged_token_123", response.token)
            assertEquals("test_connection", response.connectionName)
        }

    @Test
    fun httpClientSharing() {
        val mockHttp = mockHttpClient()
        val client = UserClient(mockHttp)
        val tokenClient = PyWarnings.catchWarnings(record = false) { client.token }
        assertSame(mockHttp, tokenClient.http)
    }

    @Test
    fun httpClientUpdatePropagates() {
        val client = UserClient(mockHttpClient())
        val newHttpClient = Client(ClientOptions(baseUrl = "https://new.api.com"))
        client.http = newHttpClient
        val tokenClient = PyWarnings.catchWarnings(record = false) { client.token }
        assertSame(newHttpClient, tokenClient.http)
    }

    @Test
    fun userTokenClientUsesCloudTokenServiceUrl() {
        val client = UserClient(cloud = US_GOV)
        val tokenClient = PyWarnings.catchWarnings(record = false) { client.token }
        assertEquals(US_GOV.tokenServiceUrl, tokenClient.backingApiClientSettings.oauthUrl)
    }

    @Test
    fun userTokenGetWithRegionalEndpoint() =
        runTest {
            val regionalSettings = ApiClientSettings(oauthUrl = "https://europe.token.botframework.com")
            val client = UserClient(mockHttpClient(), regionalSettings)
            val params =
                GetUserTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                    code = "auth_code_123",
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.get(params)
            assertEquals("mock_access_token_123", response.token)
            assertEquals("test_connection", response.connectionName)
        }

    @Test
    fun userTokenGetAadWithRegionalEndpoint() =
        runTest {
            val regionalSettings = ApiClientSettings(oauthUrl = "https://europe.token.botframework.com")
            val client = UserClient(mockHttpClient(), regionalSettings)
            val params =
                GetUserAADTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    resourceUrls = listOf("https://graph.microsoft.com"),
                    channelId = "test_channel_id",
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.getAad(params)
            assertNotNull(response["https://graph.microsoft.com"])
        }

    @Test
    fun userTokenGetStatusWithRegionalEndpoint() =
        runTest {
            val regionalSettings = ApiClientSettings(oauthUrl = "https://europe.token.botframework.com")
            val client = UserClient(mockHttpClient(), regionalSettings)
            val params =
                GetUserTokenStatusParams(
                    userId = "test_user_id",
                    channelId = "test_channel_id",
                    includeFilter = "*",
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.getStatus(params)
            assertTrue(response.isNotEmpty())
            for (item in response) {
                assertEquals("test_connection", item.connectionName)
                assertEquals(true, item.hasToken)
            }
        }

    @Test
    fun userTokenSignOutWithRegionalEndpoint() =
        runTest {
            val regionalSettings = ApiClientSettings(oauthUrl = "https://europe.token.botframework.com")
            val client = UserClient(mockHttpClient(), regionalSettings)
            val params =
                SignOutUserParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                )
            PyWarnings.catchWarnings(record = false) { client.token }.signOut(params)
        }

    @Test
    fun userTokenExchangeWithRegionalEndpoint() =
        runTest {
            val regionalSettings = ApiClientSettings(oauthUrl = "https://europe.token.botframework.com")
            val client = UserClient(mockHttpClient(), regionalSettings)
            val params =
                ExchangeUserTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                    exchangeRequest =
                        TokenExchangeRequest(
                            uri = "https://test.resource.com",
                            token = "exchange_token_123",
                        ),
                )
            val response = PyWarnings.catchWarnings(record = false) { client.token }.exchange(params)
            assertEquals("mock_exchanged_token_123", response.token)
            assertEquals("test_connection", response.connectionName)
        }

    @Test
    fun flattenedGetToken() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                GetUserTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                    code = "auth_code_123",
                )
            val response = client.getToken(params)
            assertEquals("mock_access_token_123", response.token)
            assertEquals("test_connection", response.connectionName)
        }

    @Test
    fun flattenedGetAadTokens() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                GetUserAADTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    resourceUrls = listOf("https://graph.microsoft.com", "https://api.botframework.com"),
                    channelId = "test_channel_id",
                )
            val response = client.getAadTokens(params)
            assertNotNull(response["https://graph.microsoft.com"])
            assertNotNull(response["https://api.botframework.com"])
        }

    @Test
    fun flattenedGetTokenStatus() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                GetUserTokenStatusParams(
                    userId = "test_user_id",
                    channelId = "test_channel_id",
                    includeFilter = "*",
                )
            val response = client.getTokenStatus(params)
            assertTrue(response.isNotEmpty())
            assertEquals("test_connection", response[0].connectionName)
            assertEquals(true, response[0].hasToken)
        }

    @Test
    fun flattenedSignOut() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                SignOutUserParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                )
            client.signOut(params)
        }

    @Test
    fun flattenedExchangeToken() =
        runTest {
            val client = UserClient(mockHttpClient())
            val params =
                ExchangeUserTokenParams(
                    userId = "test_user_id",
                    connectionName = "test_connection",
                    channelId = "test_channel_id",
                    exchangeRequest =
                        TokenExchangeRequest(
                            uri = "https://test.resource.com",
                            token = "exchange_token_123",
                        ),
                )
            val response = client.exchangeToken(params)
            assertEquals("mock_exchanged_token_123", response.token)
            assertEquals("test_connection", response.connectionName)
        }

    @Test
    fun deprecatedTokenAccessorWarns() {
        val mockHttp = mockHttpClient()
        val client = UserClient(mockHttp)
        val tokenClient =
            PyWarnings.catchWarnings(record = true) { w ->
                PyWarnings.simplefilter("always")
                val t = client.token
                assertTrue(w.any { it.warning is PyDeprecationWarning })
                t
            }
        assertSame(mockHttp, tokenClient.http)
    }
}
