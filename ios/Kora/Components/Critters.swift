import SwiftUI

// Los animales del Inicio. Todos reciben `startled`, la hora en que alguien los asustó por última vez.

/// Adulto y cría posados en la rama del título. Se mecen y, al asustarse, dan un saltito o una vuelta nadando.
struct PerchedPair: View {
    let pair: KoraTheme.Pair
    let startled: Double?

    var body: some View {
        Animated { time in
            HStack(alignment: .bottom, spacing: 2) {
                animal(pair.big, height: pair.bigHeight, sway: 1, jump: jump(at: time, delay: 0), at: time)
                animal(pair.baby, height: pair.babyHeight, sway: -1, jump: jump(at: time, delay: 0.18), at: time)
            }
        }
    }

    /// Avance del salto, de 0 a 1.
    private func jump(at time: Double?, delay: Double) -> Double {
        guard let time, let startled else { return 0 }
        return Motion.ease(Motion.progress(time, from: startled + delay, lasting: 1.5))
    }

    @ViewBuilder
    private func animal(_ image: String, height: CGFloat, sway side: Double, jump: Double, at time: Double?) -> some View {
        let sway = side * Motion.swing(time, from: -1, to: 1, duration: 2.2)
        let arc: CGFloat = sin(.pi * jump)
        let turn: CGFloat = sin(2 * .pi * jump)
        if pair.spins {
            ArtImage(name: image, height: height)
                .rotationEffect(.degrees(360 * jump + 4 * sway), anchor: UnitPoint(x: 0.5, y: 0.6))
                .offset(x: 16 * turn, y: -58 * arc)
        } else {
            ArtImage(name: image, height: height)
                .scaleEffect(x: 1, y: 1 + 0.08 * abs(turn), anchor: .bottom)
                .rotationEffect(.degrees(10 * sin(4 * .pi * jump) + 2 * sway), anchor: .bottom)
                .offset(y: -22 * abs(turn))
        }
    }
}

/// El búho y su cría, en la rama del tema Bosque. Al asustarse abren las alas, vuelan y vuelven a posarse.
struct Owls: View {
    let startled: Double?

    var body: some View {
        Animated { time in
            HStack(alignment: .bottom, spacing: 2) {
                Owl(
                    image: "owl_real_perch", height: 59, shoulder: 0.575, wing: 0x7A5C43, feathers: 0x4E3A2B, lift: 46,
                    elapsed: elapsed(at: time, delay: 0)
                )
                Owl(
                    image: "owl_baby_perch", height: 36, shoulder: 0.52, wing: 0xA27853, feathers: 0x6B4A30, lift: 30,
                    elapsed: elapsed(at: time, delay: 0.16)
                )
            }
        }
    }

    /// Segundos de vuelo; negativos si no están volando.
    private func elapsed(at time: Double?, delay: Double) -> Double {
        guard let time, let startled else { return -1 }
        return time - startled - delay
    }
}

private struct Owl: View {
    let image: String
    let height: CGFloat
    /// Altura del hombro, donde nace el ala, de 0 (arriba) a 1.
    let shoulder: CGFloat
    let wing: UInt32
    let feathers: UInt32
    /// Cuánto se eleva.
    let lift: CGFloat
    let elapsed: Double

    var body: some View {
        let open: CGFloat = Motion.envelope(elapsed, lasting: 2.2, ramp: 0.2)
        let up: CGFloat = Motion.ease(Motion.progress(elapsed, from: 0.16, lasting: 0.65))
        let down: CGFloat = Motion.ease(Motion.progress(elapsed, from: 1.16, lasting: 0.75))
        ArtImage(name: image, height: height)
            .background { if open > 0 { wings(open: open) } }
            .offset(y: lift * (down - up))
    }

