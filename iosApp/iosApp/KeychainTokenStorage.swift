import Foundation
import Security
import Shared

final class KeychainTokenStorage: NSObject, IosTokenStorage {
    private let sessionQuery: [String: Any] = [
        kSecClass as String: kSecClassGenericPassword,
        kSecAttrService as String: Bundle.main.bundleIdentifier ?? "read.book.bookie",
        kSecAttrAccount as String: "bookie-session",
    ]
    private let accessibility: [String: Any] = [
        kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
    ]

    func loadSession() -> String? {
        var query = sessionQuery
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne

        var item: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess,
              let data = item as? Data else { return nil }
        // 기존 항목도 복원할 때 전환해 다음 잠금 중 갱신부터 같은 접근 정책을 사용한다.
        _ = SecItemUpdate(sessionQuery as CFDictionary, accessibility as CFDictionary)
        return String(data: data, encoding: .utf8)
    }

    func saveSession(serializedSession: String) -> Bool {
        var attributes = accessibility
        attributes[kSecValueData as String] = Data(serializedSession.utf8)
        let updateStatus = SecItemUpdate(sessionQuery as CFDictionary, attributes as CFDictionary)
        if updateStatus == errSecSuccess { return true }
        guard updateStatus == errSecItemNotFound else { return false }

        var item = sessionQuery
        item.merge(attributes) { _, value in value }
        return SecItemAdd(item as CFDictionary, nil) == errSecSuccess
    }

    func clearSession() -> Bool {
        let status = SecItemDelete(sessionQuery as CFDictionary)
        return status == errSecSuccess || status == errSecItemNotFound
    }
}
