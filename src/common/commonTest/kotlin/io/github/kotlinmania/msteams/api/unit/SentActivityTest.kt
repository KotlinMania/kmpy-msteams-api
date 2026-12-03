// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_sent_activity.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.SentActivity
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SentActivityTest {
    @Test
    fun shouldMergeSentActivity() {
        val newActivityParams =
            MessageActivityInput(
                id = "updated-id",
                type = "message",
                text = "updated message",
                locale = "en-US",
                replyToId = "activity-3",
            )
        val mockSentActivity =
            SentActivity(
                id = "sent-1",
                activityParams = newActivityParams,
            )
        val oldParams = MessageActivityInput(text = "old message")

        val merged = SentActivity.merge(oldParams, mockSentActivity)

        assertEquals("sent-1", merged.id)
        val mergedParams = assertIs<MessageActivityInput>(merged.activityParams)
        assertEquals("updated-id", mergedParams.id)
        assertEquals("message", mergedParams.type)
        assertEquals("updated message", mergedParams.text)
        assertEquals("en-US", mergedParams.locale)
        assertEquals("activity-3", mergedParams.replyToId)
    }
}
