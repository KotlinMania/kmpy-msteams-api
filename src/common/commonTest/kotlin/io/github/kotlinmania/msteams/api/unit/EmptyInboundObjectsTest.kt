// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_empty_inbound_objects.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.message.MessageActivity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EmptyInboundObjectsTest {
    private fun activityPayload(vararg overrides: Pair<String, Any?>): Map<String, Any?> {
        val base =
            linkedMapOf<String, Any?>(
                "type" to "message",
                "id" to "activity-id",
                "text" to "hello",
                "channelId" to "msteams",
                "serviceUrl" to "https://smba.trafficmanager.net/emea/tenant/",
                "from" to mapOf("id" to "user-id"),
                "conversation" to mapOf("id" to "conversation-id"),
                "recipient" to mapOf("id" to "bot-id"),
            )
        for ((k, v) in overrides) {
            base[k] = v
        }
        return base
    }

    @Test
    fun activityParsesWhenNestedObjectIsEmpty() {
        val cases =
            listOf(
                "channelData" to mapOf("app" to emptyMap<String, Any?>()),
                "channelData" to mapOf("channel" to emptyMap<String, Any?>()),
                "channelData" to mapOf("chat" to emptyMap<String, Any?>()),
                "channelData" to mapOf("chat" to mapOf("encrypted" to emptyMap<String, Any?>())),
                "channelData" to mapOf("replyChain" to emptyMap<String, Any?>()),
                "channelData" to mapOf("team" to emptyMap<String, Any?>()),
                "channelData" to mapOf("tenant" to emptyMap<String, Any?>()),
                "channelData" to mapOf("settings" to emptyMap<String, Any?>()),
                "channelData" to mapOf("source" to emptyMap<String, Any?>()),
                "attachments" to listOf(emptyMap<String, Any?>()),
                "entities" to listOf(emptyMap<String, Any?>()),
            )
        for (override in cases) {
            val parsed = MessageActivity.modelValidate(activityPayload(override))
            assertNotNull(parsed)
        }
    }

    @Test
    fun activityParsesUnrecognizedEntityType() {
        val activity =
            MessageActivity.modelValidate(
                activityPayload("entities" to listOf(mapOf("type" to "someFutureEntity"))),
            )
        assertNotNull(activity.entities)
        assertEquals("someFutureEntity", activity.entities?.get(0)?.type)
    }

    @Test
    fun populatedChannelDataIsPreserved() {
        val activity =
            MessageActivity.modelValidate(
                activityPayload(
                    "channelData" to
                        mapOf(
                            "app" to mapOf("id" to "app-id", "version" to "1.2.3"),
                            "channel" to mapOf("id" to "channel-id"),
                            "team" to mapOf("id" to "team-id"),
                            "tenant" to mapOf("id" to "tenant-id"),
                            "settings" to mapOf("selectedChannel" to mapOf("id" to "selected-channel-id")),
                        ),
                ),
            )

        val channelData = activity.channelData
        assertNotNull(channelData)
        assertEquals("app-id", channelData.app?.id)
        assertEquals("1.2.3", channelData.app?.version)
        assertEquals("channel-id", channelData.channel?.id)
        assertEquals("team-id", channelData.team?.id)
        assertEquals("tenant-id", channelData.tenant?.id)
        assertEquals("selected-channel-id", channelData.settings?.selectedChannel?.id)
    }

    @Test
    fun absentChannelDataStillParses() {
        assertNull(MessageActivity.modelValidate(activityPayload()).channelData)
    }
}
