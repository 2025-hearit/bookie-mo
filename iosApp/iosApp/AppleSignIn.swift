import AuthenticationServices
import Shared
import UIKit

/// Sign in with Apple. 공용 코드(`AppleSignInBridge`)가 nonce 해시를 주면 Apple 로그인 창을 띄우고
/// 결과를 `AppleSignInCallback`으로 한 번 돌려준다. 백엔드 호출과 토큰 저장은 공용 코드가 한다.
final class AppleSignInController: NSObject, AppleSignInBridge {
    /// 진행 중인 요청. `ASAuthorizationController`의 delegate는 약한 참조라 끝날 때까지 붙잡아 둔다.
    private var pending: (controller: ASAuthorizationController, delegate: AppleSignInDelegate)?

    func signIn(hashedNonce: String, callback: AppleSignInCallback) {
        let request = ASAuthorizationAppleIDProvider().createRequest()
        // 이름과 이메일은 첫 로그인 때만 온다.
        request.requestedScopes = [.fullName, .email]
        request.nonce = hashedNonce

        let controller = ASAuthorizationController(authorizationRequests: [request])
        let delegate = AppleSignInDelegate(callback: callback) { [weak self] in
            self?.pending = nil
        }
        controller.delegate = delegate
        controller.presentationContextProvider = delegate
        pending = (controller, delegate)
        controller.performRequests()
    }
}

private final class AppleSignInDelegate: NSObject, ASAuthorizationControllerDelegate,
    ASAuthorizationControllerPresentationContextProviding {
    private let callback: AppleSignInCallback
    private let onFinish: () -> Void

    init(callback: AppleSignInCallback, onFinish: @escaping () -> Void) {
        self.callback = callback
        self.onFinish = onFinish
    }

    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        let windows = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap { $0.windows }
        return windows.first { $0.isKeyWindow } ?? windows.first ?? UIWindow()
    }

    func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization authorization: ASAuthorization
    ) {
        defer { onFinish() }
        guard
            let credential = authorization.credential as? ASAuthorizationAppleIDCredential,
            let tokenData = credential.identityToken,
            let identityToken = String(data: tokenData, encoding: .utf8)
        else {
            callback.failed()
            return
        }
        var fullName: String?
        if let components = credential.fullName {
            let formatted = PersonNameComponentsFormatter.localizedString(from: components, style: .default)
                .trimmingCharacters(in: .whitespacesAndNewlines)
            fullName = formatted.isEmpty ? nil : formatted
        }
        callback.success(
            identityToken: identityToken,
            authorizationCode: credential.authorizationCode.flatMap { String(data: $0, encoding: .utf8) },
            fullName: fullName
        )
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        defer { onFinish() }
        if let authError = error as? ASAuthorizationError, authError.code == .canceled {
            callback.canceled()
        } else {
            callback.failed()
        }
    }
}
