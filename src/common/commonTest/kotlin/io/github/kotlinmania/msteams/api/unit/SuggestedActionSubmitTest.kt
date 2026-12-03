// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_suggested_action_submit.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.msteams.api.activities.invoke.SuggestedActionSubmitInvokeActivity
import io.github.kotlinmania.msteams.api.models.Account
import io.github.kotlinmania.msteams.api.models.ConversationAccount
import io.github.kotlinmania.msteams.api.models.SuggestedActions
import io.github.kotlinmania.msteams.api.models.card.CardAction
import io.github.kotlinmania.msteams.api.models.card.CardActionType
import io.github.kotlinmania.msteams.common.ExperimentalWarning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SuggestedActionSubmitTest {
    private val fixturePayload: Map<String, Any?> =
        mapOf(
            "id" to "suggestedActionSubmitId",
            "type" to "invoke",
            "channelId" to "channelId",
            "name" to "suggestedActions/submit",
            "from" to mapOf("id" to "user-1", "name" to "Test User"),
            "conversation" to mapOf("id" to "conv-1"),
            "recipient" to mapOf("id" to "bot-1", "name" to "Test Bot"),
            "value" to mapOf("vote" to "approve"),
        )

    @Test
    fun deserializeDirectly() {
        PyWarnings.catchWarnings(record = true) {
            PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
            val activity = SuggestedActionSubmitInvokeActivity.modelValidate(fixturePayload)
            assertEquals("suggestedActionSubmitId", activity.id)
            assertEquals("channelId", activity.channelId)
            assertEquals("suggestedActions/submit", activity.name)
            assertEquals(mapOf("vote" to "approve"), activity.value)
        }
    }

    @Test
    fun outgoingMessageWithActionSubmitSuggestedAction() {
        val actions =
            listOf(
                CardAction(type = CardActionType.SUBMIT, title = "Approve", value = mapOf("vote" to "approve")),
                CardAction(type = CardActionType.SUBMIT, title = "Reject", value = mapOf("vote" to "reject")),
            )
        val suggestedActions = SuggestedActions(to = emptyList(), actions = actions)

        val data = suggestedActions.modelDump(byAlias = true)

        @Suppress("UNCHECKED_CAST")
        val dumpedActions = data["actions"] as List<Map<String, Any?>>
        assertEquals("Action.Submit", dumpedActions[0]["type"])
        assertEquals("Approve", dumpedActions[0]["title"])
        assertEquals(mapOf("vote" to "approve"), dumpedActions[0]["value"])
        assertEquals("Action.Submit", dumpedActions[1]["type"])
        assertEquals("Reject", dumpedActions[1]["title"])
        assertEquals(mapOf("vote" to "reject"), dumpedActions[1]["value"])
    }

    @Test
    fun experimentalWarningEmitted() {
        PyWarnings.catchWarnings(record = true) { w ->
            PyWarnings.simplefilter("always")
            SuggestedActionSubmitInvokeActivity(
                id = "test",
                from = Account(id = "u1", name = "U"),
                conversation = ConversationAccount(id = "c1"),
                recipient = Account(id = "b1", name = "B"),
                value = mapOf("vote" to "approve"),
            )

            assertEquals(1, w.size)
            assertIs<ExperimentalWarning>(w[0].warning)
            assertTrue("ExperimentalTeamsSuggestedAction" in w[0].message)
        }
    }
}
