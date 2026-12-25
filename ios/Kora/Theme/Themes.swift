import SwiftUI

// Los mismos temas de Android (KoraThemes.kt y KoraThemesExtra.kt). Para agregar uno hay que ponerlo en ambos lados.

extension KoraTheme {
    static let all: [KoraTheme] = [
        .bosque, .oceano, .desierto, .amazonas,
        .artico, .bosqueJapones, .pantano, .sabana, .pradera,
        .altaMontana, .cuevas, .volcan, .arrecife, .riosYLagos,
    ]

    /// Su pareja (los búhos) y su paseante (el pudú) tienen movimientos propios: ver `Owls` y `Pudu`.
    static let bosque = KoraTheme(
        id: "bosque",
        name: "Bosque",
        phrase: "Un bosque mágico lleno",
        palette: Palette(
            night: 0x120B1F, panel: 0x1A1433, accent: 0xA855F7, accentSoft: 0xD8B4FE,
            topBar: [0x1A112A, 0x3A1A52, 0x581C87],
            primary: 0x5E8C3A, primaryShadow: 0x34521F,
            secondary: 0x8A5A3B, secondaryShadow: 0x55361F,
            bubble: 0xC9B8FF, glow: 0xFFD166
        ),
        scenes: [
            Backdrop(name: "Bosque mágico", image: "fondo_bosque_0"),
            Backdrop(name: "Copas frondosas", image: "fondo_bosque_1"),
            Backdrop(name: "Bosque cálido", image: "fondo_bosque_2"),
            Backdrop(name: "Muro de helechos", image: "fondo_bosque_3"),
        ],
        sky: "fondo_cielo",
        stars: .behindScene,
        roots: "fondo_raices",
        stage: Stage(image: "deco_tronco_1", surface: 0.17),
        branch: Branch(image: "fondo_rama", perch: UnitPoint(x: 0.62, y: 0.5)),
        leftPlants: "fondo_hojas_izq",
        rightPlants: "fondo_hojas_der",
        flyer: Flyer(image: "animal_polilla_azul", width: 48, height: 0.3, style: .flutter),
        frames: ["ramitas", "hongos", "helechos", "bellotas", "noche"],
        backgrounds: ["hojas", "bosque", "noche", "suelo"],
        frameMap: [
            "conchas": "hongos", "olas": "ramitas", "cactus": "hongos", "dunas": "noche"
        ],
        backgroundMap: [
            "burbujas": "hojas", "arena": "suelo", "estrellas": "noche", "dunas": "suelo"
        ]
    )

    static let oceano = KoraTheme(
        id: "oceano",
        name: "Océano",
        phrase: "Un océano mágico lleno",
        palette: Palette(
            night: 0x041A2C, panel: 0x082A44, accent: 0x2EC4D6, accentSoft: 0x9BE7F0,
            topBar: [0x041A2C, 0x0A3A5C, 0x0E7490],
            primary: 0x1E9AA8, primaryShadow: 0x0E5A66,
            secondary: 0xE0735A, secondaryShadow: 0x9A4433,
            bubble: 0xA5F3FC, glow: 0xBFF6FF
        ),
        scenes: [Backdrop(name: "Fondo marino", image: "oc_escena")],
        isUnderwater: true,
        stage: Stage(image: "oc_roca", surface: 0.3),
        branch: Branch(image: "oc_rama", perch: UnitPoint(x: 0.62, y: 0.44)),
        leftPlants: "oc_algas_izq",
        rightPlants: "oc_algas_der",
        pair: Pair(
            big: "oc_caballito", bigHeight: 66, baby: "oc_caballito_bebe", babyHeight: 44, offset: 4, spins: true
        ),
        walker: Walker(image: "oc_cangrejo", width: 70, facesLeft: nil, trailing: 96, bottom: 18),
        flyer: Flyer(image: "oc_pez", width: 54, height: 0.34, style: .swim),
        frames: ["conchas", "olas"],
        backgrounds: ["burbujas", "arena"],
        frameMap: [
            "ramitas": "olas", "helechos": "olas", "noche": "olas", "hongos": "conchas", "bellotas": "conchas",
            "cactus": "conchas", "dunas": "olas"
        ],
        backgroundMap: [
            "hojas": "burbujas", "noche": "burbujas", "bosque": "arena", "suelo": "arena", "estrellas": "burbujas",
            "dunas": "arena"
        ]
    )

