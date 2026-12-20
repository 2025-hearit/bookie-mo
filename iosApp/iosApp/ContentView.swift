import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        #if DEBUG
        let devLoginEnabled = true
        #else
        let devLoginEnabled = false
        #endif
        // 공용 코드가 AppleSignInController를 붙잡아 둔다.
        return MainViewControllerKt.MainViewController(
            appleSignIn: AppleSignInController(),
            devLoginEnabled: devLoginEnabled
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}
