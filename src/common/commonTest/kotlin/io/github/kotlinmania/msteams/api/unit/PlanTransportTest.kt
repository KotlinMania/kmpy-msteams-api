package io.github.kotlinmania.msteams.api.unit

import io.github.kotlinmania.kmpy.lang.PyHttpAsyncClient
import io.github.kotlinmania.kmpy.lang.PyHttpMockTransport
import io.github.kotlinmania.kmpy.lang.PyHttpRequest
import io.github.kotlinmania.kmpy.lang.PyHttpResponse
import io.github.kotlinmania.kmpy.lang.PyHttpStatusError
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.kmpy.lang.pyJsonDumps
import io.github.kotlinmania.kmpy.lang.pyJsonLoads
import io.github.kotlinmania.msteams.api.activities.TypingActivityInput
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import io.github.kotlinmania.msteams.api.clients.ApiClient
import io.github.kotlinmania.msteams.api.models.entity.PlanInfoEntity
import io.github.kotlinmania.msteams.api.models.entity.Step
import io.github.kotlinmania.msteams.common.ExperimentalWarning
import io.github.kotlinmania.msteams.common.http.Client
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlanTransportTest {
    private data class PlanTransportHarness(
        val api: ApiClient,
        val requests: MutableList<PyHttpRequest>,
        val responses: MutableList<PyHttpResponse>,
    )

    private fun createTransport(): PlanTransportHarness {
        val requests = mutableListOf<PyHttpRequest>()
        val responses = mutableListOf<PyHttpResponse>()
        val http =
            PyHttpAsyncClient(
                transport =
                    PyHttpMockTransport { req ->
                        requests += req
                        if (responses.isNotEmpty()) responses.removeAt(0) else PyHttpResponse(statusCode = 202, content = ByteArray(0))
                    },
            )
        val api = ApiClient("https://example.com", Client(http = http))
        return PlanTransportHarness(api = api, requests = requests, responses = responses)
    }

    @Test
    fun emptyControlAckReturnsPlaceholder() =
        runTest {
            for (operation in listOf("start", "continue", "stop", "error")) {
                for (method in listOf("create", "reply")) {
                    val (api, requests, _) = createTransport()
                    val steps =
                        if (operation == "start" || operation == "continue") {
                            listOf(Step(id = "lookup", title = "Lookup", status = "active", version = 1))
                        } else {
                            null
                        }
                    val activity =
                        PyWarnings.catchWarnings(record = false) {
                            PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
                            TypingActivityInput(
                                replyToId = "prompt",
                                entities = listOf(PlanInfoEntity(planType = operation, steps = steps)),
                            )
                        }
                    val client = api.conversations.activitiesClient
                    val result =
                        if (method == "reply") {
                            client.reply("conversation", "prompt", activity)
                        } else {
                            client.create("conversation", activity)
                        }

                    assertEquals("DO_NOT_USE_PLACEHOLDER_ID", result.id)
                    assertEquals(activity, result.activityParams)
                    assertEquals(1, requests.size)
                    assertEquals("POST", requests[0].method)
                    assertEquals("/v3/conversations/conversation/activities", requests[0].urlPath())
                    assertEquals(
                        pyJsonLoads(pyJsonDumps(activity.modelDump(byAlias = true, excludeNone = true))),
                        requests[0].jsonBody(),
                    )
                }
            }
        }

    @Test
    fun completeReturnsMessageId() =
        runTest {
            for (method in listOf("create", "reply")) {
                val (api, requests, responses) = createTransport()
                responses += PyHttpResponse(statusCode = 201, json = mapOf("id" to "answer-id"))
                val activity =
                    PyWarnings.catchWarnings(record = false) {
                        PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
                        MessageActivityInput(
                            text = "Answer",
                            replyToId = "prompt",
                            entities = listOf(PlanInfoEntity(planType = "complete")),
                        )
                    }
                val client = api.conversations.activitiesClient
                val result =
                    if (method == "reply") {
                        client.reply("conversation", "prompt", activity)
                    } else {
                        client.create("conversation", activity)
                    }

                assertEquals("answer-id", result.id)
                assertEquals(activity, result.activityParams)
                assertEquals(1, requests.size)
                assertEquals("POST", requests[0].method)
                assertEquals(activity.modelDump(byAlias = true, excludeNone = true), requests[0].jsonBody())
            }
        }

    @Test
    fun controlDoesNotExposeResponseActivityId() =
        runTest {
            for (method in listOf("create", "reply")) {
                val (api, _, responses) = createTransport()
                responses += PyHttpResponse(statusCode = 201, json = mapOf("id" to "not-a-message"))
                val activity =
                    PyWarnings.catchWarnings(record = false) {
                        PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
                        TypingActivityInput(
                            replyToId = "prompt",
                            entities = listOf(PlanInfoEntity(planType = "stop")),
                        )
                    }
                val client = api.conversations.activitiesClient
                val result =
                    if (method == "reply") {
                        client.reply("conversation", "prompt", activity)
                    } else {
                        client.create("conversation", activity)
                    }

                assertEquals("DO_NOT_USE_PLACEHOLDER_ID", result.id)
            }
        }

    @Test
    fun serviceErrorIsPropagated() =
        runTest {
            val (api, requests, responses) = createTransport()
            val errorBody = mapOf("error" to mapOf("code" to "PlanConflict", "message" to "Stopped"))
            responses += PyHttpResponse(statusCode = 409, json = errorBody)
            val activity =
                PyWarnings.catchWarnings(record = false) {
                    PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
                    TypingActivityInput(
                        replyToId = "prompt",
                        entities = listOf(PlanInfoEntity(planType = "stop")),
                    )
                }

            val error =
                assertFailsWith<PyHttpStatusError> {
                    api.conversations.createActivity("conversation", activity)
                }

            assertEquals(409, error.response.statusCode)
            assertEquals(errorBody, error.response.json())
            assertEquals(1, requests.size)
        }

    @Test
    fun replySuppliesPromptWithoutMutatingInput() =
        runTest {
            for (originalPrompt in listOf(null, "original")) {
                val (api, requests, _) = createTransport()
                val activity =
                    PyWarnings.catchWarnings(record = false) {
                        PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
                        TypingActivityInput(
                            replyToId = originalPrompt,
                            entities = listOf(PlanInfoEntity(planType = "stop")),
                        )
                    }

                val result = api.conversations.replyToActivity("conversation", "prompt", activity)

                assertEquals("DO_NOT_USE_PLACEHOLDER_ID", result.id)
                assertEquals(activity, result.activityParams)
                assertEquals(1, requests.size)
                assertEquals("prompt", requests[0].jsonBody()["replyToId"])
                assertEquals(originalPrompt, activity.replyToId)
            }
        }
}
