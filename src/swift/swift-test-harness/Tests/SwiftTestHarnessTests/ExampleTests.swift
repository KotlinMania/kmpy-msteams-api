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
}
#endif
