// upstream-python-test: teams.py v2.2.1 packages/api/tests/unit/test_channel_data_source.py & test_channel_data_reply_chain.py
package io.github.kotlinmania.msteams.api.unit

// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

import io.github.kotlinmania.msteams.api.models.channeldata.ChannelData
import io.github.kotlinmania.msteams.api.models.channeldata.FeedbackLoop
import io.github.kotlinmania.msteams.api.models.channeldata.ReplyChainInfo
import io.github.kotlinmania.msteams.api.models.channeldata.SourceInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChannelDataTest {
    @Test
    fun sourceInfoParsesMessageAndComposeAndOmitted() {
        val emptyData = ChannelData.modelValidate(emptyMap())
        assertNull(emptyData.source)

        val fromMessage = ChannelData.modelValidate(mapOf("source" to mapOf("name" to "message")))
        assertEquals("message", fromMessage.source?.name)

        val fromCompose = ChannelData.modelValidate(mapOf("source" to mapOf("name" to "compose")))
        assertEquals("compose", fromCompose.source?.name)

        val channelData = ChannelData(source = SourceInfo(name = "message"))
        val dumped = channelData.modelDump(byAlias = true, excludeNone = true)
        assertEquals(mapOf("source" to mapOf("name" to "message")), dumped)
    }

    @Test
    fun replyChainParsesAndSerializesWithCamelCaseAlias() {
        val emptyData = ChannelData.modelValidate(emptyMap())
        assertNull(emptyData.replyChain)

        val parsed = ChannelData.modelValidate(mapOf("replyChain" to mapOf("id" to "1793384051102")))
        assertEquals("1793384051102", parsed.replyChain?.id)

        val channelData = ChannelData(replyChain = ReplyChainInfo(id = "1793384051102"))
        val dumped = channelData.modelDump(byAlias = true, excludeNone = true)
        assertEquals(mapOf("replyChain" to mapOf("id" to "1793384051102")), dumped)
        assertFalse("reply_chain" in dumped)
    }

    @Test
    fun normalizeFeedbackConvertsLegacyFlagAndPrefersExplicitFeedbackLoop() {
        val enabledOnly = ChannelData(feedbackLoopEnabled = true)
        assertNull(enabledOnly.feedbackLoopEnabled)
        assertNotNull(enabledOnly.feedbackLoop)
        assertEquals("default", enabledOnly.feedbackLoop?.type)

        val disabledOnly = ChannelData(feedbackLoopEnabled = false)
        assertEquals(false, disabledOnly.feedbackLoopEnabled)
        assertNull(disabledOnly.feedbackLoop)

        val both = ChannelData(feedbackLoopEnabled = true, feedbackLoop = FeedbackLoop(type = "custom"))
        assertNull(both.feedbackLoopEnabled)
        assertEquals("custom", both.feedbackLoop?.type)

        val viaValidate = ChannelData.modelValidate(mapOf("feedbackLoopEnabled" to true))
        assertNull(viaValidate.feedbackLoopEnabled)
        assertEquals("default", viaValidate.feedbackLoop?.type)
        assertTrue(viaValidate.modelDump(byAlias = true, excludeNone = true).containsKey("feedbackLoop"))
    }
}
