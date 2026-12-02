package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyTime
import io.github.kotlinmania.msteams.api.auth.CallerIds
import io.github.kotlinmania.msteams.api.auth.JsonWebToken
import io.github.kotlinmania.pyjwt.encode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JsonWebTokenTest {
    private fun buildToken(tokenPayload: Map<String, Any?>): String {
        val secretKey = "test_key"
        return encode(tokenPayload, secretKey, algorithm = "HS256")
    }

    @Test
    fun shouldBeFromBot() {
        val tokenPayload =
            mapOf<String, Any?>(
                "kid" to "456",
                "appid" to "test",
                "tid" to "789",
                "serviceurl" to "https://smba.test.com/",
                "aud" to "123",
                "iss" to "test",
            )
        val strToken = buildToken(tokenPayload)

        val token = JsonWebToken(strToken)

        assertEquals("123", token.audience)
        assertEquals("test", token.issuer)
        assertEquals("456", token.keyId)
        assertEquals("test", token.appId)
        assertEquals("789", token.tenantId)
        assertNull(token.version)
        assertEquals("bot", token.from)
        assertEquals("${CallerIds.BOT.value}:test", token.fromId)
        assertEquals("https://smba.test.com", token.serviceUrl)
        assertEquals(strToken, token.toString())
    }

    @Test
    fun shouldBeFromAzure() {
        val tokenPayload =
            mapOf<String, Any?>(
                "serviceurl" to "https://smba.test.com",
            )
        val strToken = buildToken(tokenPayload)

        val token = JsonWebToken(strToken)

        assertEquals("", token.appId)
        assertEquals("azure", token.from)
        assertEquals(CallerIds.AZURE.value, token.fromId)
        assertEquals("https://smba.test.com", token.serviceUrl)
    }

    @Test
    fun shouldHaveDefaultServiceUrl() {
        val strToken = buildToken(emptyMap())

        val token = JsonWebToken(strToken)

        assertEquals("", token.appId)
        assertEquals("azure", token.from)
        assertEquals(CallerIds.AZURE.value, token.fromId)
        assertEquals("https://smba.trafficmanager.net/teams", token.serviceUrl)
    }

    @Test
    fun expirationHandling() {
        val futureExp = PyTime.time().toInt() + 3600
        val futureToken = JsonWebToken(buildToken(mapOf("exp" to futureExp)))

        assertEquals(futureExp.toLong() * 1000L, futureToken.expiration)
        assertFalse(futureToken.isExpired())
        assertTrue(futureToken.isExpired(bufferMs = 4_000_000))

        val pastExp = PyTime.time().toInt() - 3600
        val pastToken = JsonWebToken(buildToken(mapOf("exp" to pastExp)))

        assertTrue(pastToken.isExpired())
    }

    @Test
    fun noExpiration() {
        val token = JsonWebToken(buildToken(emptyMap()))

        assertNull(token.expiration)
        assertFalse(token.isExpired())
    }
}
