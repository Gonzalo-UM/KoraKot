import SwiftUI

/// Lo que se puede hacer con una tarjeta de la lista, además de tocarla.
struct CardActions {
    let isFavorite: Bool
    let toggleFavorite: () -> Void
    let edit: () -> Void
    let delete: () -> Void
}

/// Una tarjeta, con el diseño, los colores, el fondo y el borde que tenga elegidos.
struct CardView: View {
    let card: Card
    let settings: AppSettings
    /// Reemplaza el diseño de la tarjeta.
    var design: CardDesign?
    /// Estrella, lápiz y basurero; sin esto la tarjeta es solo una muestra.
    var actions: CardActions?
    let tap: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        let look = CardLook(card: card, settings: settings, theme: theme)
        let shape = RoundedRectangle(cornerRadius: 28, style: .continuous)
        CardContent(card: card, look: look, design: design ?? look.design, actions: actions, tap: tap)
            // Con borde ilustrado, el contenido se mete hacia adentro para que el dibujo no tape el nombre
            .padding(look.frame == nil ? 0 : 10)
            .frame(maxWidth: .infinity)
            .background { CardBackdrop(color: look.color, background: look.background) }
            .clipShape(shape)
            .overlay {
                shape.strokeBorder(look.frame.map { Color($0.line) } ?? .white, lineWidth: look.frame == nil ? 4 : 5)
            }
            .background { shape.fill(.black.opacity(0.24)).offset(y: 6) }
            .contentShape(shape)
            .onTapGesture(perform: tap)
            .overlay { if let frame = look.frame { FrameArt(frame: frame, corner: 30).padding(-6) } }
            .overlay(alignment: .topTrailing) { if let actions { star(actions) } }
            .padding(.bottom, 6)
            .accessibilityElement(children: .contain)
    }

    private func star(_ actions: CardActions) -> some View {
        Button(action: actions.toggleFavorite) {
            Image(systemName: actions.isFavorite ? "star.fill" : "star")
                .font(.system(size: 19, weight: .bold))
                .foregroundStyle(Color(actions.isFavorite ? 0xF2A900 : 0x8E7FAE))
                .frame(width: 38, height: 38)
                .background(.white.opacity(0.88), in: Circle())
        }
        .buttonStyle(.plain)
        .padding(8)
        .accessibilityLabel(actions.isFavorite ? "Quitar de favoritas" : "Agregar a favoritas")
    }
}

/// Foto, textos y botones de una tarjeta, ordenados según su diseño.
private struct CardContent: View {
    let card: Card
    let look: CardLook
    let design: CardDesign
    let actions: CardActions?
    let tap: () -> Void

    /// Espacio que se deja a la derecha para no quedar bajo la estrella.
    private var starSpace: CGFloat { actions == nil ? 0 : 34 }

    var body: some View {
        switch design {
        case .classic: classic
        case .vertical: vertical
        case .compact: compact
        case .featured: featured
        case .square: square
        }
    }

