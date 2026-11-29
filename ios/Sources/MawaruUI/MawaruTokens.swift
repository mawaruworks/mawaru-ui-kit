// 生成ファイル。直接編集せず tokens/tokens.json を編集して node scripts/build-tokens.mjs を実行する。
import SwiftUI

public enum MawaruTokens {
    public enum Color {
        public static let frame = SwiftUI.Color(light: (0.941, 0.941, 0.941), dark: (0.122, 0.122, 0.122))
        public static let panel = SwiftUI.Color(light: (0.941, 0.941, 0.941), dark: (0.122, 0.122, 0.122))
        public static let card = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.224, 0.224, 0.224))
        public static let raised = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.165, 0.165, 0.165))
        public static let fill = SwiftUI.Color(light: (0.890, 0.890, 0.890), dark: (0.208, 0.208, 0.208))
        public static let track = SwiftUI.Color(light: (0.780, 0.780, 0.780), dark: (0.369, 0.369, 0.369))
        public static let field = SwiftUI.Color(light: (0.890, 0.890, 0.890), dark: (0.259, 0.259, 0.259))
        public static let thumb = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.369, 0.369, 0.369))
        public static let ink = SwiftUI.Color(light: (0.122, 0.122, 0.122), dark: (0.886, 0.886, 0.886))
        public static let inkSub = SwiftUI.Color(light: (0.278, 0.278, 0.278), dark: (0.776, 0.776, 0.776))
        public static let inkFaint = SwiftUI.Color(light: (0.561, 0.561, 0.561), dark: (0.557, 0.557, 0.557))
        public static let grabber = SwiftUI.Color(light: (0.773, 0.773, 0.780), dark: (0.392, 0.392, 0.404))
        public static let accent = SwiftUI.Color(light: (0.184, 0.357, 0.918), dark: (0.490, 0.608, 1.000))
        public static let danger = SwiftUI.Color(light: (0.753, 0.224, 0.169), dark: (1.000, 0.478, 0.384))
        public static let inverse = SwiftUI.Color(light: (0.188, 0.188, 0.188), dark: (0.886, 0.886, 0.886))
        public static let onInverse = SwiftUI.Color(light: (0.949, 0.949, 0.949), dark: (0.188, 0.188, 0.188))
        public static let inverseAccent = SwiftUI.Color(light: (0.659, 0.753, 1.000), dark: (0.145, 0.286, 0.788))
    }
    public static let scrimOpacityLight: Double = 0.16
    public static let scrimOpacityDark: Double = 0.48
    public enum Radius {
        public static let panel: CGFloat = 24
        public static let sheet: CGFloat = 38
        public static let dialog: CGFloat = 28
        public static let menu: CGFloat = 24
        public static let menuItem: CGFloat = 16
        public static let wheelBand: CGFloat = 8
        public static let toast: CGFloat = 16
        public static let field: CGFloat = 24
        public static let row: CGFloat = 16
        public static let full: CGFloat = 999
        public static let group: CGFloat = 20
        public static let groupInner: CGFloat = 4
    }
    public enum Space {
        public static let xs: CGFloat = 4
        public static let s: CGFloat = 8
        public static let m: CGFloat = 12
        public static let l: CGFloat = 16
        public static let xl: CGFloat = 24
        public static let xxl: CGFloat = 32
        public static let xxxl: CGFloat = 48
    }
    public enum Spring {
        public static let spatialFast = Animation.spring(response: 0.168, dampingFraction: 0.9)
        public static let spatialDefault = Animation.spring(response: 0.237, dampingFraction: 0.9)
        public static let spatialSlow = Animation.spring(response: 0.363, dampingFraction: 0.9)
        public static let effectsFast = Animation.spring(response: 0.102, dampingFraction: 1)
        public static let effectsDefault = Animation.spring(response: 0.157, dampingFraction: 1)
        public static let effectsSlow = Animation.spring(response: 0.222, dampingFraction: 1)
    }
    /// 影の層。SwiftUI の .shadow(radius:) は CSS のぼかしの半分なので blur / 2 にしてある
    public enum Shadow {
        public static let float: [(y: CGFloat, radius: CGFloat, light: Double, dark: Double)] = [(1, 1.5, 0.08, 0.4), (6, 10, 0.1, 0.45)]
        public static let overlay: [(y: CGFloat, radius: CGFloat, light: Double, dark: Double)] = [(2, 3, 0.05, 0.35), (12, 18, 0.14, 0.55)]
    }
}

extension SwiftUI.Color {
    init(light: (Double, Double, Double), dark: (Double, Double, Double)) {
        self.init(UIColor { $0.userInterfaceStyle == .dark
            ? UIColor(red: dark.0, green: dark.1, blue: dark.2, alpha: 1)
            : UIColor(red: light.0, green: light.1, blue: light.2, alpha: 1) })
    }
}
