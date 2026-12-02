// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_sensitivity_label.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.msteams.api.models.entity.Appearance
import io.github.kotlinmania.msteams.api.models.entity.CitationAppearance
import io.github.kotlinmania.msteams.api.models.entity.CitationEntity
import io.github.kotlinmania.msteams.api.models.entity.CitationIconName
import io.github.kotlinmania.msteams.api.models.entity.Claim
import io.github.kotlinmania.msteams.api.models.entity.Image
import io.github.kotlinmania.msteams.api.models.entity.SensitiveUsage
import io.github.kotlinmania.msteams.api.models.entity.SensitiveUsageEntity
import io.github.kotlinmania.msteams.api.models.entity.SensitivityUsageInfo
import io.github.kotlinmania.msteams.api.models.entity.validateEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CitationEntityTest {
    @Test
    fun citationLabelResolvesAsSensitivityUsageInfo() {
        val raw =
            mapOf<String, Any?>(
                "type" to "https://schema.org/Message",
                "@type" to "Message",
                "@context" to "https://schema.org",
                "@id" to "",
                "citation" to
                    listOf(
                        mapOf(
                            "position" to 1,
                            "appearance" to
                                mapOf(
                                    "name" to "Sensitive Doc",
                                    "abstract" to "Contains confidential information",
                                    "usageInfo" to
                                        mapOf(
                                            "@id" to "lbl-123",
                                            "name" to "Confidential",
                                            "description" to "Internal use only",
                                        ),
                                ),
                        ),
                    ),
            )
        val parsed = validateEntity(raw)
        assertIs<CitationEntity>(parsed)
        val firstClaim: Claim = parsed.citation!!.single()
        val appearance = firstClaim.appearance
        val usageInfo = appearance.usageInfo
        assertIs<SensitivityUsageInfo>(usageInfo)
        assertEquals("lbl-123", usageInfo.atId)
        assertEquals("Confidential", usageInfo.name)
        assertEquals("Internal use only", usageInfo.description)
    }

    @Test
    fun citationLabelWithoutAtIdFallsBackToSensitiveUsage() {
        val raw =
            mapOf<String, Any?>(
                "type" to "https://schema.org/Message",
                "citation" to
                    listOf(
                        mapOf(
                            "position" to 1,
                            "appearance" to
                                mapOf(
                                    "name" to "Legacy Doc",
                                    "abstract" to "Legacy citation payload",
                                    "usageInfo" to
                                        mapOf(
                                            "@type" to "CreativeWork",
                                            "name" to "Highly Confidential",
                                            "description" to "All Employees",
                                        ),
                                ),
                        ),
                    ),
            )
        val parsed = validateEntity(raw)
        assertIs<CitationEntity>(parsed)
        val firstClaim = parsed.citation!!.single()
        val usageInfo = firstClaim.appearance.usageInfo
        assertIs<SensitiveUsage>(usageInfo)
        assertNull(usageInfo.atId)
        assertEquals("Highly Confidential", usageInfo.name)
        assertEquals("All Employees", usageInfo.description)
    }

    @Test
    fun citationAppearanceValidatorsEnforceLengthsAndKeywordLimits() {
        assertFailsWith<PyValidationException> {
            CitationAppearance(name = "x".repeat(81), abstract = "ok")
        }
        assertFailsWith<PyValidationException> {
            CitationAppearance(name = "ok", abstract = "a".repeat(161))
        }
        assertFailsWith<PyValidationException> {
            CitationAppearance(
                name = "ok",
                abstract = "ok",
                keywords = listOf("a", "b", "c", "d"),
            )
        }
        assertFailsWith<PyValidationException> {
            Appearance(
                name = "ok",
                abstract = "ok",
                keywords = listOf("k".repeat(29)),
            )
        }
        assertFailsWith<PyValidationException> {
            Appearance.modelValidate(
                mapOf(
                    "name" to "ok",
                    "abstract" to "ok",
                    "encodingFormat" to "text/plain",
                ),
            )
        }
    }

    @Test
    fun imageAcceptsEnumOrCustomStringAndSerializesAliases() {
        val withEnum = Image(name = CitationIconName.PDF)
        assertEquals(mapOf("@type" to "ImageObject", "name" to "PDF"), withEnum.modelDump(byAlias = true, excludeNone = true))

        val validated = Image.modelValidate(mapOf("name" to "Microsoft Word"))
        assertEquals(CitationIconName.MICROSOFT_WORD, validated.name)

        val custom = Image.modelValidate(mapOf("name" to "Custom Icon"))
        assertEquals("Custom Icon", custom.name)

        val rootLabel = validateEntity(mapOf("type" to "https://schema.org/Message", "usageInfo" to mapOf("@id" to "u1")))
        assertIs<SensitiveUsageEntity>(rootLabel)
        assertTrue(rootLabel.usageInfo is SensitiveUsage)
    }
}
