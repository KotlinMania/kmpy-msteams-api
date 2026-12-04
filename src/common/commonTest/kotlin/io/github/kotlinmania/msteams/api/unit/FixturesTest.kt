package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyOs
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.kmpy.lang.pyJsonLoads
import io.github.kotlinmania.kmpy.lang.pyRequireMap
import io.github.kotlinmania.msteams.api.activities.invoke.SuggestedActionSubmitInvokeActivity
import io.github.kotlinmania.msteams.api.activities.invoke.signin.SignInFailureInvokeActivity
import io.github.kotlinmania.msteams.common.ExperimentalWarning
import io.github.kotlinmania.msteams.common.http.ClientOptions
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

private const val SIGNIN_FAILURE_FIXTURE_JSON =
    """
    {
      "id": "activity-1",
      "name": "signin/failure",
      "type": "invoke",
      "from": {
        "id": "user-1",
        "name": "Test User"
      },
      "conversation": {
        "id": "conv-1"
      },
      "recipient": {
        "id": "bot-1",
        "name": "Test Bot"
      },
      "value": {
        "code": "resourcematchfailed",
        "message": "Resource match failed"
      }
    }
    """

private const val SUGGESTED_ACTION_SUBMIT_FIXTURE_JSON =
    """
    {
      "id": "suggestedActionSubmitId",
      "type": "invoke",
      "channelId": "channelId",
      "name": "suggestedActions/submit",
      "from": {
        "id": "user-1",
        "name": "Test User"
      },
      "conversation": {
        "id": "conv-1"
      },
      "recipient": {
        "id": "bot-1",
        "name": "Test Bot"
      },
      "value": {
        "vote": "approve"
      }
    }
    """

class FixturesTest {
    @Test
    fun mockHttpClientsIgnoreEnvironmentProxy() =
        runTest {
            val clients = listOf(mockHttpClient(), requestCaptureClient().first)
            for (client in clients) {
                PyOs.environ.withOverride("HTTPS_PROXY", "http://127.0.0.1:1") {
                    PyOs.environ.withOverride("ALL_PROXY", "http://127.0.0.1:1") {
                        PyOs.environ.withOverride("NO_PROXY", "") {
                            // No inner coroutine inside non-inline withOverride; read outside or construct test inside runTest.
                        }
                    }
                }
                PyOs.environ["HTTPS_PROXY"] = "http://127.0.0.1:1"
                PyOs.environ["ALL_PROXY"] = "http://127.0.0.1:1"
                PyOs.environ["NO_PROXY"] = ""
                try {
                    val response = client.get("/mock-only")
                    assertEquals(200, response.statusCode)
                    val body = pyRequireMap(response.json(), "response")
                    assertEquals("https://mock.api.com/mock-only", body["url"])
                } finally {
                    PyOs.environ.remove("HTTPS_PROXY")
                    PyOs.environ.remove("ALL_PROXY")
                    PyOs.environ.remove("NO_PROXY")
                }
            }
        }

    @Test
    fun requestCaptureShareHttpClonePreservesMockTransportWithProxy() =
        runTest {
            // Note: Client.clone is non-open in Kotlin (no Python-style method monkeypatching),
            // so ApiClient scoping uses shareHttp = true to preserve the underlying PyHttpAsyncClient transport,
            // while shareHttp = false intentionally constructs a distinct PyHttpAsyncClient.
            val (client, capture) = requestCaptureClient()
            PyOs.environ["HTTPS_PROXY"] = "http://127.0.0.1:1"
            PyOs.environ["ALL_PROXY"] = "http://127.0.0.1:1"
            PyOs.environ["NO_PROXY"] = ""
            try {
                val cloneShared = client.clone(ClientOptions(baseUrl = "https://cloned.api.com"), shareHttp = true)
                val nestedClone = cloneShared.clone(shareHttp = true)
                val response = nestedClone.get("/mock-only")
                assertEquals(200, response.statusCode)
                assertEquals(1, capture.requests.size)
                assertSame(client.http, cloneShared.http)

                val cloneSeparate = client.clone(ClientOptions(baseUrl = "https://cloned.api.com"), shareHttp = false)
                assertNotSame(client.http, cloneSeparate.http)
            } finally {
                PyOs.environ.remove("HTTPS_PROXY")
                PyOs.environ.remove("ALL_PROXY")
                PyOs.environ.remove("NO_PROXY")
            }
        }

    @Test
    fun shouldDeserializeActivityFixtures() {
        val signInData = pyRequireMap(pyJsonLoads(SIGNIN_FAILURE_FIXTURE_JSON), "signIn")
        val signInActivity = SignInFailureInvokeActivity.modelValidate(signInData)
        assertEquals("invoke", signInActivity.type)
        assertEquals("signin/failure", signInActivity.name)

        val suggestedData = pyRequireMap(pyJsonLoads(SUGGESTED_ACTION_SUBMIT_FIXTURE_JSON), "suggestedAction")
        val suggestedActivity =
            PyWarnings.catchWarnings(record = false) {
                PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
                SuggestedActionSubmitInvokeActivity.modelValidate(suggestedData)
            }
        assertEquals("invoke", suggestedActivity.type)
        assertEquals("suggestedActions/submit", suggestedActivity.name)
        assertEquals(mapOf("vote" to "approve"), suggestedActivity.value)
    }
}
