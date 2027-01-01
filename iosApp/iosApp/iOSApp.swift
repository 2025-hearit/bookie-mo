import SwiftUI
import Shared
import GoogleSignIn

@main
struct iOSApp: App {
    init() {
        #if DEBUG && BOOKIE_MOCK_NETWORK
        MockKoinKt.doInitKoinWithMockNetwork()
        #elseif DEBUG
        IosKoinKt.doInitIosKoin(tokenStorage: KeychainTokenStorage(), debugLogging: true)
        #else
        IosKoinKt.doInitIosKoin(tokenStorage: KeychainTokenStorage(), debugLogging: false)
        #endif
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    _ = GIDSignIn.sharedInstance.handle(url)
                }
        }
    }
}
