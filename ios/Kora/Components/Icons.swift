import SwiftUI

/// Íconos que se pueden elegir para las categorías y subcategorías, agrupados por tema.
struct IconGroup: Identifiable {
    let name: String
    let icons: [String]

    var id: String { name }

    static let all = [
        IconGroup(name: "Generales", icons: ["📁", "📂", "🗂️", "⭐", "❤️", "🌈", "✨", "🎯", "🏷️", "📌"]),
        IconGroup(name: "Animales", icons: [
            "🐶", "🐱", "🐭", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🦉", "🦋", "🐝",
            "🐢", "🐍", "🐠", "🐬", "🐳", "🦕", "🦄", "🐴", "🐘", "🦒",
        ]),
        IconGroup(name: "Comida", icons: [
            "🍎", "🍌", "🍇", "🍓", "🍉", "🍊", "🍍", "🥕", "🌽", "🥦", "🍞", "🧀", "🥚", "🥛", "🍕", "🍔", "🍟", "🌭", "🍝", "🍚",
            "🍜", "🥟", "🧇", "🍪", "🍰", "🍦", "🍫", "🥤", "🍽️", "🥣",
        ]),
        IconGroup(name: "Personas", icons: ["👨", "👩", "👧", "👦", "👶", "👵", "👴", "👨‍👩‍👧", "🧑‍🏫", "🧑‍⚕️", "👮", "🤝"]),
        IconGroup(name: "Emociones", icons: ["😀", "😢", "😡", "😴", "😱", "🤒", "😋", "🥰", "😎", "🤔", "😳", "🙏", "👍", "👎", "✋"]),
        IconGroup(name: "Casa", icons: ["🏠", "🛏️", "🚿", "🚽", "🛁", "🧸", "📺", "🛋️", "🪑", "🧺", "💡", "🔑"]),
        IconGroup(name: "Lugares", icons: ["🏫", "🏥", "🏞️", "🏖️", "🛒", "🏪", "⛪", "🎡", "🏟️", "🌳"]),
        IconGroup(name: "Juegos", icons: ["⚽", "🏀", "🎨", "🧩", "🎮", "🎲", "🎵", "🎤", "📚", "✏️", "🎈", "🎁", "🪁", "🎬"]),
        IconGroup(name: "Transporte", icons: ["🚗", "🚌", "🚲", "✈️", "🚂", "🚀", "🚒", "🚑", "⛵", "🛴"]),
        IconGroup(name: "Ropa", icons: ["👕", "👖", "👗", "👟", "🧢", "🧦", "🧥", "🩳"]),
        IconGroup(name: "Naturaleza", icons: ["☀️", "🌙", "☁️", "🌧️", "❄️", "🌸", "🍂", "🔥", "💧", "🌍"]),
        IconGroup(name: "Cuerpo y salud", icons: ["👀", "👂", "👃", "👄", "🦷", "🦶", "💊", "🩹", "🧼", "🪥"]),
        IconGroup(name: "Rutina", icons: ["⏰", "📅", "🌅", "🌃", "🗣️", "💬", "❓", "✅", "❌", "🔢"]),
    ]
}

/// Ícono en un cuadrito. Si se da `change`, al tocarlo se elige otro.
struct IconBadge: View {
    let icon: String
    let size: CGFloat
    var change: (() -> Void)?

    var body: some View {
        if let change {
            Button(action: change) { badge }.buttonStyle(.plain).accessibilityLabel("Cambiar el ícono")
        } else {
            badge.accessibilityHidden(true)
        }
    }

    private var badge: some View {
        Text(icon)
            .font(.system(size: size * 0.55))
            .frame(width: size, height: size)
            .background(Color.ink.opacity(change == nil ? 0.06 : 0.12), in: RoundedRectangle(cornerRadius: 10))
    }
}

/// Todos los íconos, para elegir uno.
struct IconGrid: View {
    let selection: String
    let select: (String) -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: 46), spacing: 4)], spacing: 4) {
            ForEach(IconGroup.all) { group in
                Section {
                    // Sin `Button`: en iOS 18 y 26, deslizar una hoja con el dedo sobre un botón también lo aprieta
                    ForEach(group.icons, id: \.self) { icon in
                        cell(icon)
                            .onTapGesture { select(icon) }
                            .accessibilityAddTraits(.isButton)
                            .accessibilityAction { select(icon) }
                    }
                } header: {
                    Text(group.name)
                        .koraFont(14)
                        .foregroundStyle(Color.ink.opacity(0.7))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.top, 10)
                }
            }
        }
    }

    private func cell(_ icon: String) -> some View {
        let shape = RoundedRectangle(cornerRadius: 12, style: .continuous)
        let isSelected = icon == selection
        return Text(icon)
            .font(.system(size: 26))
            .frame(maxWidth: .infinity, minHeight: 46)
            .background(isSelected ? theme.accent.opacity(0.45) : .clear, in: shape)
            .overlay { shape.strokeBorder(isSelected ? theme.accent : .clear, lineWidth: 2) }
            .contentShape(shape)
            .accessibilityAddTraits(isSelected ? [.isSelected] : [])
    }
}

/// Hoja para cambiar el ícono de una categoría o subcategoría.
struct IconPicker: View {
    let title: String
    let selection: String
    let pick: (String) -> Void

    var body: some View {
        KoraSheet(title: title) {
            IconGrid(selection: selection, select: pick)
        }
    }
}

/// Hoja para crear una categoría o una subcategoría: su nombre y su ícono.
struct NewGroupSheet: View {
    let title: String
    /// Ícono que lleva si no se elige otro.
    let defaultIcon: String
    let create: (_ name: String, _ icon: String) -> Void

    @State private var name = ""
    @State private var icon = ""

    var body: some View {
        let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        KoraSheet(title: title) {
            HStack(alignment: .bottom, spacing: 12) {
                IconBadge(icon: icon.isEmpty ? defaultIcon : icon, size: 52)
                TextBox(label: "Nombre", text: $name, startsFocused: true)
            }
            Button("Crear") { create(cleanName, icon) }
                .buttonStyle(PillButtonStyle())
                .disabled(cleanName.isEmpty)
                .opacity(cleanName.isEmpty ? 0.5 : 1)
                .frame(maxWidth: .infinity, alignment: .trailing)
            FormTitle(text: "Elige un ícono")
            IconGrid(selection: icon) { icon = $0 }
        }
    }
}

/// Título de una hoja, con la X para cerrarla.
struct SheetTitle: View {
    let text: String
    let close: () -> Void

    var body: some View {
        HStack {
            Text(text).koraFont(21, weight: 700).foregroundStyle(Color.ink).accessibilityAddTraits(.isHeader)
            Spacer()
            BarButton(symbol: "xmark", label: "Cerrar", action: close)
        }
    }
}

/// Hoja que sube desde abajo, con su título.
struct KoraSheet<Content: View>: View {
    let title: String
    @ViewBuilder let content: Content
    @Environment(\.dismiss) private var dismiss
    @Environment(\.theme) private var theme

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                SheetTitle(text: title) { dismiss() }
                content
            }
            .padding(20)
        }
        .presentationBackground(theme.night)
        .presentationDragIndicator(.visible)
    }
}
