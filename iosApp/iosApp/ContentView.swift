import SwiftUI
import shared

struct ComposeView: UIViewControllerRepresentable {
    var lifecycleRegister: LifecycleHolder

    func makeUIViewController(context: Context) -> UIViewController {
        Main_iosKt.MainiOS(lifecycle: lifecycleRegister.lifecycle, brandModule: BrandModuleKt.brandModule)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var lifecycleRegister: LifecycleHolder
    var body: some View {
        ComposeView(lifecycleRegister:lifecycleRegister)
                .ignoresSafeArea() // Compose has own keyboard handler
    }
}


