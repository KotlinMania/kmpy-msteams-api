package io.github.kotlinmania.msteams.api.models

import io.github.kotlinmania.msteams.api.auth.CallerIds
import io.github.kotlinmania.msteams.api.models.attachment.Attachment
import io.github.kotlinmania.msteams.api.models.conversation.Conversation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApiModelsTest {
    @Test
    fun accountAgenticIdentityDerivedWhenBlueprintPresent() {
        val plain = Account(id = "user-1", name = "Alice")
        assertNull(plain.agenticIdentity)

        val agentic =
            Account(
                id = "agent-1",
                agenticAppBlueprintId = "bp-123",
                agenticAppId = "app-456",
                agenticUserId = "user-789",
                tenantId = "tenant-001",
            )
        val identity = agentic.agenticIdentity
        assertEquals(
            AgenticIdentity(
                agenticAppBlueprintId = "bp-123",
                agenticAppId = "app-456",
                agenticUserId = "user-789",
                tenantId = "tenant-001",
            ),
            identity,
        )
    }

    @Test
    fun teamsAccountsAndConversationDefaults() {
        val teamsUser =
            TeamsChannelAccount(
                id = "29:user",
                name = "Bob",
                email = "bob@example.com",
            )
        assertEquals("29:user", teamsUser.id)
        assertEquals("bob@example.com", teamsUser.email)

        val convAccount = ConversationAccount(id = "conv-1", isGroup = true)
        assertEquals("conv-1", convAccount.id)
        assertEquals(true, convAccount.isGroup)

        val conversation =
            Conversation(
                id = "conv-2",
                conversationType = "channel",
                members = listOf(Account(id = "u-1")),
            )
        assertEquals("channel", conversation.conversationType)
        assertEquals(1, conversation.members?.size)
    }

    @Test
    fun enumsAndModelValueObjects() {
        assertEquals("accept", Action.ACCEPT.value)
        assertEquals("decline", Action.DECLINE.value)
        assertEquals("azure", CallerIds.AZURE.value)
        assertEquals("bot", CallerIds.BOT.value)

        val attachment =
            Attachment(
                contentType = "text/plain",
                name = "notes.txt",
            )
        assertEquals("notes.txt", attachment.name)

        val query = AppBasedLinkQuery(url = "https://example.com", state = "xyz")
        assertTrue(query.url?.startsWith("https://") == true)
        assertEquals("xyz", query.state)
    }
}
