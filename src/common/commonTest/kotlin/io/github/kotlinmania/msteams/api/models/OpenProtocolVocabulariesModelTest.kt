package io.github.kotlinmania.msteams.api.models

import io.github.kotlinmania.kmpy.lang.PyValidationException
import io.github.kotlinmania.kmpy.lang.pyRequireEnum
import io.github.kotlinmania.msteams.api.models.adaptivecard.AdaptiveCardInvokeActionType
import io.github.kotlinmania.msteams.api.models.adaptivecard.AdaptiveCardInvokeTrigger
import io.github.kotlinmania.msteams.api.models.card.CardAction
import io.github.kotlinmania.msteams.api.models.card.CardActionType
import io.github.kotlinmania.msteams.api.models.channeldata.ChannelType
import io.github.kotlinmania.msteams.api.models.channeldata.FeedbackLoopType
import io.github.kotlinmania.msteams.api.models.entity.AIMessageAdditionalType
import io.github.kotlinmania.msteams.api.models.file.FileConsentCardResponse
import io.github.kotlinmania.msteams.api.models.message.ApplicationIdentityType
import io.github.kotlinmania.msteams.api.models.message.ConversationIdentityType
import io.github.kotlinmania.msteams.api.models.message.Message
import io.github.kotlinmania.msteams.api.models.message.MessageApp
import io.github.kotlinmania.msteams.api.models.message.MessageBodyContentType
import io.github.kotlinmania.msteams.api.models.message.MessageReactionType
import io.github.kotlinmania.msteams.api.models.message.MessageUser
import io.github.kotlinmania.msteams.api.models.message.UserIdentityType
import io.github.kotlinmania.msteams.api.models.messagingextension.MessagingExtensionAttachmentLayout
import io.github.kotlinmania.msteams.api.models.messagingextension.MessagingExtensionResultType
import io.github.kotlinmania.msteams.api.models.search.SearchInvokeType
import io.github.kotlinmania.msteams.api.models.tab.TabResponseType
import io.github.kotlinmania.msteams.api.models.taskmodule.TaskModuleDimension
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Ported from upstream-python: teams.py v2.2.1 packages/api/tests/unit/test_open_protocol_vocabularies.py
// Activity-level StreamInfoEntity / CitationEntity / MessagingExtensionResult cases stay out of scope until activities port completes.
class OpenProtocolVocabulariesModelTest {
    @Test
    fun openProtocolVocabulariesAcceptAndRoundTripUnknownStrings() {
        val future = "futureValue"
        val accountRole: AccountRole = future
        val accountType: AccountType = future
        val adaptiveCardInvokeActionType: AdaptiveCardInvokeActionType = future
        val adaptiveCardInvokeTrigger: AdaptiveCardInvokeTrigger = future
        val aiMessageAdditionalType: AIMessageAdditionalType = future
        val channelId: ChannelID = future
        val channelType: ChannelType = future
        val conversationIdentityType: ConversationIdentityType = future
        val conversationType: ConversationType = future
        val deliveryMode: DeliveryMode = future
        val feedbackLoopType: FeedbackLoopType = future
        val reactionFeedback: ReactionFeedback = future
        val inputHint: InputHint = future
        val messageBodyContentType: MessageBodyContentType = future
        val messageReactionType: MessageReactionType = future
        val searchInvokeType: SearchInvokeType = future
        val streamType: StreamType = future
        val tabResponseType: TabResponseType = future
        val taskModuleDimension: TaskModuleDimension = future
        val teamType: TeamType = future
        val textFormat: TextFormat = future
        val samples: List<String> =
            listOf(
                accountRole,
                accountType,
                adaptiveCardInvokeActionType,
                adaptiveCardInvokeTrigger,
                aiMessageAdditionalType,
                channelId,
                channelType,
                conversationIdentityType,
                conversationType,
                deliveryMode,
                feedbackLoopType,
                reactionFeedback,
                inputHint,
                messageBodyContentType,
                messageReactionType,
                searchInvokeType,
                streamType,
                tabResponseType,
                taskModuleDimension,
                teamType,
                textFormat,
            )
        for (sample in samples) {
            assertEquals("futureValue", sample)
        }

        val account = Account.modelValidate(mapOf("id" to "u1", "role" to "futureValue", "type" to "futureValue"))
        assertEquals("futureValue", account.role)
        assertEquals("futureValue", account.type)
        assertEquals("futureValue", account.modelDump(byAlias = true, excludeNone = true)["role"])
    }