    static let desierto = KoraTheme(
        id: "desierto",
        name: "Desierto",
        phrase: "Un desierto mágico lleno",
        palette: Palette(
            night: 0x1A1030, panel: 0x241634, accent: 0xF2A65A, accentSoft: 0xFFD8A8,
            topBar: [0x1A1030, 0x3A2050, 0x8A4A3A],
            primary: 0xD9822B, primaryShadow: 0x8A4F16,
            secondary: 0x7A5BA8, secondaryShadow: 0x4A3570,
            bubble: 0xFFE0B0, glow: 0xFFD166
        ),
        scenes: [Backdrop(name: "Noche en el desierto", image: "de_escena")],
        stars: .overScene,
        stage: Stage(image: "de_roca", surface: 0.14),
        branch: Branch(image: "de_rama", perch: UnitPoint(x: 0.68, y: 0.52)),
        leftPlants: "de_plantas_izq",
        rightPlants: "de_plantas_der",
        pair: Pair(
            big: "de_lechuza", bigHeight: 62, baby: "de_lechuza_bebe", babyHeight: 40, offset: 4
        ),
        walker: Walker(image: "de_zorro", width: 92, trailing: 90),
        flyer: Flyer(image: "de_murcielago", width: 56, height: 0.24),
        frames: ["cactus", "dunas"],
        backgrounds: ["estrellas", "dunas"],
        frameMap: [
            "ramitas": "cactus", "hongos": "cactus", "helechos": "cactus", "bellotas": "cactus", "noche": "dunas",
            "conchas": "cactus", "olas": "dunas"
        ],
        backgroundMap: [
            "hojas": "estrellas", "noche": "estrellas", "burbujas": "estrellas", "bosque": "dunas", "suelo": "dunas",
            "arena": "dunas"
        ]
    )

    static let amazonas = KoraTheme(
        id: "amazonas",
        name: "Amazonas",
        phrase: "Una selva mágica llena",
        palette: Palette(
            night: 0x0B1F14, panel: 0x102A1C, accent: 0x7BD15A, accentSoft: 0xC6F0A8,
            topBar: [0x0B1F14, 0x163D24, 0x2F6B2E],
            primary: 0x3E9B4F, primaryShadow: 0x1F5A2A,
            secondary: 0xE0673A, secondaryShadow: 0x93391B,
            bubble: 0xD6F5B8, glow: 0xFFE27A
        ),
        scenes: [Backdrop(name: "Selva del Amazonas", image: "am_escena")],
        stage: Stage(image: "am_roca", surface: 0.16),
        branch: Branch(image: "am_rama", perch: UnitPoint(x: 0.55, y: 0.42)),
        leftPlants: "am_plantas_izq",
        rightPlants: "am_plantas_der",
        pair: Pair(
            big: "am_tucan", bigHeight: 60, baby: "am_tucan_joven", babyHeight: 50
        ),
        walker: Walker(image: "am_capibara", width: 96),
        flyer: Flyer(image: "am_guacamayo", width: 58, height: 0.28),
        frames: ["lianas", "tropical"],
        backgrounds: ["tropical", "selva"],
        frameMap: [
            "ramitas": "lianas", "helechos": "tropical", "hongos": "tropical", "bellotas": "lianas", "noche": "lianas"
        ],
        backgroundMap: [
            "hojas": "tropical", "bosque": "selva", "suelo": "selva", "noche": "tropical"
        ]
    )

    static let artico = KoraTheme(
        id: "artico",
        name: "Ártico",
        phrase: "Un ártico mágico lleno",
        palette: Palette(
            night: 0x0A1733, panel: 0x122448, accent: 0x6FD3F2, accentSoft: 0xC5EEFB,
            topBar: [0x0A1733, 0x173A66, 0x2A7F9E],
            primary: 0x2F8FC4, primaryShadow: 0x1A5578,
            secondary: 0x7C6BC4, secondaryShadow: 0x483B80,
            bubble: 0xCFEFFF, glow: 0xE3F6FF
        ),
        scenes: [Backdrop(name: "Noche ártica", image: "ar_escena")],
        stars: .overScene,
        stage: Stage(image: "ar_roca", surface: 0.13),
        branch: Branch(image: "ar_rama", perch: UnitPoint(x: 0.605, y: 0.505)),
        leftPlants: "ar_plantas_izq",
        rightPlants: "ar_plantas_der",
        pair: Pair(
            big: "ar_grande", bigHeight: 62, baby: "ar_cria", babyHeight: 48, offset: -16
        ),
        walker: Walker(image: "ar_andante", width: 94),
        flyer: Flyer(image: "ar_volador", width: 60, height: 0.24),
        frames: ["hielo", "aurora"],
        backgrounds: ["copos", "nieve"]
    )

