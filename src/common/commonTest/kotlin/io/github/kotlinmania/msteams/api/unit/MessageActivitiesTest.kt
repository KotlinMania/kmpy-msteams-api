// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_message_activities.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.message.MessageActivity
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import io.github.kotlinmania.msteams.api.activities.message.MessageDeleteActivity
import io.github.kotlinmania.msteams.api.activities.message.MessageDeleteChannelData
import io.github.kotlinmania.msteams.api.activities.message.MessageEventType
import io.github.kotlinmania.msteams.api.activities.message.MessageReactionActivityInput
import io.github.kotlinmania.msteams.api.activities.message.MessageUpdateActivity
import io.github.kotlinmania.msteams.api.activities.message.MessageUpdateChannelData
import io.github.kotlinmania.msteams.api.activities.utils.StripMentionsTextOptions
import io.github.kotlinmania.msteams.api.models.Account
import io.github.kotlinmania.msteams.api.models.ConversationAccount
import io.github.kotlinmania.msteams.api.models.attachment.Attachment
import io.github.kotlinmania.msteams.api.models.attachment.AttachmentLayout
import io.github.kotlinmania.msteams.api.models.channeldata.ChannelData
import io.github.kotlinmania.msteams.api.models.entity.CitationAppearance
import io.github.kotlinmania.msteams.api.models.entity.CitationEntity
import io.github.kotlinmania.msteams.api.models.entity.CitationIconName
import io.github.kotlinmania.msteams.api.models.entity.MentionEntity
import io.github.kotlinmania.msteams.api.models.entity.MessageEntity
import io.github.kotlinmania.msteams.api.models.entity.StreamInfoEntity
import io.github.kotlinmania.msteams.api.models.message.MessageReaction
import io.github.kotlinmania.msteams.api.models.message.MessageUser
import io.github.kotlinmania.msteams.cards.AdaptiveCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MessageActivitiesTest {
    private fun createMessageActivity(text: String = "Hello world!"): MessageActivityInput {
        val fromAccount = Account(id = "bot-123", name = "Test Bot")
        val recipient = Account(id = "user-456", name = "Test User")
        val conversation = ConversationAccount(id = "conv-789", conversationType = "personal")
        return MessageActivityInput(
            id = "msg-123",
            text = text,
            from = fromAccount,
            conversation = conversation,
            recipient = recipient,
        )
    }

    private fun createIncomingMessageActivity(
        text: String = "Hello world!",
        entities: List<io.github.kotlinmania.msteams.api.models.entity.Entity>? = null,
    ): MessageActivity {
        val fromAccount = Account(id = "bot-123", name = "Test Bot")
        val recipient = Account(id = "user-456", name = "Test User")
        val conversation = ConversationAccount(id = "conv-789", conversationType = "personal")
        return MessageActivity(
            id = "msg-123",
            text = text,
            entities = entities,
            from = fromAccount,
            conversation = conversation,
            recipient = recipient,
        )
    }

    private fun createMessageDeleteActivity(activityId: String = "delete-123"): MessageDeleteActivity =
        MessageDeleteActivity(
            id = activityId,
            channelData = MessageDeleteChannelData(),
            from = Account(id = "bot-123", name = "Test Bot"),
            conversation = ConversationAccount(id = "conv-789", conversationType = "personal"),
            recipient = Account(id = "user-456", name = "Test User"),
        )

    private fun createMessageUpdateActivity(
        activityId: String = "update-123",
        text: String = "Updated text",
        eventType: MessageEventType = "editMessage",
    ): MessageUpdateActivity =
        MessageUpdateActivity(
            id = activityId,
            text = text,
            channelData = MessageUpdateChannelData(eventType = eventType),
            from = Account(id = "bot-123", name = "Test Bot"),
            conversation = ConversationAccount(id = "conv-789", conversationType = "personal"),
            recipient = Account(id = "user-456", name = "Test User"),
        )

    @Suppress("DEPRECATION")
    private fun createMessageReactionActivity(activityId: String = "reaction-123"): MessageReactionActivityInput =
        MessageReactionActivityInput(
            id = activityId,
            from = Account(id = "bot-123", name = "Test Bot"),
            conversation = ConversationAccount(id = "conv-789", conversationType = "personal"),
            recipient = Account(id = "user-456", name = "Test User"),
        )

    private fun createMessageReaction(reactionType: String = "like"): MessageReaction =
        MessageReaction(
            type = reactionType,
            user = MessageUser(id = "user-123", displayName = "Test User"),
            createdDateTime = "2023-01-01T12:00:00Z",
        )

    @Test
    fun messageActivityCreationAndDefaults() {
        val activity = createMessageActivity("Test message")
        assertEquals("message", activity.type)
        assertEquals("Test message", activity.text)
        assertEquals("msg-123", activity.id)

        val incoming =
            MessageActivity(
                id = "msg-123",
                from = Account(id = "bot-123", name = "Test Bot"),
                conversation = ConversationAccount(id = "conv-789", conversationType = "personal"),
                recipient = Account(id = "user-456", name = "Test User"),
            )
        assertEquals("", incoming.text)
    }

    @Test
    fun addTextAndChaining() {
        val activity = createMessageActivity("Hello")
        val result = activity.addText(" world!")
        assertSame(activity, result)
        assertEquals("Hello world!", activity.text)

        val chained = createMessageActivity("Hello").addText(" beautiful").addText(" world!")
        assertEquals("Hello beautiful world!", chained.text)
    }

    @Test
    fun addAttachmentsSingleMultipleAndExisting() {
        val a1 = createMessageActivity()
        val att = Attachment(contentType = "text/plain", content = "test")
        assertSame(a1, a1.addAttachments(att))
        assertEquals(1, a1.attachments?.size)
        assertEquals(att, a1.attachments?.get(0))

        val a2 = createMessageActivity()
        val att1 = Attachment(contentType = "text/plain", content = "test1")
        val att2 = Attachment(contentType = "text/plain", content = "test2")
        assertSame(a2, a2.addAttachments(att1, att2))
        assertEquals(2, a2.attachments?.size)
        assertEquals(att1, a2.attachments?.get(0))
        assertEquals(att2, a2.attachments?.get(1))

        val a3 = createMessageActivity()
        val existing = Attachment(contentType = "existing", content = "existing")
        a3.attachments = listOf(existing)
        val newAtt = Attachment(contentType = "new", content = "new")
        a3.addAttachments(newAtt)
        assertEquals(2, a3.attachments?.size)
        assertEquals(existing, a3.attachments?.get(0))
        assertEquals(newAtt, a3.attachments?.get(1))
    }

    @Test
    fun addMentionVariantsAndAddCard() {
        val a1 = createMessageActivity("Hello ")
        val john = Account(id = "user-123", name = "John Doe")
        assertSame(a1, a1.addMention(john))
        assertEquals("Hello <at>John Doe</at>", a1.text)
        val m1 = assertIs<MentionEntity>(a1.entities?.get(0))
        assertEquals("user-123", m1.mentioned.id)
        assertEquals("<at>John Doe</at>", m1.text)

        val a2 = createMessageActivity("Hello ")
        a2.addMention(Account(id = "bot-456", name = "Test Bot"), text = "Custom Bot Name")
        assertEquals("Hello <at>Custom Bot Name</at>", a2.text)
        assertEquals("<at>Custom Bot Name</at>", assertIs<MentionEntity>(a2.entities?.get(0)).text)

        val a3 = createMessageActivity("Hello world")
        a3.addMention(Account(id = "user-789", name = "Jane Doe"), addText = false)
        assertEquals("Hello world", a3.text)
        assertEquals("user-789", assertIs<MentionEntity>(a3.entities?.get(0)).mentioned.id)

        val a4 = createMessageActivity()
        val card = AdaptiveCard()
        assertSame(a4, a4.addCard(card))
        assertEquals(1, a4.attachments?.size)
        assertEquals("application/vnd.microsoft.card.adaptive", a4.attachments?.get(0)?.contentType)
        assertEquals(card, a4.attachments?.get(0)?.content)
    }

    @Test
    fun stripMentionsTextAndMentionLookupOnInputAndIncoming() {
        val incoming =
            createIncomingMessageActivity(
                text = "Hello <at>Bot</at>! How are you?",
                entities = listOf(MentionEntity(mentioned = Account(id = "bot-123", name = "Bot"), text = "<at>Bot</at>")),
            )
        assertSame(incoming, incoming.stripMentionsText())
        assertEquals("Hello ! How are you?", incoming.text)

        val withOptions =
            createIncomingMessageActivity(
                text = "Hello <at>Bot</at>!",
                entities = listOf(MentionEntity(mentioned = Account(id = "bot-123", name = "Bot"), text = "<at>Bot</at>")),
            )
        withOptions.stripMentionsText(StripMentionsTextOptions(tagOnly = true))
        assertEquals("Hello Bot!", withOptions.text)

        val botRecipient = Account(id = "bot-123", name = "Bot")
        val act1 = createMessageActivity("Hello <at>Bot</at>!")
        act1.recipient = botRecipient
        act1.entities = listOf(MentionEntity(mentioned = botRecipient, text = "<at>Bot</at>"))
        assertTrue(act1.isRecipientMentioned())

        val act2 = createMessageActivity("Hello world!")
        act2.recipient = botRecipient
        act2.entities = listOf(MentionEntity(mentioned = Account(id = "user-456", name = "User"), text = "<at>User</at>"))
        assertFalse(act2.isRecipientMentioned())

        val noRecip = MessageActivityInput(text = "Hello <at>Bot</at>!")
        noRecip.entities = listOf(MentionEntity(mentioned = botRecipient, text = "<at>Bot</at>"))
        assertFalse(noRecip.isRecipientMentioned())
        // Note: Python test_is_recipient_mentioned_no_recipient_received mutates incoming recipient=None via type:ignore;
        // in Kotlin MessageActivity.recipient is statically non-nullable Account.

        val noEnt = createMessageActivity("Hello world!")
        assertFalse(noEnt.isRecipientMentioned())

        assertEquals("<at>Bot</at>", act1.getAccountMention("bot-123")?.text)
        assertNull(createMessageActivity("Hello world!").getAccountMention("nonexistent-id"))

        val recNoEntities = createIncomingMessageActivity("Hello <at>Test User</at>!")
        assertFalse(recNoEntities.isRecipientMentioned())
        val rec =
            createIncomingMessageActivity(
                text = "Hello <at>Test User</at>!",
                entities = listOf(MentionEntity(mentioned = Account(id = "user-456", name = "Test User"), text = "<at>Test User</at>")),
            )
        assertTrue(rec.isRecipientMentioned())
        assertNotNull(rec.getAccountMention("user-456"))
        assertNull(rec.getAccountMention("nonexistent-id"))

        val recOther =
            createIncomingMessageActivity(
                text = "Hello <at>Other</at>!",
                entities = listOf(MentionEntity(mentioned = Account(id = "other-999", name = "Other"), text = "<at>Other</at>")),
            )
        assertFalse(recOther.isRecipientMentioned())
    }

    @Test
    fun aiFeedbackCitationStreamAndExtendedMarkdown() {
        val aiAct = createMessageActivity().addAiGenerated()
        val msgEntity = assertIs<MessageEntity>(aiAct.entities?.get(0))
        assertEquals("AIGeneratedContent", msgEntity.additionalType?.get(0))

        val fbDefault = createMessageActivity().addFeedback()
        assertEquals("default", fbDefault.channelData?.feedbackLoop?.type)
        assertNull(fbDefault.channelData?.feedbackLoopEnabled)

        val fbCustom = createMessageActivity().addFeedback(mode = "custom")
        assertEquals("custom", fbCustom.channelData?.feedbackLoop?.type)
        assertNull(fbCustom.channelData?.feedbackLoopEnabled)

        val cit = createMessageActivity().addCitation(0, CitationAppearance(abstract = "test", name = "test"))
        val citEntity = assertIs<CitationEntity>(cit.entities?.get(0))
        assertEquals(1, citEntity.citation?.size)

        val citIcon =
            createMessageActivity().addCitation(
                0,
                CitationAppearance(abstract = "test", name = "test", icon = CitationIconName.GIF),
            )
        val citIconEntity = assertIs<CitationEntity>(citIcon.entities?.get(0))
        assertEquals(
            CitationIconName.GIF,
            citIconEntity.citation
                ?.get(0)
                ?.appearance
                ?.image
                ?.name,
        )

        val streamAct = createMessageActivity().apply { id = "stream-msg-123" }
        assertSame(streamAct, streamAct.addStreamFinal())
        val streamEnt = assertIs<StreamInfoEntity>(streamAct.entities?.get(0))
        assertEquals("stream-msg-123", streamEnt.streamId)
        assertEquals("final", streamEnt.streamType)

        val streamExisting =
            createMessageActivity().apply {
                id = "stream-msg-456"
                channelData = ChannelData(streamSequence = 3)
            }
        streamExisting.addStreamFinal()
        assertNull(streamExisting.channelData?.streamSequence)
        val dumpedStream = streamExisting.modelDump(byAlias = true, excludeNone = true)
        @Suppress("UNCHECKED_CAST")
        assertFalse("streamSequence" in (dumpedStream["channelData"] as Map<String, Any?>))
        @Suppress("UNCHECKED_CAST")
        assertFalse("streamSequence" in ((dumpedStream["entities"] as List<Map<String, Any?>>)[0]))

        val markdownText = "# Title\n| Col A | Col B |\n|-------|-------|\n| 1 | 2 |\n\n\$\$E = mc^2\$\$"
        val mdAct = createMessageActivity(markdownText)
        assertSame(mdAct, mdAct.withTextFormat("extendedmarkdown"))
        assertEquals("extendedmarkdown", mdAct.textFormat)
        val dumpedMd = mdAct.modelDump(byAlias = true, excludeNone = true)
        assertEquals("extendedmarkdown", dumpedMd["textFormat"])
        assertEquals(markdownText, dumpedMd["text"])
    }

    @Test
    fun complexBuildingAndRemovedInputExtras() {
        val complex = createMessageActivity("Meeting with ")
        complex
            .addMention(Account(id = "user-1", name = "Alice"))
            .addText(" and ")
            .addMention(Account(id = "user-2", name = "Bob"))
            .addText(" scheduled.")
            .addCard(AdaptiveCard())
        assertTrue(complex.text?.contains("Meeting with <at>Alice</at> and <at>Bob</at> scheduled.") == true)
        assertEquals(2, complex.entities?.size)
        assertEquals(1, complex.attachments?.size)

        val extras =
            mapOf<String, Any?>(
                "summary" to "Fallback text",
                "value" to mapOf("custom" to "data"),
                "deliveryMode" to "notification",
            )
        val withExtras = MessageActivityInput.modelValidate(mapOf("text" to "Hello") + extras)
        val dumped = withExtras.modelDump(byAlias = true, excludeNone = true)
        assertEquals("Fallback text", dumped["summary"])
        assertEquals(mapOf("custom" to "data"), dumped["value"])
        assertEquals("notification", dumped["deliveryMode"])
    }

    @Test
    fun messageDeleteAndUpdateActivities() {
        val del = createMessageDeleteActivity("delete-123")
        assertEquals("messageDelete", del.type)
        assertEquals("delete-123", del.id)
        assertEquals("softDeleteMessage", del.channelData.eventType)
        assertEquals("softDeleteMessage", MessageDeleteChannelData().eventType)

        val edit = createMessageUpdateActivity("update-123", "Updated message text", "editMessage")
        assertEquals("messageUpdate", edit.type)
        assertEquals("Updated message text", edit.text)
        assertEquals("editMessage", edit.channelData.eventType)

        val undelete = createMessageUpdateActivity("update-456", "Restored message", "undeleteMessage")
        assertEquals("messageUpdate", undelete.type)
        assertEquals("undeleteMessage", undelete.channelData.eventType)

        val noTextUpdate =
            MessageUpdateActivity(
                id = "update-no-text",
                channelData = MessageUpdateChannelData(eventType = "editMessage"),
                from = Account(id = "bot-123", name = "Test Bot"),
                conversation = ConversationAccount(id = "conv-789", conversationType = "personal"),
                recipient = Account(id = "user-456", name = "Test User"),
            )
        assertEquals("", noTextUpdate.text)

        val basePayload =
            mapOf<String, Any?>(
                "type" to "messageUpdate",
                "id" to "msg-123",
                "from" to mapOf("id" to "user-123", "name" to "Test User"),
                "conversation" to mapOf("id" to "conv-456", "conversationType" to "personal"),
                "recipient" to mapOf("id" to "bot-789", "name" to "Test Bot"),
                "channelData" to mapOf("eventType" to "editMessage"),
            )
        assertEquals("", MessageUpdateActivity.modelValidate(basePayload).text)

        val withAtts =
            MessageUpdateActivity.modelValidate(
                basePayload +
                    (
                        "attachments" to
                            listOf(
                                mapOf("contentType" to "text/html", "content" to "hey\n\n"),
                                mapOf("contentType" to "application/json", "content" to "{\"key\": \"value\"}"),
                            )
                    ) +
                    ("attachmentLayout" to "carousel"),
            )
        assertEquals(AttachmentLayout.CAROUSEL, withAtts.attachmentLayout)
        assertEquals(2, withAtts.attachments?.size)
        assertEquals("text/html", withAtts.attachments?.get(0)?.contentType)
        assertEquals("hey\n\n", withAtts.attachments?.get(0)?.content)
        assertEquals("application/json", withAtts.attachments?.get(1)?.contentType)

        val optionalFields =
            MessageUpdateActivity(
                id = "update-789",
                text = "Test message",
                channelData = MessageUpdateChannelData(eventType = "editMessage"),
                speak = "Spoken text",
                summary = "Message summary",
                expiration = "2026-01-01T00:00:00Z",
                value = mapOf("custom" to "data"),
                from = Account(id = "bot-123", name = "Test Bot"),
                conversation = ConversationAccount(id = "conv-789", conversationType = "personal"),
                recipient = Account(id = "user-456", name = "Test User"),
            )
        assertEquals("Spoken text", optionalFields.speak)
        assertEquals("Message summary", optionalFields.summary)
        assertEquals("2026-01-01T00:00:00Z", optionalFields.expiration)
        assertEquals(mapOf("custom" to "data"), optionalFields.value)
    }

    @Suppress("DEPRECATION")
    @Test
    fun messageReactionAddRemoveAndEdgeCases() {
        val act1 = createMessageReactionActivity("reaction-123")
        assertEquals("messageReaction", act1.type)
        assertEquals("reaction-123", act1.id)
        assertNull(act1.reactionsAdded)
        assertNull(act1.reactionsRemoved)

        val r1 = createMessageReaction("like")
        val r2 = createMessageReaction("heart")
        assertSame(act1, act1.addReaction(r1))
        act1.addReaction(r2)
        assertEquals(listOf(r1, r2), act1.reactionsAdded)

        val actEmpty = createMessageReactionActivity("reaction-202")
        val like = createMessageReaction("like")
        assertSame(actEmpty, actEmpty.removeReaction(like))
        assertEquals(listOf(like), actEmpty.reactionsRemoved)
        assertNull(actEmpty.reactionsAdded)

        val actMatch = createMessageReactionActivity("reaction-303")
        val user = MessageUser(id = "user-123", displayName = "Test User")
        val rx1 = MessageReaction(type = "like", user = user, createdDateTime = "2023-01-01T12:00:00Z")
        val rx2 = MessageReaction(type = "like", user = user, createdDateTime = "2023-01-01T13:00:00Z")
        actMatch.addReaction(rx1).removeReaction(rx2)
        assertEquals(0, actMatch.reactionsAdded?.size)
        assertEquals(listOf(rx2), actMatch.reactionsRemoved)

        val actDiffUser = createMessageReactionActivity("reaction-404")
        val u1 = MessageUser(id = "user-1", displayName = "User 1")
        val u2 = MessageUser(id = "user-2", displayName = "User 2")
        val likeU1 = MessageReaction(type = "like", user = u1)
        val likeU2 = MessageReaction(type = "like", user = u2)
        actDiffUser.addReaction(likeU1).removeReaction(likeU2)
        assertEquals(listOf(likeU1), actDiffUser.reactionsAdded)
        assertEquals(listOf(likeU2), actDiffUser.reactionsRemoved)

        val actDiffType = createMessageReactionActivity("reaction-505")
        val heartU1 = MessageReaction(type = "heart", user = u1)
        actDiffType.addReaction(likeU1).removeReaction(heartU1)
        assertEquals(listOf(likeU1), actDiffType.reactionsAdded)
        assertEquals(listOf(heartU1), actDiffType.reactionsRemoved)

        val actComplex = createMessageReactionActivity("reaction-606")
        actComplex.addReaction(likeU1).addReaction(likeU2).addReaction(heartU1)
        val likeU1Remove = MessageReaction(type = "like", user = u1)
        actComplex.removeReaction(likeU1Remove)
        assertEquals(2, actComplex.reactionsAdded?.size)
        assertTrue(likeU2 in actComplex.reactionsAdded.orEmpty())
        assertTrue(heartU1 in actComplex.reactionsAdded.orEmpty())
        assertFalse(likeU1 in actComplex.reactionsAdded.orEmpty())
        assertEquals(listOf(likeU1Remove), actComplex.reactionsRemoved)

        val actEdge = createMessageReactionActivity("reaction-707")
        val noUser = MessageReaction(type = "like")
        val withUser = MessageReaction(type = "like", user = user)
        actEdge.addReaction(noUser).removeReaction(withUser)
        assertEquals(listOf(noUser), actEdge.reactionsAdded)
        assertEquals(listOf(withUser), actEdge.reactionsRemoved)
    }

    @Suppress("DEPRECATION")
    @Test
    fun messageSerializationAllActivityTypesAndTargetedRecipient() {
        val act =
            MessageActivityInput(
                id = "msg-serialize",
                text = "Hello <at>Bot</at>!",
                from = Account(id = "bot-123", name = "Test Bot"),
                conversation = ConversationAccount(id = "conv-789", conversationType = "personal"),
                recipient = Account(id = "user-456", name = "Test User"),
            )
        act.addMention(Account(id = "bot-123", name = "Bot"), addText = false)
        val dumped = act.modelDump(byAlias = true, excludeNone = true)
        assertEquals("message", dumped["type"])
        assertEquals("Hello <at>Bot</at>!", dumped["text"])
        @Suppress("UNCHECKED_CAST")
        assertEquals(1, (dumped["entities"] as List<Any?>).size)

        val fromAcc = Account(id = "test-bot", name = "Bot")
        val recAcc = Account(id = "test-user", name = "User")
        val convAcc = ConversationAccount(id = "test-conv", conversationType = "personal")
        assertEquals(
            "message",
            MessageActivityInput(id = "1", text = "test", from = fromAcc, conversation = convAcc, recipient = recAcc).type,
        )
        assertEquals(
            "messageDelete",
            MessageDeleteActivity(
                id = "2",
                channelData = MessageDeleteChannelData(),
                from = fromAcc,
                conversation = convAcc,
                recipient = recAcc,
            ).type,
        )
        assertEquals(
            "messageUpdate",
            MessageUpdateActivity(
                id = "3",
                text = "test",
                channelData = MessageUpdateChannelData(eventType = "editMessage"),
                from = fromAcc,
                conversation = convAcc,
                recipient = recAcc,
            ).type,
        )
        assertEquals(
            "messageReaction",
            MessageReactionActivityInput(id = "4", from = fromAcc, conversation = convAcc, recipient = recAcc).type,
        )

        val user = Account(id = "user-123", name = "Test User")
        val untargeted = MessageActivityInput(text = "hello").withRecipient(user)
        assertNull(untargeted.recipient?.isTargeted)
        assertEquals("user-123", untargeted.recipient?.id)

        val targeted = MessageActivityInput(text = "hello").withRecipient(user, isTargeted = true).addText(" world")
        assertEquals("hello world", targeted.text)
        assertEquals(true, targeted.recipient?.isTargeted)
        val targetedDump = targeted.modelDump(byAlias = true, excludeNone = true)
        @Suppress("UNCHECKED_CAST")
        assertEquals(true, (targetedDump["recipient"] as Map<String, Any?>)["isTargeted"])
    }
}
