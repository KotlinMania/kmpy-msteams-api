package io.github.kotlinmania.msteams.api.models

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.msteams.api.models.attachment.Attachment
import io.github.kotlinmania.msteams.api.models.channeldata.AppInfo
import io.github.kotlinmania.msteams.api.models.channeldata.ChannelDataSettings
import io.github.kotlinmania.msteams.api.models.channeldata.ChannelInfo
import io.github.kotlinmania.msteams.api.models.channeldata.ChatInfo
import io.github.kotlinmania.msteams.api.models.channeldata.EncryptedChatInfo
import io.github.kotlinmania.msteams.api.models.channeldata.ReplyChainInfo
import io.github.kotlinmania.msteams.api.models.channeldata.SourceInfo
import io.github.kotlinmania.msteams.api.models.channeldata.TeamInfo
import io.github.kotlinmania.msteams.api.models.channeldata.TenantInfo
import io.github.kotlinmania.msteams.api.models.entity.EntityBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Ported from upstream-python: teams.py v2.2.1 packages/api/tests/unit/test_channel_data_{reply_chain,source}.py & test_empty_inbound_objects.py
// Root ActivityTypeAdapter and ChannelData validator assertions stay out of scope until ChannelData/Activity are ported.
class ChannelDataSubmodelsTest {
    @Test
    fun chatAndReplyChainIdsRoundTripAndAllowEmptyInboundObjects() {
        val chat =
            ChatInfo.modelValidate(
                mapOf(
                    "id" to "19:user_bot@unq.gbl.spaces",
                    "encrypted" to mapOf("id" to "a:encrypted"),
                ),
            )
        assertNotNull(chat.encrypted)
        assertIs<EncryptedChatInfo>(chat.encrypted)
        assertEquals("19:user_bot@unq.gbl.spaces", chat.id)
        assertEquals("a:encrypted", chat.encrypted.id)

        val replyChain = ReplyChainInfo.modelValidate(mapOf("id" to "1700000000001"))
        assertEquals("1700000000001", replyChain.id)

        val emptyChat = ChatInfo.modelValidate(emptyMap())
        assertNull(emptyChat.id)
        assertNull(emptyChat.encrypted)

        val emptyEncrypted = ChatInfo.modelValidate(mapOf("id" to "19:user_bot@unq.gbl.spaces", "encrypted" to emptyMap<String, Any?>()))
        assertNotNull(emptyEncrypted.encrypted)
        assertNull(emptyEncrypted.encrypted.id)

        val emptyReplyChain = ReplyChainInfo.modelValidate(emptyMap())
        assertNull(emptyReplyChain.id)

        val channel = ChannelInfo.modelValidate(mapOf("id" to "19:channel@thread.tacv2"))
        assertEquals("19:chat@thread.v2", ChatInfo.modelValidate(mapOf("id" to "19:chat@thread.v2")).id)
        assertEquals("19:channel@thread.tacv2", channel.id)
    }

    @Test
    fun sourceInfoAndEmptyInboundModelsValidateCleanly() {
        val msgSource = SourceInfo.modelValidate(mapOf("name" to "message"))
        assertEquals("message", msgSource.name)
        val composeSource = SourceInfo.modelValidate(mapOf("name" to "compose"))
        assertEquals("compose", composeSource.name)

        assertNull(SourceInfo.modelValidate(emptyMap()).name)
        assertNull(SourceInfo.modelValidate(mapOf("name" to null)).name)

        assertFailsWith<PyValidationException> { SourceInfo.modelValidate(mapOf("name" to 5)) }
        assertFailsWith<PyValidationException> { ChatInfo.modelValidate(mapOf("encrypted" to "bad")) }

        assertNull(AppInfo.modelValidate(emptyMap()).id)
        assertNull(ChannelInfo.modelValidate(emptyMap()).id)
        assertNull(TeamInfo.modelValidate(emptyMap()).id)
        assertNull(TenantInfo.modelValidate(emptyMap()).id)
        assertNull(ChannelDataSettings.modelValidate(emptyMap()).selectedChannel)
        assertNull(Attachment.modelValidate(emptyMap()).name)
        assertEquals("someFutureEntity", EntityBase.modelValidate(mapOf("type" to "someFutureEntity")).type)

        val populatedSettings =
            ChannelDataSettings.modelValidate(
                mapOf("selectedChannel" to mapOf("id" to "selected-channel-id")),
            )
        assertEquals("selected-channel-id", populatedSettings.selectedChannel?.id)
    }
}
