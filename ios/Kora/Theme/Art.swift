import SwiftUI
import UIKit

/// Los dibujos de Kora, por su nombre de archivo. Son los mismos de Android: los copia a la app la fase
/// "Copiar dibujos, letras y voz" del proyecto.
enum Art {
    /// Dibujos ya descomprimidos; el sistema los suelta si falta memoria.
    private static let ready: NSCache<NSString, UIImage> = {
        let cache = NSCache<NSString, UIImage>()
        cache.totalCostLimit = 96 * 1024 * 1024
        return cache
    }()

    static func url(_ name: String) -> URL? {
        for type in ["webp", "png", "jpg"] {
            if let url = Bundle.main.url(forResource: name, withExtension: type, subdirectory: "Art") { return url }
        }
        return nil
    }

    static func image(_ name: String) -> UIImage {
        if let image = ready.object(forKey: name as NSString) { return image }
        guard let file = url(name).flatMap({ UIImage(contentsOfFile: $0.path) }) else {
            assertionFailure("Falta el dibujo \(name)")
            return UIImage()
        }
        let image = file.preparingForDisplay() ?? file
        let pixels = image.size.width * image.size.height * image.scale * image.scale
        ready.setObject(image, forKey: name as NSString, cost: Int(pixels) * 4)
        return image
    }

    /// Ancho dividido por alto.
    static func aspect(_ name: String) -> CGFloat {
        let size = image(name).size
        return size.height > 0 ? size.width / size.height : 1
    }
}

extension Image {
    init(art name: String) {
        self.init(uiImage: Art.image(name))
    }
}

/// Un dibujo del ancho o del alto pedido, sin deformarse. Es decorativo: VoiceOver no lo lee.
struct ArtImage: View {
    let name: String
    var width: CGFloat?
    var height: CGFloat?

    var body: some View {
        let aspect = Art.aspect(name)
        Image(art: name)
            .resizable()
            .interpolation(.high)
            .scaledToFit()
            // Con los dos lados fijos no se achica donde el espacio es bajo, como en el iPhone en horizontal
            .frame(width: width ?? height.map { $0 * aspect }, height: height ?? width.map { $0 / aspect })
            .accessibilityHidden(true)
    }
}
