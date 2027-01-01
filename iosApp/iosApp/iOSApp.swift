import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        #if DEBUG && BOOKIE_MOCK_NETWORK
        MockKoinKt.doInitKoinWithMockNetwork()
        #else
        Koin_iosKt.doInitKoin(appleSignIn: AppleSignInController())
        #endif
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
