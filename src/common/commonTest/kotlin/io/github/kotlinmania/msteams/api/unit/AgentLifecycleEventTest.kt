// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_agent_lifecycle_event.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserDeletedActivity
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserDisabledActivity
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserEnabledActivity
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserIdentityCreatedActivity
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserIdentityUpdatedActivity
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserManagerUpdatedActivity
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserUndeletedActivity
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserWorkloadOnboardingUpdatedActivity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class AgentLifecycleEventTest {
    private val tenantId = "00000000-0000-0000-0000-000000000001"
    private val agenticUserId = "00000000-0000-0000-0000-000000000002"
    private val appId = "00000000-0000-0000-0000-000000000003"
    private val agenticAppInstanceId = "00000000-0000-0000-0000-000000000004"
    private val blueprintId = "00000000-0000-0000-0000-000000000005"

    private fun envelope(
        value: Map<String, Any?>,
        valueType: String,
    ): Map<String, Any?> =
        mapOf(
            "recipient" to
                mapOf(
                    "agenticUserId" to agenticUserId,
                    "agenticAppId" to appId,
                    "agenticAppBlueprintId" to blueprintId,
                    "callbackUri" to "https://example.test/api/messages",
                    "tenantId" to tenantId,
                    "role" to "agenticUser",
                    "id" to agenticUserId,
                ),
            "type" to "event",
            "id" to "activity-id",
            "timestamp" to "2026-06-29T00:00:00Z",
            "serviceUrl" to "https://smba.trafficmanager.net/amer/tenant/",
            "channelId" to "agents",
            "from" to mapOf("id" to "system", "name" to "System", "tenantId" to tenantId),
            "conversation" to mapOf("tenantId" to tenantId, "id" to "conversation-id", "topic" to null),
            "channelData" to mapOf("tenant" to mapOf("id" to tenantId), "productContext" to null),
            "valueType" to valueType,
            "value" to value,
            "name" to "agentLifecycle",
        )

    private fun commonFields(eventType: String): Map<String, Any?> =
        mapOf(
            "tenantId" to tenantId,
            "agenticUserId" to agenticUserId,
            "agenticAppInstanceId" to agenticAppInstanceId,
            "agentIdentityBlueprintId" to blueprintId,
            "eventType" to eventType,
        )

    @Test
    fun identityCreated() {
        val value =
            mapOf(
                "expirationDateTime" to "0001-01-01T00:00:00+00:00",
                "manager" to
                    mapOf(
                        "displayName" to null,
                        "userId" to "3c22b565-74f3-48b0-aa18-1dc03b8ec270",
                        "email" to "manager@example.test",
                    ),
            ) + commonFields("agenticUserIdentityCreated")
        val activity = AgenticUserIdentityCreatedActivity.modelValidate(envelope(value, "AgenticUserIdentityCreated"))

        assertEquals("agentLifecycle", activity.name)
        assertEquals("AgenticUserIdentityCreated", activity.valueType)
        assertEquals(agenticUserId, activity.value.agenticUserId)
        assertEquals(agenticAppInstanceId, activity.value.agenticAppInstanceId)
        assertEquals(blueprintId, activity.value.agentIdentityBlueprintId)
        assertNotNull(activity.value.manager)
        assertEquals("3c22b565-74f3-48b0-aa18-1dc03b8ec270", activity.value.manager.userId)
        assertEquals("manager@example.test", activity.value.manager.email)
    }

    @Test
    fun identityUpdated() {
        val cases =
            listOf(
                "Mail" to "newinstance4@teamssdk.onmicrosoft.com",
                "Alias" to "newinstance4",
                "UserPrincipalName" to "newinstance4@teamssdk.onmicrosoft.com",
            )
        for ((propertyName, propertyValue) in cases) {
            val value =
                mapOf(
                    "updatedProperty" to mapOf("propertyName" to propertyName, "propertyValue" to propertyValue),
                    "version" to 4,
                ) + commonFields("agenticUserIdentityUpdated")
            val activity = AgenticUserIdentityUpdatedActivity.modelValidate(envelope(value, "AgenticUserIdentityUpdated"))

            assertEquals(propertyName, activity.value.updatedProperty.propertyName)
            assertEquals(propertyValue, activity.value.updatedProperty.propertyValue)
            assertEquals(4, activity.value.version)
        }
    }

    @Test
    fun managerUpdated() {
        val value =
            mapOf(
                "manager" to mapOf("managerId" to "3c22b565-74f3-48b0-aa18-1dc03b8ec270"),
                "version" to 6,
            ) + commonFields("agenticUserManagerUpdated")
        val activity = AgenticUserManagerUpdatedActivity.modelValidate(envelope(value, "AgenticUserManagerUpdated"))

        assertNotNull(activity.value.manager)
        assertEquals("3c22b565-74f3-48b0-aa18-1dc03b8ec270", activity.value.manager.managerId)
        assertEquals(6, activity.value.version)
    }

    @Test
    fun enabledDisabledDeletedUndeletedAndOnboarding() {
        val enabled =
            AgenticUserEnabledActivity.modelValidate(
                envelope(commonFields("agenticUserEnabled") + ("version" to 6), "AgenticUserEnabled"),
            )
        assertEquals(6, enabled.value.version)

        val disabled =
            AgenticUserDisabledActivity.modelValidate(
                envelope(commonFields("agenticUserDisabled") + ("version" to 7), "AgenticUserDisabled"),
            )
        assertEquals(7, disabled.value.version)

        val deleted =
            AgenticUserDeletedActivity.modelValidate(
                envelope(
                    commonFields("agenticUserDeleted") +
                        mapOf("deletionReason" to "UserSoftDelete", "version" to 8),
                    "AgenticUserDeleted",
                ),
            )
        assertEquals("UserSoftDelete", deleted.value.deletionReason)

        val undeleted =
            AgenticUserUndeletedActivity.modelValidate(
                envelope(commonFields("agenticUserUndeleted") + ("version" to 9), "AgenticUserUndeleted"),
            )
        assertEquals(9, undeleted.value.version)

        val onboarded =
            AgenticUserWorkloadOnboardingUpdatedActivity.modelValidate(
                envelope(
                    commonFields("agenticUserWorkloadOnboardingUpdated") +
                        mapOf("workloadName" to "Teams", "workloadOnboardingState" to "succeeded"),
                    "AgenticUserWorkloadOnboardingUpdated",
                ),
            )
        assertEquals("Teams", onboarded.value.workloadName)
        assertEquals("succeeded", onboarded.value.workloadOnboardingState)
    }

    @Test
    fun roundTripSerializationUsesCamelCase() {
        val value =
            mapOf(
                "manager" to mapOf("managerId" to "3c22b565-74f3-48b0-aa18-1dc03b8ec270"),
                "version" to 6,
            ) + commonFields("agenticUserManagerUpdated")
        val activity = AgenticUserManagerUpdatedActivity.modelValidate(envelope(value, "AgenticUserManagerUpdated"))
        val dumped = activity.modelDump(byAlias = true, excludeNone = true)

        assertEquals("agentLifecycle", dumped["name"])
        assertEquals("AgenticUserManagerUpdated", dumped["valueType"])
        @Suppress("UNCHECKED_CAST")
        val dumpedValue = dumped["value"] as Map<String, Any?>
        assertEquals(agenticAppInstanceId, dumpedValue["agenticAppInstanceId"])
        assertEquals(blueprintId, dumpedValue["agentIdentityBlueprintId"])
        @Suppress("UNCHECKED_CAST")
        val dumpedManager = dumpedValue["manager"] as Map<String, Any?>
        assertEquals("3c22b565-74f3-48b0-aa18-1dc03b8ec270", dumpedManager["managerId"])
    }
}
