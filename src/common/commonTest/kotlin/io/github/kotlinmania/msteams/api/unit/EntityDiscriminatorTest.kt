// upstream-python: teams.py v2.2.1 packages/api/src/microsoft_teams/api/models/entity/entity.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.kmpy.lang.PyWarnings
import io.github.kotlinmania.msteams.api.models.entity.AIMessageEntity
import io.github.kotlinmania.msteams.api.models.entity.CitationEntity
import io.github.kotlinmania.msteams.api.models.entity.ClientInfoEntity
import io.github.kotlinmania.msteams.api.models.entity.MessageEntity
import io.github.kotlinmania.msteams.api.models.entity.PlanInfoEntity
import io.github.kotlinmania.msteams.api.models.entity.QuotedReplyEntity
import io.github.kotlinmania.msteams.api.models.entity.SensitiveUsageEntity
import io.github.kotlinmania.msteams.api.models.entity.StreamInfoEntity
import io.github.kotlinmania.msteams.api.models.entity.TargetedMessageInfoEntity
import io.github.kotlinmania.msteams.api.models.entity.UnknownEntity
import io.github.kotlinmania.msteams.api.models.entity.validateEntity
import io.github.kotlinmania.msteams.common.ExperimentalWarning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class EntityDiscriminatorTest {
    @Test
    fun validateEntityDispatchesKnownTagsAndUnknownFallback() {
        PyWarnings.catchWarnings(record = true) {
            PyWarnings.filterwarningsFor<ExperimentalWarning>("ignore")

            assertIs<ClientInfoEntity>(validateEntity(mapOf("type" to "clientInfo", "platform" to "Web")))
            assertIs<StreamInfoEntity>(validateEntity(mapOf("type" to "streaminfo", "streamSequence" to 1)))
            assertIs<PlanInfoEntity>(validateEntity(mapOf("type" to "planInfo", "planType" to "start")))
            assertIs<QuotedReplyEntity>(
                validateEntity(
                    mapOf(
                        "type" to "quotedReply",
                        "quotedReply" to mapOf("messageId" to "m-quoted"),
                    ),
                ),
            )
            assertIs<TargetedMessageInfoEntity>(validateEntity(mapOf("type" to "targetedMessageInfo", "messageId" to "m1")))

            assertIs<MessageEntity>(validateEntity(mapOf("type" to "https://schema.org/Message")))
            assertIs<AIMessageEntity>(
                validateEntity(
                    mapOf(
                        "type" to "https://schema.org/Message",
                        "additionalType" to listOf("AIGeneratedContent"),
                    ),
                ),
            )
            assertIs<CitationEntity>(
                validateEntity(
                    mapOf(
                        "type" to "https://schema.org/Message",
                        "citation" to emptyList<Any?>(),
                    ),
                ),
            )
            assertIs<SensitiveUsageEntity>(
                validateEntity(
                    mapOf(
                        "type" to "https://schema.org/Message",
                        "usageInfo" to mapOf("name" to "Internal"),
                    ),
                ),
            )

            val unknown = validateEntity(mapOf("type" to "futureVendorEntity"))
            assertIs<UnknownEntity>(unknown)
            assertEquals("futureVendorEntity", unknown.type)

            val existing = ClientInfoEntity(country = "US")
            assertSame(existing, validateEntity(existing))
        }
    }
}
