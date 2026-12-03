// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_message_reaction_activity.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.message.MessageReactionActivityInput
import io.github.kotlinmania.msteams.api.models.Account
import io.github.kotlinmania.msteams.api.models.message.MessageReaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@Suppress("DEPRECATION")
class MessageReactionActivityTest {
    private val mockAccount = Account(id = "acc-1", name = "Test Account")

    private fun mockReactionActivity(): MessageReactionActivityInput =
        MessageReactionActivityInput(
            id = "1",
            from = mockAccount,
            type = "messageReaction",
            timestamp = "2026-01-01T00:00:00Z",
            reactionsAdded = emptyList(),
            reactionsRemoved = emptyList(),
        )

    @Test
    fun shouldUpdateReactionActivity() {
        val activity = mockReactionActivity()
        val updated = activity.withRecipient(mockAccount).withServiceUrl("http://localhost") as MessageReactionActivityInput
        assertEquals(mockAccount.modelDump(), updated.recipient?.modelDump())
        assertEquals("http://localhost", updated.serviceUrl)
    }

    @Test
    fun shouldAddReaction() {
        val activity = mockReactionActivity()
        val reaction = MessageReaction(type = "like")
        activity.addReaction(reaction)
        assertNotNull(activity.reactionsAdded)
        assertEquals(1, activity.reactionsAdded?.size)
        assertEquals("like", activity.reactionsAdded?.get(0)?.type)
    }

    @Test
    fun shouldRemoveReaction() {
        val activity = mockReactionActivity()
        val reaction = MessageReaction(type = "like")
        activity.addReaction(reaction)
        activity.removeReaction(reaction)
        assertTrue(activity.reactionsAdded.isNullOrEmpty())
        assertNotNull(activity.reactionsRemoved)
        assertEquals(1, activity.reactionsRemoved?.size)
        assertEquals("like", activity.reactionsRemoved?.get(0)?.type)
    }
}