    private var classic: some View {
        VStack(spacing: 12) {
            HStack(alignment: .top, spacing: 12) {
                photo(80, cornerRadius: 16)
                VStack(alignment: .leading, spacing: 4) {
                    title(20).padding(.trailing, starSpace)
                    details(14).lineLimit(1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            HStack(spacing: 8) {
                SpeakerBadge(size: 40)
                Spacer(minLength: 0)
                editAndDelete(36)
            }
        }
        .padding(16)
    }

    private var vertical: some View {
        VStack(spacing: 8) {
            photo(96, cornerRadius: 48)
            title(20)
            details(14).multilineTextAlignment(.center)
            HStack(spacing: 8) {
                SpeakerBadge(size: 36)
                editAndDelete(36)
            }
        }
        .padding(20)
    }

    private var compact: some View {
        HStack(spacing: 6) {
            VStack(alignment: .leading, spacing: 2) {
                title(16)
                details(12).lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            SpeakerBadge(size: 34)
            editAndDelete(32)
        }
        .padding(.trailing, starSpace)
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
    }

    private var featured: some View {
        VStack(spacing: 0) {
            title(16, color: .cardInk)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 10)
                .padding(.vertical, 2)
                .background(.white.opacity(0.9), in: Capsule())
                .padding(8)
                .padding(.trailing, starSpace)
            Spacer(minLength: 0)
            HStack(spacing: 6) {
                photo(40, cornerRadius: 20)
                details(14, color: .cardBody)
                    .lineLimit(1)
                    .frame(maxWidth: .infinity, alignment: .leading)
                SpeakerBadge(size: 36)
                editAndDelete(32)
            }
            .padding(8)
            .background(.white.opacity(0.9))
        }
        .frame(minHeight: 140)
    }

    private var square: some View {
        VStack(alignment: .leading, spacing: 6) {
            Color(0xF3E6FF)
                .overlay {
                    if card.image.isEmpty {
                        Text(card.title.prefix(1).uppercased()).koraFont(40, weight: 800).foregroundStyle(Color.cardInk)
                    } else {
                        CardPhotoView(photo: card.image)
                    }
                }
                .overlay { LinearGradient(colors: [.clear, .black.opacity(0.55)], startPoint: .center, endPoint: .bottom) }
                .overlay(alignment: .bottom) {
                    HStack(spacing: 0) {
                        overPhoto("speaker.wave.2.fill").accessibilityHidden(true)
                        Spacer(minLength: 0)
                        if let actions {
                            Button(action: actions.edit) { overPhoto("pencil") }.accessibilityLabel("Editar")
                            Button(action: actions.delete) { overPhoto("trash.fill") }.accessibilityLabel("Eliminar")
                        }
                    }
                    .buttonStyle(.plain)
                    .padding(2)
                }
                .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
            title(16).padding(.leading, 2)
        }
        .padding(8)
        .aspectRatio(1, contentMode: .fit)
    }

    // MARK: Piezas

    @ViewBuilder
    private func photo(_ size: CGFloat, cornerRadius: CGFloat) -> some View {
        if !card.image.isEmpty {
            CardPhotoView(photo: card.image)
                .frame(width: size, height: size)
                .background(.white.opacity(0.6))
                .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
        }
    }

    /// Para VoiceOver y Control por Botón, el título es el botón que dice la palabra.
    private func title(_ size: CGFloat, color: Color? = nil) -> some View {
        Text(card.title)
            .koraFont(size, weight: 800, look.font)
            .foregroundStyle(color ?? look.title)
            .lineLimit(1)
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { tap() }
    }

    @ViewBuilder
    private func details(_ size: CGFloat, color: Color? = nil) -> some View {
        if !card.details.isEmpty {
            Text(card.details).koraFont(size, weight: 600, look.font).foregroundStyle(color ?? look.text)
        }
    }

    @ViewBuilder
    private func editAndDelete(_ size: CGFloat) -> some View {
        if let actions {
            iconButton("pencil", "Editar", size: size, action: actions.edit)
            iconButton("trash.fill", "Eliminar", size: size, action: actions.delete)
        }
    }

    private func iconButton(_ symbol: String, _ label: String, size: CGFloat, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: size * 0.47, weight: .bold))
                .foregroundStyle(Color(0x4B3A6B))
                .frame(width: size, height: size)
                .background(.white.opacity(0.85), in: Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }

    /// Ícono blanco sobre la foto, con sombra para que se lea.
    private func overPhoto(_ symbol: String) -> some View {
        Image(systemName: symbol)
            .font(.system(size: 17, weight: .bold))
            .foregroundStyle(.white)
            .shadow(color: .black.opacity(0.6), radius: 1, x: 0.8, y: 0.8)
            .frame(width: 34, height: 34)
            .contentShape(Rectangle())
    }
}

/// Parlante: la señal de que, al tocar, se escucha la palabra.
struct SpeakerBadge: View {
    let size: CGFloat

    var body: some View {
        Image(systemName: "speaker.wave.2.fill")
            .font(.system(size: size * 0.42, weight: .bold))
            .foregroundStyle(.white)
            .frame(width: size, height: size)
            .background(Color.jade, in: Circle())
            .accessibilityHidden(true)
    }
}
