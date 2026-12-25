import SwiftUI

/// Foto de una tarjeta, recortada para llenar su espacio. Se lee en segundo plano, para no trabar la pantalla.
struct CardPhotoView: View {
    let photo: String
    @State private var loaded: UIImage?

    var body: some View {
        Color.clear
            .overlay {
                if let image = CardPhoto.ready(photo) ?? loaded {
                    Image(uiImage: image).resizable().scaledToFill()
                }
            }
            .clipped()
            // Lo que sobra de la foto no se ve, pero sin esto recibiría los toques de lo que tenga al lado
            .contentShape(Rectangle())
            .accessibilityHidden(true)
            .task(id: photo) {
                if CardPhoto.ready(photo) == nil { loaded = await CardPhoto.load(photo) }
            }
    }
}

/// Fondo de una tarjeta: su color y, encima, un dibujo suave o una foto propia.
struct CardBackdrop: View {
    let color: UInt32
    /// `id` de un `CardBackground`, una foto (data URL) o uno de los patrones antiguos.
    let background: String

    var body: some View {
        ZStack {
            Color(color)
            if background.hasPrefix("data:") {
                CardPhotoView(photo: background)
            } else if let drawing = CardBackground.named(background) {
                Color.clear
                    .overlay(alignment: drawing.atBottom ? .bottom : .center) {
                        Image(art: drawing.image).resizable().scaledToFill()
                    }
                    .clipped()
                    .opacity(0.55)
            } else {
                OldPattern(name: background)
            }
        }
        .accessibilityHidden(true)
    }
}

/// Los patrones de las primeras versiones. Ya no se ofrecen, pero hay tarjetas que los usan.
private struct OldPattern: View {
    let name: String
    @Environment(\.theme) private var theme

    var body: some View {
        switch name {
        case "brillo":
            LinearGradient(colors: [theme.accent.opacity(0.28), .clear], startPoint: .topLeading, endPoint: .bottomTrailing)
        case "nubes":
            GeometryReader { card in
                let radius = card.size.width * 0.6
                RadialGradient(
                    colors: [theme.accent.opacity(0.35), .clear], center: UnitPoint(x: 0.2, y: 0.25), startRadius: 0, endRadius: radius
                )
                RadialGradient(
                    colors: [Color(0x80CCE9, opacity: 0.4), .clear], center: UnitPoint(x: 0.75, y: 0.7), startRadius: 0, endRadius: radius
                )
            }
        case "lunares", "rayas", "cuadros":
            Canvas { context, size in
                let step = max(min(size.width, size.height) * 0.15, 8)
                context.stroke(lines(size, step: step), with: .color(Color(0x64748B, opacity: 0.3)), style: stroke(step: step))
            }
        default:
            EmptyView()
        }
    }

    /// Los lunares son una línea de puntos: trazos de largo cero con la punta redonda.
    private func stroke(step: CGFloat) -> StrokeStyle {
        switch name {
        case "lunares": return StrokeStyle(lineWidth: step * 0.36, lineCap: .round, dash: [0, step])
        case "rayas": return StrokeStyle(lineWidth: step * 0.25)
        default: return StrokeStyle(lineWidth: 1.2)
        }
    }

    private func lines(_ size: CGSize, step: CGFloat) -> Path {
        Path { path in
            let slant = name == "rayas" ? size.height : 0
            for x in stride(from: step / 2 - slant, to: size.width, by: step) {
                path.move(to: CGPoint(x: x, y: name == "lunares" ? step / 2 : size.height))
                path.addLine(to: CGPoint(x: x + slant, y: name == "lunares" ? size.height : 0))
            }
            guard name == "cuadros" else { return }
            for y in stride(from: step / 2, to: size.height, by: step) {
                path.move(to: CGPoint(x: 0, y: y))
                path.addLine(to: CGPoint(x: size.width, y: y))
            }
        }
    }
}

