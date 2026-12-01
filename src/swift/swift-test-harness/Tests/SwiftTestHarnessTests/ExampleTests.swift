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
}
#endif
