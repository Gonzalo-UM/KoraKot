import UIKit

/// Fotos de las tarjetas. Viajan dentro del documento de Firestore, así que se guardan chicas: unos 100 KB.
enum CardPhoto {
    static let maxSide: CGFloat = 600
    static let maxBytes = 180_000

    private static let decoded: NSCache<NSString, UIImage> = {
        let cache = NSCache<NSString, UIImage>()
        cache.countLimit = 48
        return cache
    }()

    /// Achica la foto y la deja como data URL; `nil` si no se puede.
    static func dataURL(from photo: UIImage) -> String? {
        let pixels = CGSize(width: photo.size.width * photo.scale, height: photo.size.height * photo.scale)
        let scale = min(1, maxSide / max(pixels.width, pixels.height, 1))
        let size = CGSize(width: max(1, (pixels.width * scale).rounded()), height: max(1, (pixels.height * scale).rounded()))
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        // `draw` endereza la foto: la cámara suele guardarla girada
        let small = UIGraphicsImageRenderer(size: size, format: format).image { context in
            UIColor.white.setFill()
            context.fill(CGRect(origin: .zero, size: size))
            photo.draw(in: CGRect(origin: .zero, size: size))
        }
        for quality in [0.72, 0.6, 0.48, 0.36, 0.25] {
            if let jpeg = small.jpegData(compressionQuality: quality), jpeg.count <= maxBytes {
                return "data:image/jpeg;base64," + jpeg.base64EncodedString()
            }
        }
        return nil
    }

    /// Foto que ya se leyó hace poco.
    static func ready(_ dataURL: String) -> UIImage? {
        decoded.object(forKey: dataURL as NSString)
    }

    /// Lee una foto en segundo plano.
    static func load(_ dataURL: String) async -> UIImage? {
        await Task.detached(priority: .userInitiated) { image(from: dataURL) }.value
    }

    /// Foto guardada en una tarjeta; `nil` si no tiene o no se puede leer.
    static func image(from dataURL: String) -> UIImage? {
        guard let comma = dataURL.range(of: "base64,") else { return nil }
        if let known = ready(dataURL) { return known }
        guard let data = Data(base64Encoded: String(dataURL[comma.upperBound...]), options: .ignoreUnknownCharacters),
              let file = UIImage(data: data)
        else { return nil }
        let photo = file.preparingForDisplay() ?? file
        decoded.setObject(photo, forKey: dataURL as NSString)
        return photo
    }
}
