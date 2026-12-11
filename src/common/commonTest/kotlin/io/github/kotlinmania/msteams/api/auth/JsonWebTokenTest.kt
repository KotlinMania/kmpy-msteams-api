package io.github.kotlinmania.msteams.api.auth

import io.github.kotlinmania.kmpy.lang.PyTime
import io.github.kotlinmania.pyjwt.encode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JsonWebTokenTest {
    @Test
    fun testPost2038ExpirationDoesNotOverflowInt32() {
        val year2100Seconds = 4_102_444_800L
        val rawJwt =
            encode(
                payload =
                    mapOf(
                        "aud" to "https://api.botframework.com/.default",
                        "iss" to "https://login.microsoftonline.com/tenant-1/v2.0",
                        "appid" to "app-2038",
                        "tid" to "tenant-1",
                        "exp" to year2100Seconds,
                    ),
                key = "unit-test-secret",
                algorithm = "HS256",
            )

        val jwt = JsonWebToken(rawJwt)
        assertEquals(year2100Seconds * 1000L, jwt.expiration)
        assertFalse(jwt.isExpired(), "Post-2038 JWT must not be reported as expired")
        assertEquals("app-2038", jwt.appId)
        assertEquals("tenant-1", jwt.tenantId)
    }

    @Test
    fun testNearTermAndPastExpirationDetection() {
        val nowSec = PyTime.time().toLong()
        val futureJwt =
            JsonWebToken(
                encode(
                    payload = mapOf("appid" to "app-future", "exp" to (nowSec + 3600L)),
                    key = "unit-test-secret",
                    algorithm = "HS256",
                ),
            )
        assertFalse(futureJwt.isExpired())

        val pastJwt =
            JsonWebToken(
                encode(
                    payload = mapOf("appid" to "app-past", "exp" to (nowSec - 60L)),
                    key = "unit-test-secret",
                    algorithm = "HS256",
                ),
            )
        assertTrue(pastJwt.isExpired())
    }
}