    /// Las dos alas, por detrás del cuerpo: aletean y son mucho más anchas que el búho.
    private func wings(open: CGFloat) -> some View {
        let width = height * Art.aspect(image)
        let length = open * width * 1.05
        let flap: CGFloat = Motion.swing(elapsed, from: -14, to: 38, duration: 0.12)
        return Canvas { context, size in
            let shoulders = size.height / 2 + (shoulder - 0.5) * height
            for side: CGFloat in [-1, 1] {
                var place = context
                place.translateBy(x: size.width / 2 + side * width * 0.3, y: shoulders)
                place.rotate(by: .degrees(-flap * open * side))
                place.scaleBy(x: side * length, y: length)
                drawWing(in: place)
            }
        }
        .frame(width: width * 4, height: height * 3)
    }

    /// Un ala abierta hacia la derecha, con el hombro en el origen y de largo 1.
    private func drawWing(in context: GraphicsContext) {
        var outline = Path()
        outline.move(to: CGPoint(x: 0, y: -0.10))
        outline.addCurve(to: CGPoint(x: 1, y: -0.30), control1: CGPoint(x: 0.35, y: -0.45), control2: CGPoint(x: 0.85, y: -0.50))
        outline.addQuadCurve(to: CGPoint(x: 0.80, y: -0.12), control: CGPoint(x: 0.92, y: -0.05))
        outline.addQuadCurve(to: CGPoint(x: 0.58, y: -0.02), control: CGPoint(x: 0.72, y: 0.08))
        outline.addQuadCurve(to: CGPoint(x: 0.34, y: 0.06), control: CGPoint(x: 0.48, y: 0.16))
        outline.addQuadCurve(to: CGPoint(x: 0.05, y: 0.15), control: CGPoint(x: 0.22, y: 0.22))
        outline.closeSubpath()
        context.stroke(outline, with: .color(.cream), style: StrokeStyle(lineWidth: 0.1, lineJoin: .round))
        context.fill(outline, with: .color(Color(wing)))

        var lines = Path()
        for x: CGFloat in [0.38, 0.58, 0.78] {
            lines.move(to: CGPoint(x: x - 0.22, y: -0.24))
            lines.addLine(to: CGPoint(x: x, y: -0.02))
        }
        context.stroke(lines, with: .color(Color(feathers)), style: StrokeStyle(lineWidth: 0.035, lineCap: .round))
    }
}

/// Paseo de un animal: camina hacia la izquierda, descansa y vuelve. Si lo asustan, corre a la derecha y regresa.
private struct Stroll {
    struct Pose {
        var x: CGFloat = 0
        var facesLeft = true
        /// Vaivén de los pasos, de -1 a 1.
        var step = 0.0
        /// Segundos desde que comenzó la vuelta actual.
        var moment = 0.0
        /// 1 mientras huye.
        var hurry = 0.0
    }

    /// Cuánto se aleja al caminar y al huir.
    let distance, escape: CGFloat
    /// En qué segundo sale, en cuál vuelve y cuánto dura la vuelta completa.
    let leaves, returns, total: Double
    /// Cuánto dura cada caminata y cada par de pasos.
    let walk, stride: Double

    func pose(at time: Double?, startled: Double?) -> Pose {
        guard let time else { return Pose() }
        let moment = Motion.loop(time, duration: total) * total
        let going = moment - leaves, coming = moment - returns
        var pose = Pose(facesLeft: going >= 0 && coming < 0, step: steps(going) + steps(coming), moment: moment)
        let away: CGFloat = Motion.progress(going, lasting: walk) - Motion.progress(coming, lasting: walk)
        pose.x = -distance * away

        let fleeing = time - (startled ?? -.infinity)
        if (0..<1.4).contains(fleeing) {
            pose.hurry = Motion.envelope(fleeing, lasting: 1.4, ramp: 0.15)
            pose.facesLeft = fleeing > 0.5
            let gallop = sin(4 * .pi * fleeing / stride)
            pose.step += pose.hurry * (gallop - pose.step)
            let run: CGFloat = Motion.ease(fleeing / 0.5) - Motion.ease((fleeing - 0.5) / 0.9)
            pose.x += escape * run
        }
        return pose
    }

