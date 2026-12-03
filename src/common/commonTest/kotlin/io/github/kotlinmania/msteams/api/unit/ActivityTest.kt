// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_activity.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.conversation.ConversationUpdateActivity
import io.github.kotlinmania.msteams.api.activities.message.MessageActivity
import io.github.kotlinmania.msteams.api.models.Account
import io.github.kotlinmania.msteams.api.models.ActivityInput
import io.github.kotlinmania.msteams.api.models.ConversationAccount
import io.github.kotlinmania.msteams.api.models.channeldata.ChannelData
import io.github.kotlinmania.msteams.api.models.channeldata.ChannelInfo
import io.github.kotlinmania.msteams.api.models.channeldata.NotificationInfo
import io.github.kotlinmania.msteams.api.models.channeldata.TeamInfo
import io.github.kotlinmania.msteams.api.models.channeldata.TenantInfo
import io.github.kotlinmania.msteams.api.models.entity.MentionEntity
import io.github.kotlinmania.msteams.api.models.entity.UnknownEntity
import io.github.kotlinmania.msteams.api.models.meetings.MeetingInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class ConcreteTestActivity(
    id: String? = null,
    from: Account? = null,
    conversation: ConversationAccount? = null,
    recipient: Account? = null,
    override val type: String = "test",
) : ActivityInput(
        id = id,
        from = from,
        conversation = conversation,
        recipient = recipient,
        type = type,
    )

class ActivityTest {
    private val user = Account(id = "1", name = "test")
    private val bot = Account(id = "2", name = "test-bot")
    private val chat = ConversationAccount(id = "1", conversationType = "personal")

    private fun testActivity(): ConcreteTestActivity =
        ConcreteTestActivity(
            id = "1",
            from = user,
            conversation = chat,
            recipient = bot,
        )

    @Test
    fun shouldBuildWithFluentAccessors() {
        val activity =
            testActivity()
                .withLocale("en")
                .withRecipient(bot)
                .withServiceUrl("http://localhost")
                .withTimestamp("2026-01-01T00:00:00Z")
                .withLocalTimestamp("2026-01-01T00:00:00-08:00")

        assertEquals("1", activity.id)
        assertEquals("test", activity.type)
        assertEquals("en", activity.locale)
        assertEquals(user, activity.from)
        assertEquals(chat, activity.conversation)
        assertEquals(bot.modelDump(), activity.recipient?.modelDump())
        assertEquals("http://localhost", activity.serviceUrl)
        assertNotNull(activity.timestamp)
        assertNotNull(activity.localTimestamp)
    }

    @Test
    fun shouldHaveChannelDataAccessors() {
        val activity =
            testActivity()
                .withLocale("en")
                .withFrom(user)
                .withChannelData(
                    ChannelData(
                        tenant = TenantInfo(id = "tenant-id"),
                        channel = ChannelInfo(id = "channel-id"),
                        team = TeamInfo(id = "team-id"),
                        meeting = MeetingInfo(id = "meeting-id"),
                        notification = NotificationInfo(alert = true),
                    ),
                )

        assertEquals("1", activity.id)
        assertEquals("test", activity.type)
        assertEquals("en", activity.locale)
        assertEquals(user, activity.from)
        assertEquals(chat, activity.conversation)
        assertEquals(bot.modelDump(), activity.recipient?.modelDump())
        assertEquals("tenant-id", assertIs<TenantInfo>(activity.tenant).id)
        assertEquals("channel-id", activity.channel?.id)
        assertEquals("team-id", activity.team?.id)
        assertEquals("meeting-id", activity.meeting?.id)
        assertEquals(true, activity.notification?.alert)
    }

    @Test
    fun acceptsUnknownEntityTypes() {
        val payload =
            mapOf(
                "type" to "message",
                "id" to "msg-unknown-1",
                "from" to mapOf("id" to "user-123", "name" to "Test User"),
                "conversation" to mapOf("id" to "conv-456", "conversationType" to "personal"),
                "recipient" to mapOf("id" to "bot-789", "name" to "Test Bot"),
                "entities" to
                    listOf(
                        mapOf(
                            "type" to "ClientCapabilities",
                            "supportsListening" to true,
                            "supportsSplashScreen" to true,
                            "supportsTts" to true,
                        ),
                        mapOf(
                            "type" to "mention",
                            "mentioned" to mapOf("id" to "user-123", "name" to "Test User"),
                            "text" to "<at>Test User</at>",
                        ),
                    ),
            )

        val activity = MessageActivity.modelValidate(payload)

        assertNotNull(activity.entities)
        assertEquals(2, activity.entities?.size)
        val first = assertIs<UnknownEntity>(activity.entities?.get(0))
        assertEquals("ClientCapabilities", first.type)
        assertTrue(first.modelDump()["supportsListening"] == true)
        assertIs<MentionEntity>(activity.entities?.get(1))
    }

    @Test
    fun conversationUpdateWithoutChannelData() {
        val payload =
            mapOf(
                "type" to "conversationUpdate",
                "id" to "conv-update-1",
                "from" to mapOf("id" to "user-123", "name" to "Test User"),
                "conversation" to mapOf("id" to "conv-456", "conversationType" to "personal"),
                "recipient" to mapOf("id" to "bot-789", "name" to "Test Bot"),
            )

        val activity = ConversationUpdateActivity.modelValidate(payload)
        assertNull(activity.channelData)
    }

    @Test
    fun conversationUpdateChannelMemberAdded() {
        val payload =
            mapOf(
                "type" to "conversationUpdate",
                "id" to "conv-update-channel-member",
                "from" to mapOf("id" to "user-123", "name" to "Test User"),
                "conversation" to mapOf("id" to "conv-456", "conversationType" to "channel"),
                "recipient" to mapOf("id" to "bot-789", "name" to "Test Bot"),
                "channelData" to mapOf("eventType" to "channelMemberAdded"),
            )

        val activity = ConversationUpdateActivity.modelValidate(payload)
        assertNotNull(activity.channelData)
        assertEquals("channelMemberAdded", activity.channelData?.eventType)
    }

    @Test
    fun conversationUpdateUnknownEventType() {
        val payload =
            mapOf(
                "type" to "conversationUpdate",
                "id" to "conv-update-unknown-event",
                "from" to mapOf("id" to "user-123", "name" to "Test User"),
                "conversation" to mapOf("id" to "conv-456", "conversationType" to "channel"),
                "recipient" to mapOf("id" to "bot-789", "name" to "Test Bot"),
                "channelData" to mapOf("eventType" to "someFutureEventType"),
            )

        val activity = ConversationUpdateActivity.modelValidate(payload)
        assertNotNull(activity.channelData)
        assertEquals("someFutureEventType", activity.channelData?.eventType)
    }
}
