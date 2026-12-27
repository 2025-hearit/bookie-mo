import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        Koin_iosKt.doInitKoin(appleSignIn: AppleSignInController())
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
