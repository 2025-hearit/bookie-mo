import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        #if DEBUG && BOOKIE_MOCK_NETWORK
        return MainViewControllerKt.MainViewController(googleSignIn: nil, appleSignIn: nil, useMockSignIn: true)
        #else
        let googleSignIn = GoogleSignInProvider()
        let viewController = MainViewControllerKt.MainViewController(
            googleSignIn: googleSignIn,
            appleSignIn: AppleSignInProvider(),
            useMockSignIn: false
        )
        googleSignIn.presentingViewController = viewController
        return viewController
        #endif
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}