    private func steps(_ elapsed: Double) -> Double {
        Motion.envelope(elapsed, lasting: walk, ramp: 0.2) * sin(2 * .pi * elapsed / stride)
    }
}

/// Animal que pasea por el suelo. Si lo tocan, sale corriendo y vuelve.
struct GroundWalker: View {
    let walker: KoraTheme.Walker
    @State private var startled: Double?

    private static let stroll = Stroll(
        distance: 60, escape: 140, leaves: 1.8, returns: 5.5, total: 7.7, walk: 2.2, stride: 0.24
    )

    var body: some View {
        Animated { time in
            let pose = Self.stroll.pose(at: time, startled: startled)
            let isFlipped = walker.facesLeft.map { $0 != pose.facesLeft } ?? false
            ArtImage(name: walker.image, width: walker.width)
                .scaleEffect(x: isFlipped ? -1 : 1, y: 1)
                .rotationEffect(.degrees((walker.facesLeft == nil ? 5 : 2.5) * pose.step), anchor: .bottom)
                .offset(x: pose.x, y: -2 * abs(pose.step))
                .onTapGesture { startled = Motion.now }
        }
    }
}

/// Pudú del tema Bosque, armado por capas: mueve las patas al caminar y baja la cabeza para comer. Si lo tocan,
/// sale corriendo y vuelve.
struct Pudu: View {
    @State private var startled: Double?

    private static let stroll = Stroll(
        distance: 36, escape: 190, leaves: 5.1, returns: 11.3, total: 13.2, walk: 1.9, stride: 0.54
    )

    var body: some View {
        Animated { time in
            let pose = Self.stroll.pose(at: time, startled: startled)
            let bite = (grazing(pose.moment - 1.5) + grazing(pose.moment - 7.7)) * (1 - pose.hurry)
            layers(step: 18 * pose.step, head: -24 * bite)
                .frame(width: 112, height: 112 * 440 / 533)
                .rotationEffect(.degrees(-5 * bite), anchor: UnitPoint(x: 0.4, y: 0.93))
                .scaleEffect(x: pose.facesLeft ? 1 : -1, y: 1)
                .offset(x: pose.x, y: -2.5 * abs(pose.step))
                .contentShape(Rectangle())
                .onTapGesture { startled = Motion.now }
        }
    }

    /// Cabeza abajo (1) o arriba (0). Cada comida dura 2,65 segundos y da cinco mordiscos.
    private func grazing(_ elapsed: Double) -> Double {
        let nibble = Motion.swing(max(elapsed - 0.5, 0), from: 1, to: 0.82, duration: 0.17)
        return Motion.ease(Motion.envelope(elapsed, lasting: 2.65, ramp: 0.5)) * nibble
    }

    /// Los contornos van detrás de todo; cada uno se mueve con su pieza.
    private func layers(step: Double, head: Double) -> some View {
        ZStack {
            ForEach(["pudu_outline_", "pudu_"], id: \.self) { group in
                let isOutline = group == "pudu_outline_"
                if isOutline { layer("pudu_outline_body") }
                layer("\(group)leg_ff", angle: -step, pivot: UnitPoint(x: 0.472, y: 0.68))
                layer("\(group)leg_fb", angle: step, pivot: UnitPoint(x: 0.715, y: 0.68))
                if !isOutline { layer("pudu_body") }
                layer("\(group)leg_nf", angle: step, pivot: UnitPoint(x: 0.392, y: 0.66))
                layer("\(group)leg_nb", angle: -step, pivot: UnitPoint(x: 0.80, y: 0.52))
                layer("\(group)head", angle: head, pivot: UnitPoint(x: 0.36, y: 0.42))
            }
        }
    }

    private func layer(_ name: String, angle: Double = 0, pivot: UnitPoint = .center) -> some View {
        Image(art: name).resizable().rotationEffect(.degrees(angle), anchor: pivot).accessibilityHidden(true)
    }
}
