import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        #if DEBUG && BOOKIE_MOCK_NETWORK
        return MainViewControllerKt.createMainViewController(googleSignIn: nil, useMockGoogleSignIn: true)
        #else
        let googleSignIn = GoogleSignInProvider()
        let viewController = MainViewControllerKt.createMainViewController(googleSignIn: googleSignIn, useMockGoogleSignIn: false)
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