    @Test
    fun enumBackedWireValuesCoerceKnownStringsAndRoundTripUnknownStrings() {
        val unknownAction =
            CardAction.modelValidate(
                mapOf("type" to "futureAction", "title" to "Future", "value" to emptyMap<String, Any?>()),
            )
        assertEquals("futureAction", unknownAction.type)
        assertEquals("futureAction", unknownAction.modelDump(byAlias = true, excludeNone = true)["type"])

        val unknownConsent = FileConsentCardResponse.modelValidate(mapOf("action" to "futureAction"))
        assertEquals("futureAction", unknownConsent.action)
        assertEquals("futureAction", unknownConsent.modelDump(byAlias = true, excludeNone = true)["action"])

        val unknownImportance = Message.modelValidate(mapOf("id" to "m-1", "importance" to "futureImportance"))
        assertEquals("futureImportance", unknownImportance.importance)
        assertEquals("futureImportance", unknownImportance.modelDump(byAlias = true, excludeNone = true)["importance"])

        val unknownUser = MessageUser.modelValidate(mapOf("id" to "u-1", "userIdentityType" to "futureIdentity"))
        assertEquals("futureIdentity", unknownUser.userIdentityType)
        assertEquals("futureIdentity", unknownUser.modelDump(byAlias = true, excludeNone = true)["userIdentityType"])

        val unknownApp = MessageApp.modelValidate(mapOf("id" to "a-1", "applicationIdentityType" to "futureIdentity"))
        assertEquals("futureIdentity", unknownApp.applicationIdentityType)
        assertEquals("futureIdentity", unknownApp.modelDump(byAlias = true, excludeNone = true)["applicationIdentityType"])

        val cardAction =
            CardAction.modelValidate(
                mapOf("type" to "openUrl", "title" to "Open", "value" to "https://example.com"),
            )
        assertEquals(CardActionType.OPEN_URL, cardAction.type)
        assertEquals("openUrl", cardAction.modelDump(byAlias = true, excludeNone = true)["type"])

        val fileConsent = FileConsentCardResponse.modelValidate(mapOf("action" to "accept"))
        assertEquals(Action.ACCEPT, fileConsent.action)
        assertEquals("accept", fileConsent.modelDump(byAlias = true, excludeNone = true)["action"])

        val message = Message.modelValidate(mapOf("id" to "m-2", "importance" to "high"))
        assertEquals(Importance.HIGH, message.importance)
        assertEquals("high", message.modelDump(byAlias = true, excludeNone = true)["importance"])

        val messageUser = MessageUser.modelValidate(mapOf("id" to "u-2", "userIdentityType" to "aadUser"))
        assertEquals(UserIdentityType.AAD_USER, messageUser.userIdentityType)
        assertEquals("aadUser", messageUser.modelDump(byAlias = true, excludeNone = true)["userIdentityType"])

        val messageApp = MessageApp.modelValidate(mapOf("id" to "a-2", "applicationIdentityType" to "aadApplication"))
        assertEquals(ApplicationIdentityType.AAD_APPLICATION, messageApp.applicationIdentityType)
        assertEquals("aadApplication", messageApp.modelDump(byAlias = true, excludeNone = true)["applicationIdentityType"])

        assertEquals("grid", MessagingExtensionAttachmentLayout.GRID.value)
        assertEquals("result", MessagingExtensionResultType.RESULT.value)

        assertFailsWith<PyValidationException> {
            pyRequireEnum(Importance.entries, "notARealImportance", "importance", "Importance")
        }
        assertFailsWith<PyValidationException> {
            CardAction.modelValidate(mapOf("type" to "imBack"))
        }
    }
}
