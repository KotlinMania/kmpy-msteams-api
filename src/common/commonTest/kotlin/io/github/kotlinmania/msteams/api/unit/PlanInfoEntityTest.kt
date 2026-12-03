// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_plan_models.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.msteams.api.activities.TypingActivityInput
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import io.github.kotlinmania.msteams.api.models.entity.CitationIconName
import io.github.kotlinmania.msteams.api.models.entity.PlanInfoEntity
import io.github.kotlinmania.msteams.api.models.entity.Step
import io.github.kotlinmania.msteams.api.models.entity.StepSource
import io.github.kotlinmania.msteams.common.ExperimentalWarning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PlanInfoEntityTest {
    @Test
    fun experimentalClassesEmitExperimentalTeamsPlanWarning() {
        PyWarnings.catchWarnings(record = true) { w ->
            PyWarnings.simplefilter("always")
            val source = StepSource(title = "Spec", url = "https://example.com/spec", icon = CitationIconName.PDF)
            val step = Step(id = "step-1", version = 1, title = "Draft plan", status = "active", sources = listOf(source))
            val entity = PlanInfoEntity(planType = "start", steps = listOf(step))

            assertEquals(3, w.size)
            assertIs<ExperimentalWarning>(w[0].warning)
            assertTrue("ExperimentalTeamsPlan" in w[0].message)
            assertEquals("planInfo", entity.type)
            assertEquals("start", entity.planType)
        }
    }

    @Test
    fun roundTripDumpAndValidatePreservesCamelCaseAliases() {
        PyWarnings.catchWarnings(record = true) {
            PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
            val entity =
                PlanInfoEntity(
                    planType = "continue",
                    steps =
                        listOf(
                            Step(
                                id = "s1",
                                version = 2,
                                title = "Review",
                                status = "completed",
                                description = "Done",
                                sources = listOf(StepSource(title = "Doc", url = "https://example.com")),
                            ),
                        ),
                )
            val dumped = entity.modelDump(byAlias = true, excludeNone = true)
            assertEquals("planInfo", dumped["type"])
            assertEquals("continue", dumped["planType"])

            val parsed = PlanInfoEntity.modelValidate(dumped)
            assertEquals("continue", parsed.planType)
            assertEquals(1, parsed.steps?.size)
            assertEquals("completed", parsed.steps?.single()?.status)
            assertEquals(2, parsed.steps?.single()?.version)
        }
    }

    @Test
    fun invalidPlanTypeAndStepStatusLiteralsFailValidation() {
        PyWarnings.catchWarnings(record = true) {
            PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
            assertFailsWith<PyValidationException> {
                PlanInfoEntity.modelValidate(mapOf("planType" to "invalid_op"))
            }
            assertFailsWith<PyValidationException> {
                Step.modelValidate(
                    mapOf(
                        "id" to "s1",
                        "version" to 1,
                        "title" to "Step",
                        "status" to "paused",
                    ),
                )
            }
        }
    }

    @Test
    fun activitiesParseTypedPlanEntityAndSerializeAliases() {
        PyWarnings.catchWarnings(record = true) {
            PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")
            for (planTypeKey in listOf("plan_type", "planType")) {
                val data =
                    mapOf(
                        "entities" to
                            listOf(
                                mapOf(
                                    "type" to "planInfo",
                                    planTypeKey to "continue",
                                    "steps" to emptyList<Any?>(),
                                ),
                            ),
                    )
                val typing = TypingActivityInput.modelValidate(data)
                assertIs<PlanInfoEntity>(typing.entities?.get(0))
                assertEquals(
                    listOf(mapOf("type" to "planInfo", "planType" to "continue", "steps" to emptyList<Any?>())),
                    typing.modelDump(byAlias = true, excludeNone = true)["entities"],
                )

                val message = MessageActivityInput.modelValidate(data)
                assertIs<PlanInfoEntity>(message.entities?.get(0))
                assertEquals(
                    listOf(mapOf("type" to "planInfo", "planType" to "continue", "steps" to emptyList<Any?>())),
                    message.modelDump(byAlias = true, excludeNone = true)["entities"],
                )
            }

            assertFailsWith<PyValidationException> {
                TypingActivityInput.modelValidate(
                    mapOf("entities" to listOf(mapOf("type" to "planInfo", "planType" to "unknown"))),
                )
            }
        }
    }
}
