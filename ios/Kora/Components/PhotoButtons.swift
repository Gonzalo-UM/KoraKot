import PhotosUI
import SwiftUI

/// Botones para poner una foto, con la cámara o desde la galería. La entregan ya achicada, como data URL.
struct PhotoButtons: View {
    let choose: (String) -> Void
    @State private var isCameraOpen = false
    @State private var pickedItem: PhotosPickerItem?

    var body: some View {
        HStack(spacing: 8) {
            // El simulador y algunos equipos no tienen cámara
            if UIImagePickerController.isSourceTypeAvailable(.camera) {
                Button("📷 Tomar foto") { isCameraOpen = true }.buttonStyle(PillButtonStyle())
            }
            PhotosPicker(selection: $pickedItem, matching: .images) { Text("🖼️ Galería") }
                .buttonStyle(PillButtonStyle.quiet)
        }
        .fullScreenCover(isPresented: $isCameraOpen) {
            Camera { deliver($0) }.ignoresSafeArea()
        }
        .onChange(of: pickedItem) { item in
            guard let item else { return }
            pickedItem = nil
            Task {
                if let data = try? await item.loadTransferable(type: Data.self), let photo = UIImage(data: data) { deliver(photo) }
            }
        }
    }

    private func deliver(_ photo: UIImage) {
        Task {
            let small = await Task.detached(priority: .userInitiated) { CardPhoto.dataURL(from: photo) }.value
            if let small { choose(small) }
        }
    }
}

/// La cámara del sistema.
private struct Camera: UIViewControllerRepresentable {
    let take: (UIImage) -> Void
    @Environment(\.dismiss) private var dismiss

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let camera = UIImagePickerController()
        camera.sourceType = .camera
        camera.delegate = context.coordinator
        return camera
    }

    func updateUIViewController(_ camera: UIImagePickerController, context: Context) {}

    func makeCoordinator() -> Coordinator {
        Coordinator(camera: self)
    }

    final class Coordinator: NSObject, UINavigationControllerDelegate, UIImagePickerControllerDelegate {
        private let camera: Camera

        init(camera: Camera) {
            self.camera = camera
        }

        func imagePickerController(
            _ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]
        ) {
            if let photo = info[.originalImage] as? UIImage { camera.take(photo) }
            camera.dismiss()
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            camera.dismiss()
        }
    }
}
