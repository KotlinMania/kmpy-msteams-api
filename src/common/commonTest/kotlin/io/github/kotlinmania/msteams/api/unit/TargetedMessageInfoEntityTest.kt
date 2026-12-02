// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_targeted_message_info_entity.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.msteams.api.models.entity.TargetedMessageInfoEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TargetedMessageInfoEntityTest {
    @Test
    fun targetedMessageInfoCreationAndRoundTripSerialization() {
        val entity = TargetedMessageInfoEntity(messageId = "target-msg-001")
        assertEquals("targetedMessageInfo", entity.type)
        assertEquals("target-msg-001", entity.messageId)

        val serialized = entity.modelDump(byAlias = true, excludeNone = true)
        assertEquals("targetedMessageInfo", serialized["type"])
        assertEquals("target-msg-001", serialized["messageId"])
        assertFalse("message_id" in serialized)

        val snakeSerialized = entity.modelDump(byAlias = false, excludeNone = true)
        assertTrue("message_id" in snakeSerialized)

        val deserialized =
            TargetedMessageInfoEntity.modelValidate(
                mapOf(
                    "type" to "targetedMessageInfo",
                    "messageId" to "target-msg-002",
                ),
            )
        assertEquals("targetedMessageInfo", deserialized.type)
        assertEquals("target-msg-002", deserialized.messageId)

        assertFailsWith<PyValidationException> {
            TargetedMessageInfoEntity.modelValidate(mapOf("type" to "targetedMessageInfo"))
        }
    }
}
