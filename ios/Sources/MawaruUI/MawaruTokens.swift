// 生成ファイル。直接編集せず tokens/tokens.json を編集して node scripts/build-tokens.mjs を実行する。
import SwiftUI

public enum MawaruTokens {
    public enum Color {
        public static let frame = SwiftUI.Color(light: (0.941, 0.941, 0.933), dark: (0.043, 0.043, 0.043))
        public static let panel = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.086, 0.086, 0.086))
        public static let raised = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.118, 0.118, 0.114))
        public static let fill = SwiftUI.Color(light: (0.949, 0.949, 0.941), dark: (0.149, 0.149, 0.145))
        public static let ink = SwiftUI.Color(light: (0.067, 0.067, 0.067), dark: (0.949, 0.949, 0.937))
        public static let inkSub = SwiftUI.Color(light: (0.420, 0.420, 0.408), dark: (0.612, 0.612, 0.592))
        public static let inkFaint = SwiftUI.Color(light: (0.710, 0.710, 0.690), dark: (0.353, 0.353, 0.341))
        public static let accent = SwiftUI.Color(light: (0.184, 0.357, 0.918), dark: (0.490, 0.608, 1.000))
        public static let danger = SwiftUI.Color(light: (0.847, 0.271, 0.180), dark: (1.000, 0.478, 0.384))
        public static let inverse = SwiftUI.Color(light: (0.067, 0.067, 0.067), dark: (0.949, 0.949, 0.937))
        public static let onInverse = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.067, 0.067, 0.067))
    }
    public static let scrimOpacityLight: Double = 0.16
    public static let scrimOpacityDark: Double = 0.48
    public enum Radius {
        public static let panel: CGFloat = 24
        public static let sheet: CGFloat = 28
        public static let dialog: CGFloat = 28
        public static let menu: CGFloat = 16
        public static let toast: CGFloat = 16
        public static let field: CGFloat = 24
        public static let row: CGFloat = 16
        public static let full: CGFloat = 999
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
}

extension SwiftUI.Color {
    init(light: (Double, Double, Double), dark: (Double, Double, Double)) {
        self.init(UIColor { $0.userInterfaceStyle == .dark
            ? UIColor(red: dark.0, green: dark.1, blue: dark.2, alpha: 1)
            : UIColor(red: light.0, green: light.1, blue: light.2, alpha: 1) })
    }
}
