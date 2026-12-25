import SwiftUI

@main
struct KoraApp: App {
    @StateObject private var app = AppModel()

    var body: some Scene {
        WindowGroup {
            Group {
                if let user = app.user {
                    MainView(model: user, signOut: { app.signOut() }).id(user.session.uid)
                } else {
                    LoginScreen(auth: app.auth, googleClientID: app.googleClientID, enter: { app.open($0) })
                }
            }
            .preferredColorScheme(.dark)
            .limitedTextSize()
        }
    }
}
