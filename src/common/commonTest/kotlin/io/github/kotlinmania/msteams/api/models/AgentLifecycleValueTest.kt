package io.github.kotlinmania.msteams.api.models

import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserDeletedValue
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserIdentityCreatedValue
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserIdentityUpdatedValue
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserManagerUpdatedValue
import io.github.kotlinmania.msteams.api.activities.event.agentlifecycle.AgenticUserWorkloadOnboardingUpdatedValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// Ported from upstream-python: teams.py v2.2.1 packages/api/tests/unit/test_agent_lifecycle_event.py
// ActivityTypeAdapter envelope checks stay out of scope until AgentLifecycle Activity classes are ported.
class AgentLifecycleValueTest {
    private val tenantId = "00000000-0000-0000-0000-000000000001"
    private val agenticUserId = "00000000-0000-0000-0000-000000000002"
    private val agenticAppInstanceId = "00000000-0000-0000-0000-000000000004"
    private val blueprintId = "00000000-0000-0000-0000-000000000005"

    private fun commonFields(eventType: String): Map<String, Any?> =
        mapOf(
            "tenantId" to tenantId,
            "agenticUserId" to agenticUserId,
            "agenticAppInstanceId" to agenticAppInstanceId,
            "agentIdentityBlueprintId" to blueprintId,
            "eventType" to eventType,
        )

    @Test
    fun identityCreatedAndUpdatedValuesValidate() {
        val created =
            AgenticUserIdentityCreatedValue.modelValidate(
                commonFields("agenticUserIdentityCreated") +
                    mapOf(
                        "expirationDateTime" to "0001-01-01T00:00:00+00:00",
                        "manager" to
                            mapOf(
                                "displayName" to null,
                                "userId" to "3c22b565-74f3-48b0-aa18-1dc03b8ec270",
                                "email" to "manager@example.test",
                            ),
                    ),
            )
        assertEquals(agenticUserId, created.agenticUserId)
        assertEquals(agenticAppInstanceId, created.agenticAppInstanceId)
        assertEquals(blueprintId, created.agentIdentityBlueprintId)
        assertNotNull(created.manager)
        assertEquals("3c22b565-74f3-48b0-aa18-1dc03b8ec270", created.manager.userId)
        assertEquals("manager@example.test", created.manager.email)

        for ((propName, propVal) in listOf(
            "Mail" to "newinstance4@teamssdk.onmicrosoft.com",
            "Alias" to "newinstance4",
            "UserPrincipalName" to "newinstance4@teamssdk.onmicrosoft.com",
        )) {
            val updated =
                AgenticUserIdentityUpdatedValue.modelValidate(
                    commonFields("agenticUserIdentityUpdated") +
                        mapOf("updatedProperty" to mapOf("propertyName" to propName, "propertyValue" to propVal)),
                )
            assertEquals(propName, updated.updatedProperty.propertyName)
            assertEquals(propVal, updated.updatedProperty.propertyValue)
        }
    }

    @Test
    fun managerDeletedAndWorkloadOnboardingValuesValidate() {
        val mgrUpdated =
            AgenticUserManagerUpdatedValue.modelValidate(
                commonFields("agenticUserManagerUpdated") +
                    mapOf("manager" to mapOf("managerId" to "mgr-1")),
            )
        assertEquals("mgr-1", mgrUpdated.manager?.managerId)

        val deleted = AgenticUserDeletedValue.modelValidate(commonFields("agenticUserDeleted"))
        assertEquals("agenticUserDeleted", deleted.eventType)

        val onboarding =
            AgenticUserWorkloadOnboardingUpdatedValue.modelValidate(
                commonFields("agenticUserWorkloadOnboardingUpdated") +
                    mapOf("workloadName" to "Teams", "workloadOnboardingState" to "succeeded"),
            )
        assertEquals("Teams", onboarding.workloadName)
        assertEquals("succeeded", onboarding.workloadOnboardingState)
    }
}
