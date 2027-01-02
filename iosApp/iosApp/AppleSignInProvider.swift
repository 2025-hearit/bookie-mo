import AuthenticationServices
import Shared
import UIKit

/// Apple 로그인 창을 띄우고 결과를 한 번 돌려준다. nonce, 백엔드 호출, 토큰 저장은 공용 코드가 한다.
final class AppleSignInProvider: NSObject, IosAppleSignIn {
    /// 진행 중인 요청. `ASAuthorizationController`의 delegate는 약한 참조라 끝날 때까지 붙잡아 둔다.
    private var pending: (controller: ASAuthorizationController, delegate: AppleSignInDelegate)?

    func requestCredential(hashedNonce: String, callback: any IosAppleSignInCallback) {
        pending?.controller.cancel()

        let request = ASAuthorizationAppleIDProvider().createRequest()
        // 이름과 이메일은 첫 로그인 때만 온다.
        request.requestedScopes = [.fullName, .email]
        request.nonce = hashedNonce

        let controller = ASAuthorizationController(authorizationRequests: [request])
        let delegate = AppleSignInDelegate(callback: callback) { [weak self] in
            // 앞 요청이 늦게 끝나도 새 요청은 그대로 둔다.
            if self?.pending?.controller === controller { self?.pending = nil }
        }
        controller.delegate = delegate
        controller.presentationContextProvider = delegate
        pending = (controller, delegate)
        controller.performRequests()
    }
}

private final class AppleSignInDelegate: NSObject, ASAuthorizationControllerDelegate,
    ASAuthorizationControllerPresentationContextProviding {
    private let callback: any IosAppleSignInCallback
    private let onFinish: () -> Void

    init(callback: any IosAppleSignInCallback, onFinish: @escaping () -> Void) {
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
            callback.complete(credential: nil, failed: true)
            return
        }
        var fullName: String?
        if let components = credential.fullName {
            let formatted = PersonNameComponentsFormatter.localizedString(from: components, style: .default)
                .trimmingCharacters(in: .whitespacesAndNewlines)
            fullName = formatted.isEmpty ? nil : formatted
        }
        callback.complete(
            credential: AppleCredential(
                identityToken: identityToken,
                authorizationCode: credential.authorizationCode.flatMap { String(data: $0, encoding: .utf8) },
                fullName: fullName
            ),
            failed: false
        )
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        defer { onFinish() }
        let cancelled = (error as? ASAuthorizationError)?.code == .canceled
        callback.complete(credential: nil, failed: !cancelled)
    }
}
