import AuthenticationServices
import SwiftUI

/// Entrar o crear una cuenta, con correo y contraseña o con Google.
struct LoginScreen: View {
    let auth: AuthManager
    /// Sin él no se ofrece Google.
    let googleClientID: String?
    let enter: (UserSession) -> Void

    private enum Field {
        case name, email, password
    }

    private enum Notice {
        case problem(String), news(String)
    }

    @State private var isCreating = false
    @State private var name = ""
    @State private var email = ""
    @State private var password = ""
    @State private var showsPassword = false
    @State private var isBusy = false
    @State private var notice: Notice?
    @FocusState private var focus: Field?
    @Environment(\.theme) private var theme
    @Environment(\.webAuthenticationSession) private var webAuthenticationSession
    @Environment(\.accessibilityReduceMotion) private var reducesMotion

    var body: some View {
        ZStack {
            SceneBackground(scene: AppSettings().scene).environment(\.isAnimated, !reducesMotion)
            GeometryReader { screen in
                ScrollView {
                    VStack(spacing: 0) {
                        KoraHeart(color: theme.accent, size: 150, beats: false)
                        Text("KORA").koraFont(48).foregroundStyle(.white).accessibilityAddTraits(.isHeader)
                        Text(isCreating ? "Crea tu cuenta para guardar tus tarjetas" : "Entra para ver tus tarjetas")
                            .koraFont(16, .system)
                            .foregroundStyle(Color.ink)
                            .multilineTextAlignment(.center)
                        form.padding(.top, 20)
                    }
                    .padding(24)
                    .frame(maxWidth: .infinity, minHeight: screen.size.height)
                }
                .scrollDismissesKeyboard(.interactively)
            }
        }
    }

    private var form: some View {
        VStack(spacing: 14) {
            fields
            message
            Button(action: submit) {
                ZStack {
                    Text(isCreating ? "Crear cuenta" : "Entrar").koraFont(19, weight: 600).opacity(isBusy ? 0 : 1)
                    if isBusy { ProgressView().tint(theme.onAccent) }
                }
                .foregroundStyle(theme.onAccent)
                .frame(maxWidth: .infinity, minHeight: 52)
                .panel(theme.accent, cornerRadius: 18)
            }
            HStack {
                Button(isCreating ? "Ya tengo cuenta" : "Crear una cuenta") {
                    isCreating.toggle()
                    notice = nil
                }
                .foregroundStyle(theme.accentSoft)
                Spacer()
                if !isCreating {
                    Button("¿Olvidaste tu contraseña?", action: resetPassword).foregroundStyle(Color.ink.opacity(0.8))
                }
            }
            .koraFont(14, weight: 700, .system)
            if let googleClientID { googleButton(googleClientID) }
        }
        .disabled(isBusy)
        .padding(22)
        .panel(theme.night.opacity(0.88), cornerRadius: 28)
        .overlay {
            RoundedRectangle(cornerRadius: 28, style: .continuous).strokeBorder(theme.accent.opacity(0.5), lineWidth: 2)
        }
        .frame(maxWidth: 440)
    }

    @ViewBuilder
    private var fields: some View {
        if isCreating {
            FieldFrame(label: "Tu nombre", isFocused: focus == .name) {
                TextField("Tu nombre", text: $name, prompt: Text(""))
                    .accessibilityLabel("Tu nombre")
                    .textContentType(.name)
                    .submitLabel(.next)
                    .focused($focus, equals: .name)
                    .onSubmit { focus = .email }
            }
        }
        FieldFrame(label: "Correo", isFocused: focus == .email) {
            TextField("Correo", text: $email, prompt: Text(""))
                .accessibilityLabel("Correo")
                .textContentType(.username)
                .keyboardType(.emailAddress)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.next)
                .focused($focus, equals: .email)
                .onSubmit { focus = .password }
        }
        FieldFrame(label: "Contraseña", isFocused: focus == .password) {
            HStack {
                Group {
                    if showsPassword {
                        TextField("Contraseña", text: $password, prompt: Text(""))
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                    } else {
                        SecureField("Contraseña", text: $password, prompt: Text(""))
                    }
                }
                .accessibilityLabel("Contraseña")
                .textContentType(isCreating ? .newPassword : .password)
                .submitLabel(.go)
                .focused($focus, equals: .password)
                .onSubmit { submit() }
                Button(showsPassword ? "Ocultar" : "Ver") { showsPassword.toggle() }
                    .koraFont(14, weight: 700, .system)
                    .foregroundStyle(theme.accentSoft)
            }
        }
    }

    @ViewBuilder
    private var message: some View {
        switch notice {
        case .problem(let text): Text(text).koraFont(14, .system).foregroundStyle(Color.danger)
        case .news(let text): Text(text).koraFont(14, .system).foregroundStyle(Color.jade)
        case nil: EmptyView()
        }
    }

    private func googleButton(_ clientID: String) -> some View {
        Button { signInWithGoogle(clientID) } label: {
            HStack(spacing: 10) {
                Text("G").koraFont(20, weight: 800, .system).foregroundStyle(Color(0x4285F4)).accessibilityHidden(true)
                Text("Continuar con Google").koraFont(17).foregroundStyle(Color.ink)
            }
            .frame(maxWidth: .infinity, minHeight: 52)
            .contentShape(Rectangle())
            .overlay { RoundedRectangle(cornerRadius: 18, style: .continuous).strokeBorder(Color.ink.opacity(0.5)) }
        }
    }

    // MARK: Acciones

    private var cleanEmail: String { email.trimmingCharacters(in: .whitespacesAndNewlines) }
    private var cleanName: String { name.trimmingCharacters(in: .whitespacesAndNewlines) }

    private func submit() {
        if cleanEmail.isEmpty || password.isEmpty {
            notice = .problem("Escribe tu correo y tu contraseña.")
        } else if isCreating, cleanName.isEmpty {
            notice = .problem("Escribe tu nombre.")
        } else {
            run {
                if isCreating {
                    enter(try await auth.signUp(name: cleanName, email: cleanEmail, password: password))
                } else {
                    enter(try await auth.signIn(email: cleanEmail, password: password))
                }
            }
        }
    }

    private func resetPassword() {
        guard !cleanEmail.isEmpty else {
            notice = .problem("Escribe tu correo para recuperar la contraseña.")
            return
        }
        run {
            try await auth.sendPasswordReset(email: cleanEmail)
            notice = .news("Te enviamos un correo para cambiar la contraseña.")
        }
    }

    private func signInWithGoogle(_ clientID: String) {
        run {
            let google = GoogleSignIn(clientID: clientID)
            let answer = try await webAuthenticationSession.authenticate(
                using: google.url, callbackURLScheme: google.scheme
            )
            enter(try await auth.signIn(googleToken: google.token(from: answer)))
        }
    }

    /// Hace algo con la cuenta. Mientras tanto no deja tocar nada y, si falla, dice por qué.
    private func run(_ action: @escaping @MainActor () async throws -> Void) {
        focus = nil
        isBusy = true
        notice = nil
        Task {
            do {
                try await action()
            } catch let error as ASWebAuthenticationSessionError where error.code == .canceledLogin {
                // Cerró la página de Google
            } catch {
                notice = .problem(error.localizedDescription)
            }
            isBusy = false
        }
    }
}
