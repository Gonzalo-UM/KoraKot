import SwiftUI

/// Una pantalla en su propio controlador de UIKit. La que queda detrás de otra conserva su estado, pero UIKit la
/// esconde de verdad: ni se dibuja, ni recibe toques, ni la lee VoiceOver. Escondida solo con SwiftUI, en iOS 26 sus
/// botones perdían su lugar para VoiceOver al volver a ella.
struct PageHost<Content: View>: UIViewControllerRepresentable {
    let isOnTop: Bool
    /// Falso mientras el menú o la galería de temas están encima: se sigue viendo, pero VoiceOver no la lee.
    let isReadable: Bool
    /// Las que no tienen dónde escribir no se mueven con el teclado que se está cerrando en otra.
    let usesKeyboard: Bool
    let content: Content

    func makeUIViewController(context: Context) -> UIHostingController<Content> {
        let controller = UIHostingController(rootView: content)
        if !usesKeyboard { controller.safeAreaRegions = .container }
        controller.view.backgroundColor = .clear
        return controller
    }

    func updateUIViewController(_ controller: UIHostingController<Content>, context: Context) {
        controller.rootView = content
        guard let view = controller.view else { return }
        view.accessibilityElementsHidden = !isReadable

        let opacity: CGFloat = isOnTop ? 1 : 0
        guard view.alpha != opacity else { return }
        view.isUserInteractionEnabled = isOnTop
        view.isHidden = false
        // Mientras aparece no recibe toques: así un doble toque en "Volver" no aprieta el botón que queda debajo
        UIView.animate(withDuration: 0.25) {
            view.alpha = opacity
        } completion: { _ in
            view.isHidden = view.alpha == 0
        }
    }
}