/// Borde ilustrado. Las esquinas van a tamaño fijo y los lados se repiten, uno al derecho y otro en espejo, para que
/// el dibujo no se estire en tarjetas de cualquier forma.
struct FrameArt: View {
    let frame: CardFrame
    /// Lado de las esquinas en la pantalla.
    let corner: CGFloat

    var body: some View {
        let art = SlicedFrame.named(frame.image)
        Canvas { context, size in
            let corner = min(self.corner, size.width / 2, size.height / 2)
            let rows: [(Int, CGFloat)] = [(0, 0), (2, size.height - corner)]
            let columns: [(Int, CGFloat)] = [(0, 0), (2, size.width - corner)]
            for (row, y) in rows {
                let side = CGRect(x: corner, y: y, width: size.width - 2 * corner, height: corner)
                draw(art.pieces[row][1], along: side, isHorizontal: true, length: corner * art.sides.width, in: context)
            }
            for (column, x) in columns {
                let side = CGRect(x: x, y: corner, width: corner, height: size.height - 2 * corner)
                draw(art.pieces[1][column], along: side, isHorizontal: false, length: corner * art.sides.height, in: context)
            }
            for (row, y) in rows {
                for (column, x) in columns {
                    context.draw(art.pieces[row][column], in: CGRect(x: x, y: y, width: corner, height: corner))
                }
            }
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    /// Repite un lado, de largo `length`, hasta llenar `area`.
    private func draw(
        _ piece: Image, along area: CGRect, isHorizontal: Bool, length: CGFloat, in context: GraphicsContext
    ) {
        let length = max(length.rounded(), 1)
        let end = isHorizontal ? area.maxX : area.maxY
        var tile = isHorizontal
            ? CGRect(x: area.minX, y: area.minY, width: length, height: area.height)
            : CGRect(x: area.minX, y: area.minY, width: area.width, height: length)
        var clipped = context
        // Medio punto de más, para que no se note la unión con las esquinas
        clipped.clip(to: Path(area.insetBy(dx: -0.5, dy: -0.5)))
        var isMirrored = false
        while (isHorizontal ? tile.minX : tile.minY) < end {
            var place = clipped
            if isMirrored {
                place.translateBy(x: isHorizontal ? 2 * tile.midX : 0, y: isHorizontal ? 0 : 2 * tile.midY)
                place.scaleBy(x: isHorizontal ? -1 : 1, y: isHorizontal ? 1 : -1)
            }
            place.draw(piece, in: tile)
            tile = tile.offsetBy(dx: isHorizontal ? length : 0, dy: isHorizontal ? 0 : length)
            isMirrored.toggle()
        }
    }
}

/// El dibujo de un borde, cortado en 3 filas y 3 columnas.
private final class SlicedFrame {
    /// Por fila y columna. El centro no se usa.
    let pieces: [[Image]]
    /// Largo de los lados, medido en esquinas.
    let sides: CGSize

    private static let ready = NSCache<NSString, SlicedFrame>()

    static func named(_ image: String) -> SlicedFrame {
        if let frame = ready.object(forKey: image as NSString) { return frame }
        let frame = SlicedFrame(Art.image(image))
        ready.setObject(frame, forKey: image as NSString)
        return frame
    }

    private init(_ drawing: UIImage) {
        let size = drawing.size
        let corner = max((min(size.width, size.height) * 0.2).rounded(.down), 1)
        sides = CGSize(width: size.width / corner - 2, height: size.height / corner - 2)
        // Dónde comienza y cuánto mide cada columna y cada fila
        let columns: [(CGFloat, CGFloat)] = [(0, corner), (corner, size.width - 2 * corner), (size.width - corner, corner)]
        let rows: [(CGFloat, CGFloat)] = [(0, corner), (corner, size.height - 2 * corner), (size.height - corner, corner)]
        pieces = rows.map { row in
            columns.map { column in
                let area = CGRect(x: column.0, y: row.0, width: column.1, height: row.1)
                return Image(uiImage: drawing.cgImage?.cropping(to: area).map { UIImage(cgImage: $0) } ?? UIImage())
            }
        }
    }
}
