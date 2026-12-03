// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_quoted_replies_property.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.message.MessageActivity
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import io.github.kotlinmania.msteams.api.models.Account
import io.github.kotlinmania.msteams.api.models.ConversationAccount
import io.github.kotlinmania.msteams.api.models.entity.MentionEntity
import io.github.kotlinmania.msteams.api.models.entity.QuotedReplyData
import io.github.kotlinmania.msteams.api.models.entity.QuotedReplyEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class QuotedRepliesPropertyTest {
    private fun createMessageActivity(
        text: String = "Hello",
        entities: List<io.github.kotlinmania.msteams.api.models.entity.Entity>? = null,
    ): MessageActivity =
        MessageActivity(
            id = "msg-123",
            text = text,
            entities = entities,
            from = Account(id = "user-1", name = "User"),
            conversation = ConversationAccount(id = "conv-1", conversationType = "personal"),
            recipient = Account(id = "bot-1", name = "Bot"),
        )

    @Test
    fun getQuotedMessagesReturnsEmptyWhenNoEntities() {
        val activity = createMessageActivity()
        assertNull(activity.entities)
        assertEquals(emptyList(), activity.getQuotedMessages())
    }

    @Test
    fun getQuotedMessagesReturnsEmptyWhenNoQuotedReplyEntities() {
        val activity =
            createMessageActivity(
                entities =
                    listOf(
                        MentionEntity(mentioned = Account(id = "user-1", name = "User"), text = "<at>User</at>"),
                    ),
            )
        assertEquals(emptyList(), activity.getQuotedMessages())
    }

    @Test
    fun getQuotedMessagesReturnsMatchingEntities() {
        val quoted = QuotedReplyEntity(quotedReply = QuotedReplyData(messageId = "msg-456"))
        val activity =
            createMessageActivity(
                entities =
                    listOf(
                        MentionEntity(mentioned = Account(id = "user-1", name = "User"), text = "<at>User</at>"),
                        quoted,
                    ),
            )
        val result = activity.getQuotedMessages()
        assertEquals(1, result.size)
        assertSame(quoted, result[0])
        assertEquals("msg-456", result[0].quotedReply.messageId)
    }

    @Test
    fun getQuotedMessagesReturnsMultiple() {
        val q1 = QuotedReplyEntity(quotedReply = QuotedReplyData(messageId = "msg-1"))
        val q2 = QuotedReplyEntity(quotedReply = QuotedReplyData(messageId = "msg-2"))
        val activity = createMessageActivity(entities = listOf(q1, q2))
        val result = activity.getQuotedMessages()
        assertEquals(2, result.size)
        assertEquals("msg-1", result[0].quotedReply.messageId)
        assertEquals("msg-2", result[1].quotedReply.messageId)
    }

    @Test
    fun addQuoteAddsEntityAndPlaceholder() {
        val msg = MessageActivityInput().addQuote("msg-1")
        val entities = assertNotNull(msg.entities)
        assertEquals(1, entities.size)
        assertEquals("quotedReply", entities[0].type)
        val quoted = assertIs<QuotedReplyEntity>(entities[0])
        assertEquals("msg-1", quoted.quotedReply.messageId)
        assertEquals("<quoted messageId=\"msg-1\"/>", msg.text)
    }

    @Test
    fun addQuoteWithResponse() {
        val msg = MessageActivityInput().addQuote("msg-1", "my response")
        assertEquals("<quoted messageId=\"msg-1\"/> my response", msg.text)
    }

    @Test
    fun addQuoteMultiQuoteInterleaved() {
        val msg =
            MessageActivityInput()
                .addQuote("msg-1", "response to first")
                .addQuote("msg-2", "response to second")
        assertEquals(
            "<quoted messageId=\"msg-1\"/> response to first<quoted messageId=\"msg-2\"/> response to second",
            msg.text,
        )
        assertEquals(2, msg.entities?.size)
    }

    @Test
    fun addQuoteGrouped() {
        val msg = MessageActivityInput().addQuote("msg-1").addQuote("msg-2", "response to both")
        assertEquals("<quoted messageId=\"msg-1\"/><quoted messageId=\"msg-2\"/> response to both", msg.text)
    }

    @Test
    fun addQuoteChainableWithAddText() {
        val msg = MessageActivityInput().addQuote("msg-1").addText(" manual text")
        assertEquals("<quoted messageId=\"msg-1\"/> manual text", msg.text)
    }
}
