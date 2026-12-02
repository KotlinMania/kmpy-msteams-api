// upstream-python: teams.py v2.2.1 packages/api/src/microsoft_teams/api/models/html_widget/call_tool_result.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.msteams.api.models.htmlwidget.HtmlWidgetCallToolResponse
import io.github.kotlinmania.msteams.api.models.htmlwidget.McpUiAudioContent
import io.github.kotlinmania.msteams.api.models.htmlwidget.McpUiCallToolResult
import io.github.kotlinmania.msteams.api.models.htmlwidget.McpUiImageContent
import io.github.kotlinmania.msteams.api.models.htmlwidget.McpUiResourceContent
import io.github.kotlinmania.msteams.api.models.htmlwidget.McpUiTextContent
import io.github.kotlinmania.msteams.api.models.htmlwidget.validateMcpUiCallToolResultContent
import io.github.kotlinmania.msteams.common.ExperimentalWarning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CallToolResultTest {
    @Test
    fun beforeValidatorsCoerceNullFieldsToDefaultsAndEmitExperimentalWarning() {
        PyWarnings.catchWarnings(record = true) { w ->
            PyWarnings.simplefilter("always")
            val parsed =
                McpUiCallToolResult.modelValidate(
                    mapOf(
                        "content" to null,
                        "structuredContent" to null,
                        "isError" to null,
                    ),
                )
            assertEquals(emptyList(), parsed.content)
            assertEquals(emptyMap<String, Any?>(), parsed.structuredContent)
            assertFalse(parsed.isError)
            assertEquals(1, w.size)
            assertIs<ExperimentalWarning>(w.single().warning)
            assertTrue("ExperimentalTeamsHtmlWidget" in w.single().message)
        }
    }

    @Test
    fun contentUnionDispatchesAllFourTypesAndRejectsUnknownTag() {
        PyWarnings.catchWarnings(record = true) {
            PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
            val result =
                McpUiCallToolResult.modelValidate(
                    mapOf(
                        "content" to
                            listOf(
                                mapOf("type" to "text", "text" to "hello"),
                                mapOf("type" to "image", "data" to "abc", "mimeType" to "image/png"),
                                mapOf("type" to "audio", "data" to "def", "mimeType" to "audio/wav"),
                                mapOf("type" to "resource", "resource" to mapOf("uri" to "ui://widget")),
                            ),
                        "structuredContent" to mapOf("count" to 2),
                        "isError" to true,
                    ),
                )
            assertEquals(4, result.content.size)
            assertIs<McpUiTextContent>(result.content[0])
            assertIs<McpUiImageContent>(result.content[1])
            assertIs<McpUiAudioContent>(result.content[2])
            assertIs<McpUiResourceContent>(result.content[3])
            assertTrue(result.isError)

            val response =
                HtmlWidgetCallToolResponse.modelValidate(
                    mapOf("callToolResult" to result.modelDump(byAlias = true, excludeNone = true)),
                )
            assertEquals("htmlwidget/calltoolresult", response.responseType)
            assertEquals(4, response.callToolResult.content.size)

            assertFailsWith<PyValidationException> {
                validateMcpUiCallToolResultContent(mapOf("type" to "video"))
            }
        }
    }
}
