import SwiftUI

/// Campo de texto con su nombre arriba.
struct TextBox: View {
    let label: String
    @Binding var text: String
    /// Abre el teclado al llegar a la pantalla.
    var startsFocused = false
    var isMultiline = false
    @FocusState private var isFocused: Bool
    @Environment(\.theme) private var theme

    var body: some View {
        FieldFrame(label: label, isFocused: isFocused) {
            TextField(label, text: $text, prompt: Text(""), axis: isMultiline ? .vertical : .horizontal)
                .focused($isFocused)
                // El de varias líneas no toma su nombre por sí solo
                .accessibilityLabel(label)
        }
        .task {
            guard startsFocused else { return }
            // Espera a que termine de entrar la pantalla: antes, el teclado no aparece
            try? await Task.sleep(for: .milliseconds(450))
            isFocused = true
        }
        // Al tocar uno de varias líneas, iOS deja el cursor antes del texto: se pasa al final
        .onReceive(NotificationCenter.default.publisher(for: UITextView.textDidBeginEditingNotification)) { event in
            guard isMultiline, let field = event.object as? UITextView else { return }
            Task { @MainActor in
                try? await Task.sleep(for: .milliseconds(100))
                guard field.selectedRange == NSRange(location: 0, length: 0) else { return }
                field.selectedRange.location = field.text.utf16.count
            }
        }
    }
}

/// Contorno y nombre de un campo de texto.
struct FieldFrame<Field: View>: View {
    let label: String
    let isFocused: Bool
    @ViewBuilder let field: Field
    @Environment(\.theme) private var theme

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(label)
                .koraFont(13, weight: 700, .system)
                .foregroundStyle(isFocused ? theme.accentSoft : Color.ink.opacity(0.7))
                .accessibilityHidden(true)
            field
                .koraFont(17, .system)
                .foregroundStyle(Color.ink)
                .tint(theme.accent)
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .background(.black.opacity(0.2), in: RoundedRectangle(cornerRadius: 12))
                .overlay {
                    RoundedRectangle(cornerRadius: 12)
                        .strokeBorder(isFocused ? theme.accent : Color.ink.opacity(0.35), lineWidth: isFocused ? 2 : 1)
                }
        }
    }
}

/// Título de una parte de un formulario.
struct FormTitle: View {
    let text: String

    var body: some View {
        Text(text)
            .koraFont(15, weight: 700, .system)
            .foregroundStyle(Color.ink)
            .accessibilityAddTraits(.isHeader)
    }
}

/// Explicación breve, en letra chica.
struct Hint: View {
    let text: String

    var body: some View {
        Text(text)
            .koraFont(13, .system)
            .foregroundStyle(Color.ink.opacity(0.65))
            .fixedSize(horizontal: false, vertical: true)
    }
}

/// Recuadro de Configuración que se abre y se cierra al tocar su título.
struct FoldingPanel<Content: View>: View {
    let title: String
    /// Siempre abierto.
    var isFixed = false
    @ViewBuilder let content: () -> Content
    @State private var isOpen = false
    @Environment(\.theme) private var theme

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if isFixed {
                header
            } else {
                Button { withAnimation(.easeInOut(duration: 0.25)) { isOpen.toggle() } } label: { header }
                    .buttonStyle(.plain)
                    .accessibilityHint(isOpen ? "Cierra esta sección" : "Abre esta sección")
            }
            if isFixed || isOpen {
                VStack(alignment: .leading, spacing: 12, content: content)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding([.horizontal, .bottom], 16)
            }
        }
        .modifier(SettingsPanel())
    }

    private var header: some View {
        HStack {
            Text(title).koraFont(18, weight: 800).foregroundStyle(theme.accent)
            Spacer()
            if !isFixed { PanelArrow(symbol: "chevron.down").rotationEffect(.degrees(isOpen ? 180 : 0)) }
        }
        .padding(16)
        .contentShape(Rectangle())
        .accessibilityAddTraits(.isHeader)
    }
}

/// Recuadro de Configuración que se elige en otra parte. Dice a la derecha lo que está puesto.
struct ChoicePanel: View {
    let title: String
    let choice: String
    let open: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        Button(action: open) {
            HStack {
                Text(title).koraFont(18, weight: 800).foregroundStyle(theme.accent)
                Spacer()
                Text(choice).koraFont(15, weight: 700, .system).foregroundStyle(Color.ink.opacity(0.75))
                PanelArrow(symbol: "chevron.right")
            }
            .padding(16)
            .modifier(SettingsPanel())
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
        .accessibilityValue(choice)
    }
}

private struct SettingsPanel: ViewModifier {
    @Environment(\.theme) private var theme

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: 24, style: .continuous)
        content
            .background(theme.panel)
            .overlay { shape.strokeBorder(.white.opacity(0.1)) }
            .clipShape(shape)
    }
}

private struct PanelArrow: View {
    let symbol: String

    var body: some View {
        Image(systemName: symbol)
            .font(.system(size: 14, weight: .bold))
            .foregroundStyle(Color.ink.opacity(0.7))
            .accessibilityHidden(true)
    }
}

extension Binding {
    /// Verdadero mientras haya un valor. Al ponerlo en falso, lo quita.
    func isPresent<Wrapped>() -> Binding<Bool> where Value == Wrapped? {
        Binding<Bool>(get: { wrappedValue != nil }, set: { if !$0 { wrappedValue = nil } })
    }
}
