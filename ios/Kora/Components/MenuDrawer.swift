import SwiftUI

/// Menú lateral. Cada categoría se despliega para ver sus subcategorías. Tocando un ícono se elige otro.
struct MenuDrawer: View {
    /// Categorías desplegadas.
    @Binding var openCategories: Set<String>
    let signOut: () -> Void

    @EnvironmentObject private var model: UserModel
    @EnvironmentObject private var router: Router
    @Environment(\.theme) private var theme
    /// A qué se le está cambiando el ícono.
    @State private var changingIcon: Item?
    /// Lo que se quiere eliminar, a la espera de confirmarlo.
    @State private var deleting: Item?
    @State private var isSigningOut = false

    private enum Item: Identifiable {
        case category(CardCategory)
        case subcategory(CardSubcategory)

        var id: String {
            switch self {
            case .category(let category): return category.id
            case .subcategory(let subcategory): return "\(subcategory.categoryID)/\(subcategory.id)"
            }
        }

        var name: String {
            switch self {
            case .category(let category): return category.name
            case .subcategory(let subcategory): return subcategory.name
            }
        }

        var icon: String {
            switch self {
            case .category(let category): return category.shownIcon
            case .subcategory(let subcategory): return subcategory.shownIcon
            }
        }

        /// "Todo" y "Otras" siempre están: no se eliminan ni cambian de ícono.
        var isFixed: Bool {
            switch self {
            case .category(let category): return category.id == CardCategory.all.id
            case .subcategory(let subcategory): return subcategory.id == CardSubcategory.othersID
            }
        }
    }

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 0) {
                account
                option("🏠  Inicio") { router.open(nil) }
                option("➕  Crear Card") { router.open(.edit(category: CardCategory.all.id)) }
                option("⚙️  Configuración") { router.open(.settings) }
                option("🚪  Cerrar sesión") { isSigningOut = true }
                Text("Cards")
                    .koraFont(16)
                    .foregroundStyle(Color.ink.opacity(0.65))
                    .padding(EdgeInsets(top: 24, leading: 24, bottom: 8, trailing: 24))
                    .accessibilityAddTraits(.isHeader)
                categories
            }
            .padding(.bottom, 32)
        }
        .frame(width: 320)
        .background(theme.night)
        .frame(maxWidth: .infinity, alignment: .leading)
        .simultaneousGesture(DragGesture(minimumDistance: 20).onEnded { drag in
            if drag.translation.width < -60, abs(drag.translation.height) < 60 { router.setMenu(open: false) }
        })
        .accessibilityAddTraits(.isModal)
        .accessibilityAction(.escape) { router.setMenu(open: false) }
        .sheet(item: $changingIcon) { item in
            IconPicker(title: "Ícono de \(item.name)", selection: item.icon) { icon in
                changingIcon = nil
                Task { await setIcon(icon, of: item) }
            }
        }
        .alert(deletionTitle, isPresented: $deleting.isPresent(), presenting: deleting) { item in
            Button("Sí, eliminar", role: .destructive) { Task { await delete(item) } }
            Button("Cancelar", role: .cancel) {}
        } message: { item in
            Text(deletionMessage(item))
        }
        .alert("¿Cerrar sesión?", isPresented: $isSigningOut) {
            Button("Sí, salir", role: .destructive, action: signOut)
            Button("Cancelar", role: .cancel) {}
        } message: {
            Text("Saldrás de la cuenta de \(model.session.name). Tus tarjetas quedan guardadas y vuelven al entrar de nuevo.")
        }
    }

    // MARK: Filas

    private var account: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text("Kora").koraFont(34).foregroundStyle(theme.accentSoft)
            Text("👤 \(model.session.name)").koraFont(16).foregroundStyle(Color.ink)
            Text(model.session.email).koraFont(13, .system).foregroundStyle(Color.ink.opacity(0.65))
        }
        .lineLimit(1)
        .padding(EdgeInsets(top: 24, leading: 24, bottom: 14, trailing: 16))
    }

    private func option(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .koraFont(19)
                .foregroundStyle(Color.ink)
                .padding(.horizontal, 24)
                .padding(.vertical, 11)
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private var categories: some View {
        ForEach([CardCategory.all] + (model.library?.categories ?? [])) { category in
            let isAll = category.id == CardCategory.all.id
            let isOpen = openCategories.contains(category.id)
            row(.category(category), arrow: isOpen ? 90 : 0) {
                if isAll { router.open(.cards(category: category.id)) } else { toggle(category) }
            }
            if isOpen, let library = model.library {
                ForEach(library.subcategories(in: category.id)) { subcategory in
                    row(.subcategory(subcategory)) {
                        router.open(.cards(category: category.id, subcategory: subcategory.id))
                    }
                }
            }
        }
    }

    /// Una categoría o subcategoría. `arrow` es el giro de la flecha del final, si lleva.
    private func row(_ item: Item, arrow: Double? = nil, open: @escaping () -> Void) -> some View {
        let isCategory = arrow != nil
        return HStack(spacing: 12) {
            IconBadge(icon: item.icon, size: isCategory ? 38 : 32, change: item.isFixed ? nil : { changingIcon = item })
            Text(item.name)
                .koraFont(isCategory ? 19 : 17)
                .foregroundStyle(Color.ink)
                .lineLimit(1)
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityAddTraits(.isButton)
                .accessibilityAction { open() }
            if !item.isFixed {
                Button { deleting = item } label: {
                    Image(systemName: "trash.fill")
                        .font(.system(size: 15))
                        .foregroundStyle(Color.ink.opacity(0.6))
                        .frame(width: 40, height: 40)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("Eliminar \(item.name)")
            }
            if let arrow {
                Image(systemName: "chevron.right")
                    .font(.system(size: 14, weight: .bold))
                    .foregroundStyle(Color.ink.opacity(0.7))
                    .rotationEffect(.degrees(arrow))
                    .accessibilityHidden(true)
            }
        }
        .frame(minHeight: isCategory ? 52 : 44)
        .padding(.leading, isCategory ? 18 : 48)
        .padding(.trailing, 16)
        .contentShape(Rectangle())
        .onTapGesture(perform: open)
    }

    private func toggle(_ category: CardCategory) {
        withAnimation(.easeInOut(duration: 0.2)) {
            if openCategories.remove(category.id) == nil { openCategories.insert(category.id) }
        }
    }

    // MARK: Cambios

    private func setIcon(_ icon: String, of item: Item) async {
        switch item {
        case .category(let category): await model.setIcon(icon, of: category)
        case .subcategory(let subcategory): await model.setIcon(icon, of: subcategory)
        }
    }

    private func delete(_ item: Item) async {
        switch item {
        case .category(let category):
            await model.delete(category)
            // Si se estaba viendo, no queda nada que mostrar ahí
            if case .cards(let shown, _) = router.top, shown == category.id { router.open(nil) }
        case .subcategory(let subcategory):
            await model.delete(subcategory)
        }
    }

    private var deletionTitle: String {
        if case .subcategory = deleting { return "¿Eliminar subcategoría?" }
        return "¿Eliminar categoría?"
    }

    private func deletionMessage(_ item: Item) -> String {
        let library = model.library ?? CardLibrary()
        switch item {
        case .category(let category):
            let count = library.cards(in: category.id).count
            return "¿Estás seguro de que deseas eliminar la categoría \"\(category.name)\"?"
                + fate(count, place: "en «Todo»")
        case .subcategory(let subcategory):
            let count = library.cards(in: subcategory.categoryID, subcategoryID: subcategory.id).count
            let category = library.category(subcategory.categoryID).name
            return "¿Estás seguro de que deseas eliminar la subcategoría \"\(subcategory.name)\" de \(category)?"
                + fate(count, place: "en «Otras», dentro de \(category)")
        }
    }

    /// Qué pasará con las tarjetas que tiene adentro.
    private func fate(_ count: Int, place: String) -> String {
        switch count {
        case 0: return ""
        case 1: return "\n\nSu tarjeta no se borra: seguirá \(place)."
        default: return "\n\nSus \(count) tarjetas no se borran: seguirán \(place)."
        }
    }
}