    static let bosqueJapones = KoraTheme(
        id: "japon",
        name: "Bosque japonés",
        phrase: "Un bosque japonés mágico lleno",
        palette: Palette(
            night: 0x1D1026, panel: 0x2A1836, accent: 0xF48FB1, accentSoft: 0xFFD0DF,
            topBar: [0x1D1026, 0x4A1F42, 0xA23B5F],
            primary: 0xD4587F, primaryShadow: 0x8A2F4D,
            secondary: 0x5E8F5A, secondaryShadow: 0x365A34,
            bubble: 0xFFD9E6, glow: 0xFFD9A0
        ),
        scenes: [Backdrop(name: "Noche de cerezos", image: "jp_escena")],
        stage: Stage(image: "jp_roca", surface: 0.38),
        branch: Branch(image: "jp_rama", perch: UnitPoint(x: 0.56, y: 0.475)),
        leftPlants: "jp_plantas_izq",
        rightPlants: "jp_plantas_der",
        pair: Pair(
            big: "jp_grande", bigHeight: 60, baby: "jp_cria", babyHeight: 46
        ),
        walker: Walker(image: "jp_andante", width: 102),
        flyer: Flyer(image: "jp_volador", width: 60, height: 0.26),
        frames: ["sakura", "bambu"],
        backgrounds: ["petalos", "jardin"]
    )

    static let pantano = KoraTheme(
        id: "pantano",
        name: "Pantano",
        phrase: "Un pantano mágico lleno",
        palette: Palette(
            night: 0x0F1D1A, panel: 0x162A26, accent: 0x9CCB5A, accentSoft: 0xD9EFB5,
            topBar: [0x0F1D1A, 0x1F3D33, 0x4A6B2E],
            primary: 0x3F8F78, primaryShadow: 0x225446,
            secondary: 0x9A5F8F, secondaryShadow: 0x5E3657,
            bubble: 0xD9F5C8, glow: 0xE8F27A
        ),
        scenes: [Backdrop(name: "Pantano al anochecer", image: "pa_escena")],
        stage: Stage(image: "pa_roca", surface: 0.18),
        branch: Branch(image: "pa_rama", perch: UnitPoint(x: 0.55, y: 0.42)),
        leftPlants: "pa_plantas_izq",
        rightPlants: "pa_plantas_der",
        pair: Pair(
            big: "pa_grande", bigHeight: 60, baby: "pa_cria", babyHeight: 46
        ),
        walker: Walker(image: "pa_andante", width: 118),
        flyer: Flyer(image: "pa_volador", width: 60, height: 0.34, style: .swim),
        frames: ["juncos", "nenufares"],
        backgrounds: ["lirios", "charca"]
    )

    static let sabana = KoraTheme(
        id: "sabana",
        name: "Sabana",
        phrase: "Una sabana mágica llena",
        palette: Palette(
            night: 0x2A1420, panel: 0x3A1C2A, accent: 0xF5B041, accentSoft: 0xFFE0A3,
            topBar: [0x2A1420, 0x5C2436, 0xB8562E],
            primary: 0xC05A32, primaryShadow: 0x7A341A,
            secondary: 0x7F8B3A, secondaryShadow: 0x4C5420,
            bubble: 0xFFE3B0, glow: 0xFFD27A
        ),
        scenes: [Backdrop(name: "Atardecer en la sabana", image: "sa_escena")],
        stage: Stage(image: "sa_roca", surface: 0.2),
        branch: Branch(image: "sa_rama", perch: UnitPoint(x: 0.59, y: 0.535)),
        leftPlants: "sa_plantas_izq",
        rightPlants: "sa_plantas_der",
        pair: Pair(
            big: "sa_grande", bigHeight: 57, baby: "sa_cria", babyHeight: 47
        ),
        walker: Walker(image: "sa_andante", width: 104),
        flyer: Flyer(image: "sa_volador", width: 66, height: 0.26),
        frames: ["acacias", "cebra"],
        backgrounds: ["huellas", "pastizal"]
    )

