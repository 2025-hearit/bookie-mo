import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        #if DEBUG && BOOKIE_MOCK_NETWORK
        KoinKt.doInitKoinWithMockNetwork()
        #else
        KoinKt.doInitKoin()
        #endif
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
