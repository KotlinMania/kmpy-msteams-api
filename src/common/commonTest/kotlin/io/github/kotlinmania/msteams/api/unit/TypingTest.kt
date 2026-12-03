// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_typing.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.TypingActivityInput
import io.github.kotlinmania.msteams.api.models.Account
import io.github.kotlinmania.msteams.api.models.ConversationAccount
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TypingTest {
    private val user = Account(id = "1", name = "test", role = "user")
    private val bot = Account(id = "2", name = "test-bot", role = "bot")
    private val chat = ConversationAccount(id = "1", conversationType = "personal")

    @Test
    fun shouldBuild() {
        val activity = TypingActivityInput(id = "1", from = user, conversation = chat, recipient = bot)
        assertEquals("typing", activity.type)
        assertNull(activity.text)
    }

    @Test
    fun shouldBuildWithText() {
        val activity =
            TypingActivityInput(id = "1", from = user, conversation = chat, recipient = bot)
                .withText("test")
                .addText("ing123")
        assertEquals("typing", activity.type)
        assertEquals("testing123", activity.text)
    }

    @Test
    fun shouldBuildWithTextFormat() {
        val activity =
            TypingActivityInput(id = "1", from = user, conversation = chat, recipient = bot)
                .withTextFormat("extendedmarkdown")
        assertEquals("typing", activity.type)
        assertEquals("extendedmarkdown", activity.textFormat)
    }

    @Test
    fun textFormatDefaultsToNone() {
        val activity = TypingActivityInput(id = "1", from = user, conversation = chat, recipient = bot)
        assertNull(activity.textFormat)
    }
}