    static let pradera = KoraTheme(
        id: "pradera",
        name: "Pradera",
        phrase: "Una pradera mágica llena",
        palette: Palette(
            night: 0x14203A, panel: 0x1D2E4E, accent: 0xFFD54F, accentSoft: 0xFFEFB0,
            topBar: [0x14203A, 0x2A4A6B, 0x4C8A4A],
            primary: 0x5BA046, primaryShadow: 0x346327,
            secondary: 0xD9534A, secondaryShadow: 0x8E2F29,
            bubble: 0xFFF3C4, glow: 0xFFF0A0
        ),
        scenes: [Backdrop(name: "Pradera en flor", image: "pr_escena")],
        stage: Stage(image: "pr_roca", surface: 0.13),
        branch: Branch(image: "pr_rama", perch: UnitPoint(x: 0.585, y: 0.55)),
        leftPlants: "pr_plantas_izq",
        rightPlants: "pr_plantas_der",
        pair: Pair(
            big: "pr_grande", bigHeight: 60, baby: "pr_cria", babyHeight: 46
        ),
        walker: Walker(image: "pr_andante", width: 84),
        flyer: Flyer(image: "pr_volador", width: 56, height: 0.34, style: .swim),
        frames: ["margaritas", "amapolas"],
        backgrounds: ["florecitas", "prado"]
    )

    static let altaMontana = KoraTheme(
        id: "montana",
        name: "Alta montaña",
        phrase: "Una montaña mágica llena",
        palette: Palette(
            night: 0x171A38, panel: 0x222650, accent: 0xFF9EAA, accentSoft: 0xFFD6DB,
            topBar: [0x171A38, 0x383B78, 0xB0608A],
            primary: 0x5F7FC4, primaryShadow: 0x364C80,
            secondary: 0xC2607F, secondaryShadow: 0x7C3549,
            bubble: 0xFFE1E6, glow: 0xFFE9C9
        ),
        scenes: [Backdrop(name: "Amanecer en la cordillera", image: "mo_escena")],
        stars: .overScene,
        stage: Stage(image: "mo_roca", surface: 0.13),
        branch: Branch(image: "mo_rama", perch: UnitPoint(x: 0.6, y: 0.55)),
        leftPlants: "mo_plantas_izq",
        rightPlants: "mo_plantas_der",
        pair: Pair(
            big: "mo_grande", bigHeight: 66, baby: "mo_cria", babyHeight: 52
        ),
        walker: Walker(image: "mo_andante", width: 90),
        flyer: Flyer(image: "mo_volador", width: 58, height: 0.22),
        frames: ["cumbres", "lupinos"],
        backgrounds: ["nubecitas", "cordillera"]
    )

    static let cuevas = KoraTheme(
        id: "cueva",
        name: "Cuevas",
        phrase: "Una cueva mágica llena",
        palette: Palette(
            night: 0x120A2A, panel: 0x1C1240, accent: 0x4DE0D0, accentSoft: 0xB5F5EE,
            topBar: [0x120A2A, 0x2C1A5E, 0x256F86],
            primary: 0x7A4FD0, primaryShadow: 0x472A82,
            secondary: 0x1F9A94, secondaryShadow: 0x0F5B57,
            bubble: 0xD0C4FF, glow: 0x7CF5E6
        ),
        scenes: [Backdrop(name: "Cueva de cristales", image: "cu_escena")],
        stage: Stage(image: "cu_roca", surface: 0.22),
        branch: Branch(image: "cu_rama", perch: UnitPoint(x: 0.6, y: 0.366)),
        leftPlants: "cu_plantas_izq",
        rightPlants: "cu_plantas_der",
        pair: Pair(
            big: "cu_grande", bigHeight: 66, baby: "cu_cria", babyHeight: 50
        ),
        walker: Walker(image: "cu_andante", width: 94),
        flyer: Flyer(image: "cu_volador", width: 60, height: 0.32, style: .swim),
        frames: ["cristales", "setas"],
        backgrounds: ["gemas", "gruta"]
    )

