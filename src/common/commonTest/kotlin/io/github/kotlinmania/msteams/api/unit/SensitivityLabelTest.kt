// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_sensitivity_label.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput
import io.github.kotlinmania.msteams.api.models.entity.CitationAppearance
import io.github.kotlinmania.msteams.api.models.entity.CitationUsageInfo
import io.github.kotlinmania.msteams.api.models.entity.SensitiveUsage
import io.github.kotlinmania.msteams.api.models.entity.SensitivityUsageInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SensitivityLabelTest {
    @Suppress("UNCHECKED_CAST")
    private fun entities(activity: MessageActivityInput): List<Map<String, Any?>> =
        activity.modelDump(byAlias = true, excludeNone = true)["entities"] as List<Map<String, Any?>>

    private fun rootEntities(activity: MessageActivityInput): List<Map<String, Any?>> =
        entities(activity).filter {
            it["type"] == "https://schema.org/Message" && it["@type"] == "Message"
        }

    @Test
    fun setsUsageInfoOnRootMessageEntity() {
        val activity = MessageActivityInput(text = "hi").addSensitivityLabel(SensitivityUsageInfo(atId = "label-id"))

        assertEquals(
            listOf(
                mapOf<String, Any?>(
                    "type" to "https://schema.org/Message",
                    "@type" to "Message",
                    "@context" to "https://schema.org",
                    "@id" to "",
                    "usageInfo" to mapOf("@type" to "CreativeWork", "@id" to "label-id"),
                ),
            ),
            entities(activity),
        )
    }

    @Test
    fun includesOptionalNameAndDescription() {
        val activity =
            MessageActivityInput(text = "hi").addSensitivityLabel(
                SensitivityUsageInfo(atId = "label-id", name = "Confidential", description = "Internal only"),
            )

        assertEquals(
            mapOf<String, Any?>(
                "@type" to "CreativeWork",
                "@id" to "label-id",
                "name" to "Confidential",
                "description" to "Internal only",
            ),
            rootEntities(activity)[0]["usageInfo"],
        )
    }

    @Test
    fun preservesPosition() {
        val activity =
            MessageActivityInput(text = "hi").addSensitivityLabel(
                SensitivityUsageInfo(atId = "label-id", position = 2),
            )

        assertEquals(
            mapOf<String, Any?>("@type" to "CreativeWork", "@id" to "label-id", "position" to 2),
            rootEntities(activity)[0]["usageInfo"],
        )
    }

    @Test
    fun copiesLabel() {
        val label = SensitivityUsageInfo(atId = "label-id", name = "Confidential")
        val activity = MessageActivityInput(text = "hi").addSensitivityLabel(label)

        // Note: Python test mutates label.name = "Changed"; in Kotlin SensitivityUsageInfo.name is immutable val.
        @Suppress("UNCHECKED_CAST")
        val usageInfo = rootEntities(activity)[0]["usageInfo"] as Map<String, Any?>
        assertEquals("Confidential", usageInfo["name"])
    }

    @Test
    fun passesThroughCustomType() {
        val activity =
            MessageActivityInput(text = "hi").addSensitivityLabel(
                SensitivityUsageInfo(atType = "CustomType", atId = "label-id"),
            )

        assertEquals(
            mapOf<String, Any?>("@type" to "CustomType", "@id" to "label-id"),
            rootEntities(activity)[0]["usageInfo"],
        )
    }

    @Test
    fun secondCallReplacesFirst() {
        val activity =
            MessageActivityInput(text = "hi")
                .addSensitivityLabel(SensitivityUsageInfo(atId = "first", name = "First"))
                .addSensitivityLabel(SensitivityUsageInfo(atId = "second"))

        val roots = rootEntities(activity)
        assertEquals(1, roots.size)
        assertEquals(
            mapOf<String, Any?>("@type" to "CreativeWork", "@id" to "second"),
            roots[0]["usageInfo"],
        )
    }

    @Test
    fun combinedWithAiAndCitationKeepsSingleRootEntity() {
        val orders =
            listOf(
                listOf("label", "ai", "citation"),
                listOf("label", "citation", "ai"),
                listOf("ai", "label", "citation"),
                listOf("ai", "citation", "label"),
                listOf("citation", "label", "ai"),
                listOf("citation", "ai", "label"),
            )
        for (order in orders) {
            val activity = MessageActivityInput(text = "hi")
            for (step in order) {
                when (step) {
                    "label" -> activity.addSensitivityLabel(SensitivityUsageInfo(atId = "label-id"))
                    "ai" -> activity.addAiGenerated()
                    "citation" -> activity.addCitation(1, CitationAppearance(name = "doc", abstract = "abstract"))
                }
            }
            val ents = entities(activity)
            val roots = rootEntities(activity)
            assertEquals(1, ents.size)
            assertEquals(1, roots.size)
            assertEquals(mapOf<String, Any?>("@type" to "CreativeWork", "@id" to "label-id"), roots[0]["usageInfo"])
            assertEquals(listOf("AIGeneratedContent"), roots[0]["additionalType"])
            @Suppress("UNCHECKED_CAST")
            val citations = roots[0]["citation"] as List<Any?>
            assertEquals(1, citations.size)
        }
    }

    @Test
    fun roundTripsThroughDeserialization() {
        val activity =
            MessageActivityInput(text = "hi")
                .addAiGenerated()
                .addCitation(1, CitationAppearance(name = "doc", abstract = "abstract"))
                .addSensitivityLabel(SensitivityUsageInfo(atId = "label-id"))
        val payload = activity.modelDump(byAlias = true, excludeNone = true)

        val parsed = MessageActivityInput.modelValidate(payload)
        assertEquals(payload["entities"], parsed.modelDump(byAlias = true, excludeNone = true)["entities"])
    }

    @Test
    fun citationUsageInfoTests() {
        val activityWithIdOnly =
            MessageActivityInput(text = "hi").addCitation(
                1,
                CitationAppearance(name = "doc", abstract = "abstract", usageInfo = SensitivityUsageInfo(atId = "label-id")),
            )

        @Suppress("UNCHECKED_CAST")
        val c1 = (rootEntities(activityWithIdOnly)[0]["citation"] as List<Map<String, Any?>>)[0]

        @Suppress("UNCHECKED_CAST")
        val a1 = c1["appearance"] as Map<String, Any?>
        assertEquals(mapOf<String, Any?>("@type" to "CreativeWork", "@id" to "label-id"), a1["usageInfo"])

        val activityCustom =
            MessageActivityInput(text = "hi").addCitation(
                1,
                CitationAppearance(
                    name = "doc",
                    abstract = "abstract",
                    usageInfo = SensitivityUsageInfo(atType = "CustomType", atId = "label-id"),
                ),
            )

        @Suppress("UNCHECKED_CAST")
        val c2 = (rootEntities(activityCustom)[0]["citation"] as List<Map<String, Any?>>)[0]

        @Suppress("UNCHECKED_CAST")
        val a2 = c2["appearance"] as Map<String, Any?>
        assertEquals(mapOf<String, Any?>("@type" to "CustomType", "@id" to "label-id"), a2["usageInfo"])

        val usageInfo = SensitivityUsageInfo(atId = "label-id", name = "Confidential")
        val activityCopy =
            MessageActivityInput(text = "hi").addCitation(
                1,
                CitationAppearance(name = "doc", abstract = "abstract", usageInfo = usageInfo),
            )

        // Note: Python test mutates usage_info.name = "Changed"; in Kotlin SensitivityUsageInfo.name is immutable val.
        @Suppress("UNCHECKED_CAST")
        val c3 = (rootEntities(activityCopy)[0]["citation"] as List<Map<String, Any?>>)[0]

        @Suppress("UNCHECKED_CAST")
        val a3 = c3["appearance"] as Map<String, Any?>

        @Suppress("UNCHECKED_CAST")
        val u3 = a3["usageInfo"] as Map<String, Any?>
        assertEquals("Confidential", u3["name"])
    }

    @Suppress("DEPRECATION")
    @Test
    fun deprecatedCitationUsageInfoAlias() {
        val usageInfo = CitationUsageInfo(atId = "label-id", name = "Confidential", description = "Internal only")
        val activity =
            MessageActivityInput(text = "hi").addCitation(
                1,
                CitationAppearance(name = "doc", abstract = "abstract", usageInfo = usageInfo),
            )

        @Suppress("UNCHECKED_CAST")
        val c = (rootEntities(activity)[0]["citation"] as List<Map<String, Any?>>)[0]

        @Suppress("UNCHECKED_CAST")
        val a = c["appearance"] as Map<String, Any?>
        assertEquals(
            mapOf<String, Any?>(
                "@type" to "CreativeWork",
                "@id" to "label-id",
                "name" to "Confidential",
                "description" to "Internal only",
            ),
            a["usageInfo"],
        )
    }

    @Test
    fun inboundUsageInfoWithoutIdAndValidation() {
        assertFailsWith<PyValidationException> {
            SensitiveUsage.modelValidate(mapOf("@id" to "label-id", "position" to "high"))
        }

        fun parseRoot(rootFields: Map<String, Any?>): List<Map<String, Any?>> {
            val payload =
                mapOf<String, Any?>(
                    "type" to "message",
                    "text" to "hi",
                    "entities" to
                        listOf(
                            mapOf<String, Any?>(
                                "type" to "https://schema.org/Message",
                                "@type" to "Message",
                                "@context" to "https://schema.org",
                            ) + rootFields,
                        ),
                )
            return entities(MessageActivityInput.modelValidate(payload))
        }

        val withLabel = parseRoot(mapOf("usageInfo" to mapOf("@type" to "CreativeWork", "name" to "Confidential")))
        assertEquals(mapOf<String, Any?>("@type" to "CreativeWork", "name" to "Confidential"), withLabel[0]["usageInfo"])

        val appearance =
            mapOf(
                "@type" to "DigitalDocument",
                "name" to "doc",
                "abstract" to "abstract",
                "usageInfo" to mapOf("@type" to "CreativeWork", "name" to "Confidential"),
            )
        val withCitation = parseRoot(mapOf("citation" to listOf(mapOf("@type" to "Claim", "position" to 1, "appearance" to appearance))))

        @Suppress("UNCHECKED_CAST")
        val c = (withCitation[0]["citation"] as List<Map<String, Any?>>)[0]

        @Suppress("UNCHECKED_CAST")
        val a = c["appearance"] as Map<String, Any?>
        assertEquals(mapOf<String, Any?>("@type" to "CreativeWork", "name" to "Confidential"), a["usageInfo"])
    }
}
