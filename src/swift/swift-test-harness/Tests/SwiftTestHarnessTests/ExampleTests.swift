import MsteamsApi
#if canImport(Testing)
import Testing

@Suite("MsteamsApi Swift Export Tests")
struct MsteamsApiExportTests {
    @Test("Account model initializes and round-trips through Swift Export")
    func testAccountModel() throws {
        let account = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.models.Account(
            id: "user-123",
            aadObjectId: "aad-456",
            type: "user",
            properties: nil,
            isTargeted: true,
            name: "Alice",
            email: "alice@example.com",
            userRole: nil,
            role: nil,
            agenticUserId: nil,
            agenticAppId: nil,
            agenticAppBlueprintId: nil,
            callbackUri: nil,
            tenantId: nil
        )
        #expect(account.id == "user-123")
        #expect(account.name == "Alice")
        #expect(account.email == "alice@example.com")
    }

    @Test("Phase 2 activity builders and SentActivity merge work through Swift Export")
    func testPhase2Activities() throws {
        let msg = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput(
            serviceUrl: nil,
            timestamp: nil,
            locale: nil,
            localTimestamp: nil,
            channelId: nil,
            from: nil,
            conversation: nil,
            replyToId: nil,
            entities: nil,
            channelData: nil,
            id: nil,
            recipient: nil,
            type: "message",
            text: "Hello",
            textFormat: nil,
            attachmentLayout: nil,
            attachments: nil,
            suggestedActions: nil
        )
        _ = msg.addText(text: " Teams").addAiGenerated()
        #expect(msg.text == "Hello Teams")
        #expect((msg.entities?.count ?? 0) == 1)

        let typing = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.activities.TypingActivityInput(
            serviceUrl: nil,
            timestamp: nil,
            locale: nil,
            localTimestamp: nil,
            channelId: nil,
            from: nil,
            conversation: nil,
            replyToId: nil,
            entities: nil,
            channelData: nil,
            id: "t-1",
            recipient: nil,
            type: "typing",
            text: nil,
            textFormat: nil
        )
        _ = typing.withText(value: "Preparing").addText(text: "...")
        #expect(typing.text == "Preparing...")
    }

    @Test("Phase 3 clients and diagnostics types work through Swift Export")
    func testPhase3ClientsAndDiagnostics() throws {
        let settings = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.clients.ApiClientSettings(
            oauthUrl: "https://europe.token.botframework.com"
        )
        #expect(settings.oauthUrl == "https://europe.token.botframework.com")

        let metadata = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.diagnostics.ApiOutboundTelemetryMetadata(
            operation: "create",
            attributes: ["conversation.id": "conv-1"],
            onResponse: nil
        )
        #expect(metadata.operation == "create")

        let params = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.clients.conversation.CreateConversationParams(
            members: nil,
            tenantId: "tenant-123",
            activity: nil,
            channelData: nil
        )
        #expect(params.tenantId == "tenant-123")

        let client = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.clients.ApiClient(
            serviceUrl: "https://smba.trafficmanager.net/teams/",
            options: nil,
            apiClientSettings: settings,
            cloud: nil,
            tokenProvider: nil,
            agenticIdentity: nil
        )
        #expect(client.serviceUrl == "https://smba.trafficmanager.net/teams")
        #expect(client.conversations.serviceUrl == "https://smba.trafficmanager.net/teams")
    }
}
#elseif canImport(XCTest)
import XCTest

final class MsteamsApiExportTests: XCTestCase {
    func testAccountModel() throws {
        let account = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.models.Account(
            id: "user-123",
            aadObjectId: "aad-456",
            type: "user",
            properties: nil,
            isTargeted: true,
            name: "Alice",
            email: "alice@example.com",
            userRole: nil,
            role: nil,
            agenticUserId: nil,
            agenticAppId: nil,
            agenticAppBlueprintId: nil,
            callbackUri: nil,
            tenantId: nil
        )
        XCTAssertEqual(account.id, "user-123")
        XCTAssertEqual(account.name, "Alice")
        XCTAssertEqual(account.email, "alice@example.com")
    }

    func testPhase2Activities() throws {
        let msg = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.activities.message.MessageActivityInput(
            serviceUrl: nil,
            timestamp: nil,
            locale: nil,
            localTimestamp: nil,
            channelId: nil,
            from: nil,
            conversation: nil,
            replyToId: nil,
            entities: nil,
            channelData: nil,
            id: nil,
            recipient: nil,
            type: "message",
            text: "Hello",
            textFormat: nil,
            attachmentLayout: nil,
            attachments: nil,
            suggestedActions: nil
        )
        _ = msg.addText(text: " Teams").addAiGenerated()
        XCTAssertEqual(msg.text, "Hello Teams")
        XCTAssertEqual(msg.entities?.count ?? 0, 1)

        let typing = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.activities.TypingActivityInput(
            serviceUrl: nil,
            timestamp: nil,
            locale: nil,
            localTimestamp: nil,
            channelId: nil,
            from: nil,
            conversation: nil,
            replyToId: nil,
            entities: nil,
            channelData: nil,
            id: "t-1",
            recipient: nil,
            type: "typing",
            text: nil,
            textFormat: nil
        )
        _ = typing.withText(value: "Preparing").addText(text: "...")
        XCTAssertEqual(typing.text, "Preparing...")
    }

    func testPhase3ClientsAndDiagnostics() throws {
        let settings = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.clients.ApiClientSettings(
            oauthUrl: "https://europe.token.botframework.com"
        )
        XCTAssertEqual(settings.oauthUrl, "https://europe.token.botframework.com")

        let metadata = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.diagnostics.ApiOutboundTelemetryMetadata(
            operation: "create",
            attributes: ["conversation.id": "conv-1"],
            onResponse: nil
        )
        XCTAssertEqual(metadata.operation, "create")

        let params = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.clients.conversation.CreateConversationParams(
            members: nil,
            tenantId: "tenant-123",
            activity: nil,
            channelData: nil
        )
        XCTAssertEqual(params.tenantId, "tenant-123")

        let client = ExportedKotlinPackages.io.github.kotlinmania.msteams.api.clients.ApiClient(
            serviceUrl: "https://smba.trafficmanager.net/teams/",
            options: nil,
            apiClientSettings: settings,
            cloud: nil,
            tokenProvider: nil,
            agenticIdentity: nil
        )
        XCTAssertEqual(client.serviceUrl, "https://smba.trafficmanager.net/teams")
        XCTAssertEqual(client.conversations.serviceUrl, "https://smba.trafficmanager.net/teams")
    }
}
#endif