    static let volcan = KoraTheme(
        id: "volcan",
        name: "Volcán",
        phrase: "Un volcán mágico lleno",
        palette: Palette(
            night: 0x230B12, panel: 0x33121A, accent: 0xFF8A3D, accentSoft: 0xFFCFA6,
            topBar: [0x230B12, 0x541A1E, 0xB23A1E],
            primary: 0xD0442A, primaryShadow: 0x842313,
            secondary: 0x2F8577, secondaryShadow: 0x184E45,
            bubble: 0xFFD2B0, glow: 0xFFA64D
        ),
        scenes: [Backdrop(name: "Tierra de volcanes", image: "vo_escena")],
        stage: Stage(image: "vo_roca", surface: 0.05),
        branch: Branch(image: "vo_rama", perch: UnitPoint(x: 0.6, y: 0.285)),
        leftPlants: "vo_plantas_izq",
        rightPlants: "vo_plantas_der",
        pair: Pair(
            big: "vo_grande", bigHeight: 56, baby: "vo_cria", babyHeight: 43, offset: -18
        ),
        walker: Walker(image: "vo_andante", width: 108),
        flyer: Flyer(image: "vo_volador", width: 66, height: 0.26),
        frames: ["lava", "fuego"],
        backgrounds: ["chispas", "volcanes"]
    )

    static let arrecife = KoraTheme(
        id: "arrecife",
        name: "Arrecife",
        phrase: "Un arrecife mágico lleno",
        palette: Palette(
            night: 0x06243F, panel: 0x0C335A, accent: 0xFF7FB0, accentSoft: 0xFFC7DD,
            topBar: [0x06243F, 0x0E5A86, 0xC2487F],
            primary: 0xE0568C, primaryShadow: 0x93305A,
            secondary: 0x1E9BC4, secondaryShadow: 0x0F5E7A,
            bubble: 0xBDF3FF, glow: 0xFFF0C2
        ),
        scenes: [Backdrop(name: "Arrecife de coral", image: "co_escena")],
        isUnderwater: true,
        stage: Stage(image: "co_roca", surface: 0.1),
        branch: Branch(image: "co_rama", perch: UnitPoint(x: 0.62, y: 0.29)),
        leftPlants: "co_plantas_izq",
        rightPlants: "co_plantas_der",
        pair: Pair(
            big: "co_grande", bigHeight: 54, baby: "co_cria", babyHeight: 40, offset: -8, spins: true
        ),
        walker: Walker(image: "co_andante", width: 96),
        flyer: Flyer(image: "co_volador", width: 68, height: 0.32, style: .swim),
        frames: ["corales", "anemonas"],
        backgrounds: ["coralitos", "arrecife"]
    )

    static let riosYLagos = KoraTheme(
        id: "rios",
        name: "Ríos y lagos",
        phrase: "Un río mágico lleno",
        palette: Palette(
            night: 0x0B2530, panel: 0x123543, accent: 0xFFB866, accentSoft: 0xFFE2BD,
            topBar: [0x0B2530, 0x175061, 0x2F8F8A],
            primary: 0x3F8FD0, primaryShadow: 0x23578A,
            secondary: 0xD97F34, secondaryShadow: 0x8F4F1A,
            bubble: 0xCBF2F0, glow: 0xE9FFD9
        ),
        scenes: [Backdrop(name: "Lago con cascadas", image: "ri_escena")],
        stage: Stage(image: "ri_roca", surface: 0.3),
        branch: Branch(image: "ri_rama", perch: UnitPoint(x: 0.63, y: 0.12)),
        leftPlants: "ri_plantas_izq",
        rightPlants: "ri_plantas_der",
        pair: Pair(
            big: "ri_grande", bigHeight: 62, baby: "ri_cria", babyHeight: 48
        ),
        walker: Walker(image: "ri_andante", width: 110),
        flyer: Flyer(image: "ri_volador", width: 60, height: 0.28),
        frames: ["sauce", "guijarros"],
        backgrounds: ["gotitas", "orilla"]
    )
}
