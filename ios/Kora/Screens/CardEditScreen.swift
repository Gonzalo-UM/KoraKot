import SwiftUI

/// Formulario para crear o editar una tarjeta.
struct CardEditScreen: View {
    private enum Sheet: String, Identifiable {
        case newCategory, newSubcategory

        var id: String { rawValue }
    }

    @EnvironmentObject private var model: UserModel
    @EnvironmentObject private var router: Router
    @Environment(\.theme) private var theme
    @State private var card: Card
    /// Cómo estaba al abrir el formulario, para avisar si quedan cambios sin guardar.
    @State private var original: Card
    @State private var sheet: Sheet?
    @State private var isLeaving = false
    @State private var isSaving = false

    /// Edita una copia de `card`. Si no tiene `id`, crea una nueva.
    init(card: Card) {
        _card = State(initialValue: card)
        _original = State(initialValue: card)
    }

    private var isNew: Bool { original.id.isEmpty }
    private var library: CardLibrary { model.library ?? CardLibrary() }

    var body: some View {
        // Sin menú, para que la única salida sea la que pregunta por los cambios
        KoraScreen(title: isNew ? "Nueva tarjeta" : "Editar tarjeta", hasMenu: false, back: { leave() }) {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    preview
                    TextBox(label: "Título", text: $card.title, startsFocused: isNew)
                    TextBox(label: "Descripción", text: $card.details, isMultiline: true)
                    place
                    appearance
                    photo
                }
                .padding(16)
                .panel(theme.panel)
                .pageWidth()
                .padding(.top, 12)
                .padding(.bottom, 90)
            }
            .scrollDismissesKeyboard(.interactively)
        } actions: {
            Button("Guardar", action: save)
                .koraFont(17, weight: 700)
                .foregroundStyle(.white.opacity(canSave ? 1 : 0.4))
                .frame(minWidth: 44, minHeight: 44)
                .padding(.horizontal, 8)
                .disabled(!canSave)
        }
        .sheet(item: $sheet) { sheet in
            switch sheet {
            case .newCategory:
                NewGroupSheet(title: "Nueva categoría", defaultIcon: "📁") { createCategory(name: $0, icon: $1) }
            case .newSubcategory:
                NewGroupSheet(title: "Nueva subcategoría", defaultIcon: "🏷️") { createSubcategory(name: $0, icon: $1) }
            }
        }
        .alert("¿Salir sin guardar?", isPresented: $isLeaving) {
            Button("Salir", role: .destructive) { router.pop() }
            Button("Seguir editando", role: .cancel) {}
        } message: {
            Text("Se perderán los cambios de esta tarjeta.")
        }
    }

    private func leave() {
        if card == original { router.pop() } else { isLeaving = true }
    }

    // MARK: Guardar

    private var title: String { card.title.trimmingCharacters(in: .whitespacesAndNewlines) }
    private var canSave: Bool { !title.isEmpty && !isSaving }

    private func save() {
        isSaving = true
        var finished = card
        finished.title = title
        finished.details = card.details.trimmingCharacters(in: .whitespacesAndNewlines)
        Task {
            await model.save(finished)
            model.speak(finished.title)
            router.pop()
        }
    }

    // MARK: Partes del formulario

    private var preview: some View {
        var shown = card
        if title.isEmpty { shown.title = "Título" }
        let isSquare = CardLook.design(of: shown, settings: model.settings) == .square
        return CardView(card: shown, settings: model.settings) { model.speak(shown.title) }
            .frame(maxWidth: isSquare ? 220 : .infinity)
            .frame(maxWidth: .infinity)
            .padding(.top, 6)
    }

    @ViewBuilder
    private var place: some View {
        part("Categoría") {
            ChipRow(
                choices: library.categories.map { ChipRow.Choice(id: $0.id, title: "\($0.shownIcon) \($0.name)") },
                selection: card.categoryID, create: { sheet = .newCategory }
            ) { id in
                card.categoryID = id
                card.subcategoryID = library.subcategories(in: id).first?.id
            }
        }
        if card.categoryID != CardCategory.all.id {
            part("Subcategoría") {
                ChipRow(
                    choices: library.subcategories(in: card.categoryID).map {
                        ChipRow.Choice(id: $0.id, title: "\($0.shownIcon) \($0.name)")
                    },
                    selection: card.subcategoryID ?? CardSubcategory.othersID, create: { sheet = .newSubcategory }
                ) { id in
                    card.subcategoryID = id
                }
            }
        }
    }

    @ViewBuilder
    private var appearance: some View {
        let background = card.background ?? CardBackground.none
        part("Diseño") {
            ChipRow(
                choices: CardDesign.allCases.map { ChipRow.Choice(id: $0.id, title: $0.name) },
                selection: card.design ?? ""
            ) { id in
                card.design = id
            }
        }
        part("Borde") { FrameSwatches(selection: card.frame ?? CardFrame.none) { card.frame = $0 } }
        part("Fondo") {
            BackgroundSwatches(selection: background) { card.background = $0 }
            PhotoButtons { card.background = $0 }
            if background.hasPrefix("data:") {
                removeButton("Quitar fondo propio") { card.background = CardBackground.none }
            }
        }
    }

    private var photo: some View {
        part("Imagen") {
            if !card.image.isEmpty {
                CardPhotoView(photo: card.image)
                    .frame(width: 120, height: 120)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
            }
            PhotoButtons { card.image = $0 }
            if !card.image.isEmpty { removeButton("Quitar foto") { card.image = "" } }
        }
    }

    private func part<Content: View>(_ title: String, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            FormTitle(text: title)
            content()
        }
    }

    private func removeButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button(title, action: action).koraFont(14, weight: 700, .system).foregroundStyle(Color.ink.opacity(0.75))
    }

    // MARK: Categorías nuevas

    private func createCategory(name: String, icon: String) {
        sheet = nil
        Task {
            card.categoryID = await model.createCategory(name: name, icon: icon).id
            card.subcategoryID = CardSubcategory.othersID
        }
    }

    private func createSubcategory(name: String, icon: String) {
        sheet = nil
        Task { card.subcategoryID = await model.createSubcategory(name: name, icon: icon, in: card.categoryID).id }
    }
}
