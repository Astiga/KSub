import SwiftUI
import shared

@main
struct iosApp: App {
        private var lifecycleHolder: LifecycleHolder { LifecycleHolder() }

    var body: some Scene {
        WindowGroup {
            ContentView(lifecycleRegister: lifecycleHolder)
        }
    }
}
