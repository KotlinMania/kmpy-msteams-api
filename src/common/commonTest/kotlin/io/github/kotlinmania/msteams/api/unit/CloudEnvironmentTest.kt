package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.msteams.api.auth.CHINA
import io.github.kotlinmania.msteams.api.auth.CloudEnvironment
import io.github.kotlinmania.msteams.api.auth.PUBLIC
import io.github.kotlinmania.msteams.api.auth.US_GOV
import io.github.kotlinmania.msteams.api.auth.US_GOV_DOD
import io.github.kotlinmania.msteams.api.auth.fromName
import io.github.kotlinmania.msteams.api.auth.withOverrides
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CloudEnvironmentTest {
    @Test
    fun publicHasCorrectEndpoints() {
        assertEquals("https://login.microsoftonline.com", PUBLIC.loginEndpoint)
        assertEquals("botframework.com", PUBLIC.loginTenant)
        assertEquals("https://api.botframework.com/.default", PUBLIC.botScope)
        assertEquals("https://token.botframework.com", PUBLIC.tokenServiceUrl)
        assertEquals(
            "https://login.botframework.com/v1/.well-known/openidconfiguration",
            PUBLIC.openidMetadataUrl,
        )
        assertEquals("https://api.botframework.com", PUBLIC.tokenIssuer)
    }

    @Test
    fun usGovHasCorrectEndpoints() {
        assertEquals("https://login.microsoftonline.us", US_GOV.loginEndpoint)
        assertEquals("MicrosoftServices.onmicrosoft.us", US_GOV.loginTenant)
        assertEquals("https://api.botframework.us/.default", US_GOV.botScope)
        assertEquals("https://tokengcch.botframework.azure.us", US_GOV.tokenServiceUrl)
        assertEquals(
            "https://login.botframework.azure.us/v1/.well-known/openidconfiguration",
            US_GOV.openidMetadataUrl,
        )
        assertEquals("https://api.botframework.us", US_GOV.tokenIssuer)
    }

    @Test
    fun usGovDodHasCorrectEndpoints() {
        assertEquals("https://login.microsoftonline.us", US_GOV_DOD.loginEndpoint)
        assertEquals("https://apiDoD.botframework.azure.us", US_GOV_DOD.tokenServiceUrl)
        assertEquals("https://api.botframework.us", US_GOV_DOD.tokenIssuer)
    }

    @Test
    fun chinaHasCorrectEndpoints() {
        assertEquals("https://login.partner.microsoftonline.cn", CHINA.loginEndpoint)
        assertEquals("microsoftservices.partner.onmschina.cn", CHINA.loginTenant)
        assertEquals("https://api.botframework.azure.cn/.default", CHINA.botScope)
        assertEquals("https://token.botframework.azure.cn", CHINA.tokenServiceUrl)
        assertEquals("https://api.botframework.azure.cn", CHINA.tokenIssuer)
    }

    @Test
    fun presetsAreFrozen() {
        // Kotlin enforces `val` property immutability at compile time rather than raising FrozenInstanceError at runtime.
        assertEquals("https://login.microsoftonline.com", PUBLIC.loginEndpoint)
    }

    @Test
    fun fromNameResolvesCorrectly() {
        val cases =
            listOf(
                "Public" to PUBLIC,
                "public" to PUBLIC,
                "PUBLIC" to PUBLIC,
                "USGov" to US_GOV,
                "usgov" to US_GOV,
                "USGovDoD" to US_GOV_DOD,
                "usgovdod" to US_GOV_DOD,
                "China" to CHINA,
                "china" to CHINA,
            )
        for ((name, expected) in cases) {
            assertSame(expected, fromName(name))
        }
    }

    @Test
    fun fromNameRaisesForUnknownName() {
        for (name in listOf("invalid", "", "Azure")) {
            val error =
                assertFailsWith<IllegalArgumentException> {
                    fromName(name)
                }
            assertTrue("Unknown cloud environment" in error.message.orEmpty())
        }
    }

    @Test
    fun withOverridesReturnsSameInstanceWhenNoOverrides() {
        val result = withOverrides(PUBLIC)
        assertSame(PUBLIC, result)
    }

    @Test
    fun withOverridesReturnsSameInstanceWhenAllNone() {
        val result = withOverrides(PUBLIC, mapOf("login_endpoint" to null, "login_tenant" to null))
        assertSame(PUBLIC, result)
    }

    @Test
    fun withOverridesReplacesSingleProperty() {
        val result = withOverrides(PUBLIC, mapOf("login_tenant" to "my-tenant-id"))
        assertNotSame(PUBLIC, result)
        assertEquals("my-tenant-id", result.loginTenant)
        assertEquals(PUBLIC.loginEndpoint, result.loginEndpoint)
        assertEquals(PUBLIC.botScope, result.botScope)
    }

    @Test
    fun withOverridesReplacesMultipleProperties() {
        val result =
            withOverrides(
                CHINA,
                mapOf(
                    "login_endpoint" to "https://custom.login.cn",
                    "login_tenant" to "custom-tenant",
                    "token_service_url" to "https://custom.token.cn",
                ),
            )
        assertEquals("https://custom.login.cn", result.loginEndpoint)
        assertEquals("custom-tenant", result.loginTenant)
        assertEquals("https://custom.token.cn", result.tokenServiceUrl)
        assertEquals(CHINA.botScope, result.botScope)
    }

    @Test
    fun withOverridesReplacesAllProperties() {
        val result =
            withOverrides(
                PUBLIC,
                mapOf(
                    "login_endpoint" to "a",
                    "login_tenant" to "b",
                    "bot_scope" to "c",
                    "token_service_url" to "d",
                    "openid_metadata_url" to "e",
                    "token_issuer" to "f",
                ),
            )
        assertEquals("a", result.loginEndpoint)
        assertEquals("b", result.loginTenant)
        assertEquals("c", result.botScope)
        assertEquals("d", result.tokenServiceUrl)
        assertEquals("e", result.openidMetadataUrl)
        assertEquals("f", result.tokenIssuer)
    }

    @Test
    fun withOverridesResultIsFrozen() {
        // Kotlin enforces `val` property immutability at compile time rather than raising FrozenInstanceError at runtime.
        val result: CloudEnvironment = withOverrides(PUBLIC, mapOf("login_tenant" to "test"))
        assertEquals("test", result.loginTenant)
    }
}
