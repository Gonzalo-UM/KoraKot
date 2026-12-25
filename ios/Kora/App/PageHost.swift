import SwiftUI

/// Una pantalla en su propio controlador de UIKit. La que queda detrás de otra conserva su estado, pero UIKit la
/// esconde de verdad: ni se dibuja, ni recibe toques, ni la lee VoiceOver.
struct PageHost<Content: View>: UIViewControllerRepresentable {
    let isOnTop: Bool
    /// Falso mientras el menú está encima: se sigue viendo, pero VoiceOver no la lee.
    let isReadable: Bool
    let content: Content

    func makeUIViewController(context: Context) -> UIHostingController<Content> {
        let controller = UIHostingController(rootView: content)
        controller.view.backgroundColor = .clear
        return controller
    }

    func updateUIViewController(_ controller: UIHostingController<Content>, context: Context) {
        controller.rootView = content
        guard let view = controller.view else { return }
        view.accessibilityElementsHidden = !isReadable
        // Se desvanece y, al terminar, se esconde
        if isOnTop { view.isHidden = false }
        UIView.animate(withDuration: 0.25) {
            view.alpha = isOnTop ? 1 : 0
        } completion: { _ in
            view.isHidden = view.alpha == 0
        }
    }
}

/// Diagnóstico: forma de esconder las pantallas de atrás, con el argumento `-paginas 3`.
enum PageVariant {
    static let current = UserDefaults.standard.integer(forKey: "paginas")
}
