import SwiftUI

/// Barra de frases: las tarjetas que se tocan se juntan aquí ("Yo" + "quiero" + "agua") y con ▶ se dicen todas
/// seguidas. Tocar una palabra la quita.
struct PhraseBar: View {
    @EnvironmentObject private var model: UserModel

    var body: some View {
        HStack(spacing: 8) {
            RoundButton(symbol: "play.fill", color: Color(0x3FA34D), size: 56, label: "Decir la frase") { model.sayPhrase() }
            ScrollViewReader { row in
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(model.phrase) { word in
                            Button { model.removeFromPhrase(word.id) } label: {
                                PhotoTile(card: word.card, width: 64, photoSize: 40, textSize: 11)
                            }
                            .buttonStyle(.plain)
                            .accessibilityHint("Quita la palabra de la frase")
                        }
                    }
                }
                // Siempre a la vista la última palabra
                .onAppear {
                    if let last = model.phrase.last?.id { row.scrollTo(last, anchor: .trailing) }
                }
                .onChange(of: model.phrase.last?.id) { last in
                    guard let last else { return }
                    withAnimation { row.scrollTo(last, anchor: .trailing) }
                }
            }
            VStack(spacing: 6) {
                RoundButton(symbol: "delete.left.fill", color: Color(0xE07A3F), size: 40, label: "Borrar la última") {
                    model.removeFromPhrase(model.phrase.last?.id)
                }
                RoundButton(symbol: "xmark", color: Color(0x8E7FAE), size: 40, label: "Borrar la frase") {
                    model.clearPhrase()
                }
            }
        }
        .padding(8)
        .panel(Color(0x241B45, opacity: 0.95), cornerRadius: 26)
        .overlay { RoundedRectangle(cornerRadius: 26, style: .continuous).strokeBorder(.white.opacity(0.85), lineWidth: 3) }
        .padding(.horizontal, 10)
        .frame(maxWidth: 760)
    }
}

private struct RoundButton: View {
    let symbol: String
    let color: Color
    let size: CGFloat
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: size * 0.42, weight: .bold))
                .foregroundStyle(.white)
                .frame(width: size, height: size)
                .background(color, in: Circle())
                .overlay { Circle().strokeBorder(.white, lineWidth: 2) }
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

/// Accesos rápidos del Inicio: tocar una tarjeta la dice y la suma a la frase.
struct QuickCards: View {
    let title: String
    let cards: [Card]
    let tap: (Card) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .koraFont(16, weight: 700)
                .foregroundStyle(Color.ink)
                .padding(.horizontal, 14)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 10) {
                    ForEach(cards) { card in
                        Button { tap(card) } label: { PhotoTile(card: card, width: 92, photoSize: 72, textSize: 14) }
                            .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 14)
            }
        }
        .padding(.vertical, 12)
        .panel(Color(0x241B45, opacity: 0.9), cornerRadius: 22)
    }
}

/// Cuadrito blanco con la foto y el título de una tarjeta.
private struct PhotoTile: View {
    let card: Card
    let width: CGFloat
    let photoSize: CGFloat
    let textSize: CGFloat

    var body: some View {
        VStack(spacing: 4) {
            if !card.image.isEmpty {
                CardPhotoView(photo: card.image)
                    .frame(width: photoSize, height: photoSize)
                    .clipShape(RoundedRectangle(cornerRadius: photoSize / 5, style: .continuous))
            }
            Text(card.title)
                .koraFont(textSize)
                .foregroundStyle(Color(0x2D1B4E))
                .lineLimit(1)
        }
        .padding(6)
        .frame(width: width)
        .panel(.white.opacity(0.94), cornerRadius: 16)
    }
}
