import SwiftUI
import class Grove.IosAppKt

@main
struct PipAndMapleApp: App {
    var body: some Scene {
        WindowGroup {
            GroveView()
                .ignoresSafeArea() // Compose handles cutouts, the home indicator and the keyboard.
                .statusBarHidden()
        }
    }
}

private struct GroveView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        IosAppKt.mainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
