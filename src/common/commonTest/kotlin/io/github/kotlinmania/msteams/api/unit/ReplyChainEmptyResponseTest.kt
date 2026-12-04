package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpRequest
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.msteams.api.activities.TypingActivityInput
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.common.http.Client
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReplyChainEmptyResponseTest {
    @Test
    fun typingWithoutAnIdInTheResponseReturnsThePlaceholder() =
        runTest {
            val responses =
                listOf(
                    PyHttpResponse(statusCode = 202, content = ByteArray(0)),
                    PyHttpResponse(statusCode = 200, json = emptyMap<String, Any?>()),
                )
            for (queuedResponse in responses) {
                for (targeted in listOf(false, true)) {
                    val requests = mutableListOf<PyHttpRequest>()
                    val http =
                        PyHttpAsyncClient(
                            transport =
                                PyHttpMockTransport { req ->
                                    requests += req
                                    queuedResponse
                                },
                        )
                    val api = ApiClient("https://example.com", Client(http = http))
                    val activity = TypingActivityInput()

                    val result =
                        if (targeted) {
                            api.conversations.backingCreateTargetedReplyChainActivity("chat-1", "root-1", activity)
                        } else {
                            api.conversations.backingCreateReplyChainActivity("chat-1", "root-1", activity)
                        }

                    assertEquals("DO_NOT_USE_PLACEHOLDER_ID", result.id)
                    assertEquals(activity, result.activityParams)
                    assertEquals("/v3/conversations/chat-1/replyChains/root-1", requests[0].urlPath())
                }
            }
        }
}
