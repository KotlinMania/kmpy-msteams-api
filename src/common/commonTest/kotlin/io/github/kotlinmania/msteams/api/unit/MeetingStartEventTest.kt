// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_meeting_start_event.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.event.MeetingStartEventActivity
import io.github.kotlinmania.msteams.api.activities.event.MeetingStartEventValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeetingStartEventTest {
    @Test
    fun deserializationFromAliasedFields() {
        val data =
            mapOf(
                "Id" to "meeting-123-base64",
                "MeetingType" to "Scheduled",
                "JoinUrl" to "https://teams.microsoft.com/join/meeting-123",
                "Title" to "Sprint Planning Meeting",
                "StartTime" to "2024-01-15T14:30:00Z",
            )

        val eventValue = MeetingStartEventValue.modelValidate(data)

        assertEquals("meeting-123-base64", eventValue.id)
        assertEquals("Scheduled", eventValue.meetingType)
        assertEquals("https://teams.microsoft.com/join/meeting-123", eventValue.joinUrl)
        assertEquals("Sprint Planning Meeting", eventValue.title)
        assertEquals("2024-01-15T14:30:00Z", eventValue.startTime)
    }

    @Test
    fun deserializationWithNullJoinUrl() {
        val payload =
            mapOf(
                "type" to "event",
                "name" to "application/vnd.microsoft.meetingStart",
                "id" to "activity-id",
                "channelId" to "msteams",
                "serviceUrl" to "https://smba.trafficmanager.net/amer/",
                "from" to mapOf("id" to "user-id"),
                "conversation" to mapOf("id" to "19:meeting-thread@thread.tacv2", "conversationType" to "channel"),
                "recipient" to mapOf("id" to "bot-id"),
                "value" to
                    mapOf(
                        "MeetingType" to "",
                        "Title" to "Meeting in \"General\" ",
                        "Id" to "meeting-123-base64",
                        "JoinUrl" to null,
                        "StartTime" to "2026-09-17T17:40:13.081877Z",
                    ),
            )

        val activity = MeetingStartEventActivity.modelValidate(payload)

        assertNull(activity.value.joinUrl)
        assertEquals("Meeting in \"General\" ", activity.value.title)
    }
}
