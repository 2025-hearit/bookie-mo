import GoogleSignIn
import Shared
import UIKit

final class GoogleSignInProvider: NSObject, IosGoogleSignIn {
    weak var presentingViewController: UIViewController?

    private let configuration: GIDConfiguration?

    override init() {
        let bundle = Bundle.main
        if let clientID = bundle.object(forInfoDictionaryKey: "GIDClientID") as? String,
           let serverClientID = bundle.object(forInfoDictionaryKey: "GIDServerClientID") as? String,
           clientID.hasSuffix(".apps.googleusercontent.com"),
           serverClientID.hasSuffix(".apps.googleusercontent.com"),
           let urlTypes = bundle.object(forInfoDictionaryKey: "CFBundleURLTypes") as? [[String: Any]],
           urlTypes.contains(where: {
               let reversedClientID = clientID.split(separator: ".").reversed().joined(separator: ".")
               return ($0["CFBundleURLSchemes"] as? [String])?.contains(reversedClientID) == true
           }) {
            configuration = GIDConfiguration(clientID: clientID, serverClientID: serverClientID)
        } else {
            configuration = nil
        }
        super.init()
    }

    var isConfigured: Bool { configuration != nil }

    func requestIdToken(callback: any IosGoogleSignInCallback) {
        guard let configuration, let presentingViewController else {
            callback.complete(idToken: nil, failed: true)
            return
        }

        let signIn = GIDSignIn.sharedInstance
        signIn.configuration = configuration
        signIn.signIn(withPresenting: presentingViewController) { result, error in
            if let error {
                let cancelled = (error as? GIDSignInError)?.code == .canceled
                callback.complete(idToken: nil, failed: !cancelled)
                return
            }
            let idToken = result?.user.idToken?.tokenString
            callback.complete(idToken: idToken, failed: idToken == nil)
        }
    }

    func clearCredentialState() {
        GIDSignIn.sharedInstance.signOut()
    }
}
