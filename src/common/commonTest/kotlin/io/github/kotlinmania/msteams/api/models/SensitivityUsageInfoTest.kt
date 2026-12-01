package io.github.kotlinmania.msteams.api.models

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.msteams.api.models.entity.SensitiveUsage
import io.github.kotlinmania.msteams.api.models.entity.SensitiveUsageEntity
import io.github.kotlinmania.msteams.api.models.entity.SensitiveUsagePattern
import io.github.kotlinmania.msteams.api.models.entity.SensitivityUsageInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Ported from upstream-python: teams.py v2.2.1 packages/api/tests/unit/test_sensitivity_label.py
// MessageActivityInput.add_sensitivity_label fluent builder checks stay out of scope until MessageActivityInput is ported.
class SensitivityUsageInfoTest {
    @Test
    fun sensitivityUsageInfoSerializesWithSchemaAliases() {
        val label = SensitivityUsageInfo(atId = "label-id")
        assertEquals(
            mapOf(
                "@type" to "CreativeWork",
                "@id" to "label-id",
            ),
            label.modelDump(byAlias = true, excludeNone = true),
        )

        val detailed =
            SensitivityUsageInfo(
                atId = "label-id",
                name = "Confidential",
                description = "Internal only",
                position = 2,
            )
        assertEquals(
            mapOf(
                "@type" to "CreativeWork",
                "@id" to "label-id",
                "name" to "Confidential",
                "description" to "Internal only",
                "position" to 2,
            ),
            detailed.modelDump(byAlias = true, excludeNone = true),
        )

        val custom = SensitivityUsageInfo(atType = "CustomType", atId = "label-id")
        assertEquals(
            mapOf("@type" to "CustomType", "@id" to "label-id"),
            custom.modelDump(byAlias = true, excludeNone = true),
        )
    }

    @Test
    fun sensitivityUsageEntityRoundTripsNestedUsageAndPattern() {
        val entity =
            SensitiveUsageEntity(
                usageInfo =
                    SensitiveUsage(
                        atId = "label-id",
                        name = "Confidential",
                        pattern =
                            SensitiveUsagePattern(
                                inDefinedTermSet = "Purview",
                                name = "Secret",
                                termCode = "SEC-1",
                            ),
                    ),
            )
        val dumped = entity.modelDump(byAlias = true, excludeNone = true)
        assertEquals("https://schema.org/Message", dumped["type"])
        assertEquals("Message", dumped["@type"])
        assertEquals("https://schema.org", dumped["@context"])

        val roundTripped = SensitiveUsageEntity.modelValidate(dumped)
        assertEquals("Confidential", roundTripped.usageInfo?.name)
        assertEquals("SEC-1", roundTripped.usageInfo?.pattern?.termCode)

        assertFailsWith<PyValidationException> {
            SensitivityUsageInfo.modelValidate(mapOf("name" to "missing atId"))
        }
    }
}
