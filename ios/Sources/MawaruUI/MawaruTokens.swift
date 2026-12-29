// 生成ファイル。直接編集せず tokens/tokens.json を編集して node scripts/build-tokens.mjs を実行する。
import SwiftUI

public enum MawaruTokens {
    public enum Color {
        public static let frame = SwiftUI.Color(light: (0.949, 0.949, 0.969), dark: (0.110, 0.110, 0.118))
        public static let panel = SwiftUI.Color(light: (0.949, 0.949, 0.969), dark: (0.110, 0.110, 0.118))
        public static let card = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.220, 0.220, 0.231))
        public static let raised = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.165, 0.165, 0.176))
        public static let fill = SwiftUI.Color(light: (0.898, 0.898, 0.918), dark: (0.208, 0.208, 0.220))
        public static let track = SwiftUI.Color(light: (0.780, 0.780, 0.800), dark: (0.369, 0.369, 0.384))
        public static let field = SwiftUI.Color(light: (0.898, 0.898, 0.918), dark: (0.255, 0.255, 0.267))
        public static let thumb = SwiftUI.Color(light: (1.000, 1.000, 1.000), dark: (0.369, 0.369, 0.384))
        public static let ink = SwiftUI.Color(light: (0.118, 0.118, 0.129), dark: (0.886, 0.886, 0.902))
        public static let inkSub = SwiftUI.Color(light: (0.275, 0.275, 0.294), dark: (0.776, 0.776, 0.796))
        public static let inkFaint = SwiftUI.Color(light: (0.557, 0.557, 0.576), dark: (0.557, 0.557, 0.576))
        public static let grabber = SwiftUI.Color(light: (0.773, 0.773, 0.792), dark: (0.392, 0.392, 0.404))
        public static let accent = SwiftUI.Color(light: (0.184, 0.357, 0.918), dark: (0.490, 0.608, 1.000))
        public static let danger = SwiftUI.Color(light: (0.753, 0.224, 0.169), dark: (1.000, 0.478, 0.384))
        public static let inverse = SwiftUI.Color(light: (0.184, 0.184, 0.200), dark: (0.886, 0.886, 0.902))
        public static let onInverse = SwiftUI.Color(light: (0.949, 0.949, 0.969), dark: (0.184, 0.184, 0.200))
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
        public static let field: CGFloat = 999
        public static let row: CGFloat = 16
        public static let full: CGFloat = 999
        public static let group: CGFloat = 20
        public static let groupInner: CGFloat = 8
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
        public static let settleSheet = Animation.spring(response: 0.314, dampingFraction: 1)
    }
    /// 文字の段（字の大きさ・行の高さ・太さ）。行の高さは lineSpacing で行と行のあいだにだけ足す（spec 5.8 の Center＋Trim.Both と同じ）
    public enum TypeScale {
        public static let display = (size: CGFloat(28), line: CGFloat(36), weight: 700)
        public static let title = (size: CGFloat(22), line: CGFloat(28), weight: 600)
        public static let barTitle = (size: CGFloat(18), line: CGFloat(24), weight: 600)
        public static let body = (size: CGFloat(16), line: CGFloat(24), weight: 400)
        public static let label = (size: CGFloat(14), line: CGFloat(20), weight: 500)
        public static let caption = (size: CGFloat(12), line: CGFloat(16), weight: 400)
    }
    public enum Layout {
        public static let barHeight: CGFloat = 64
        public static let drawerWidth: CGFloat = 360
        public static let drawerPush: CGFloat = 0.82
        public static let dockTabHeight: CGFloat = 56
        public static let sheetHeaderHeight: CGFloat = 64
        public static let sheetInset: CGFloat = 0
        public static let iconButton: CGFloat = 44
        public static let iconButtonIcon: CGFloat = 24
        public static let iconButtonWide: CGFloat = 52
        public static let bpHeaderActions: CGFloat = 400
        public static let headerActionsCompactGap: CGFloat = 4
        public static let dialogButtonHeight: CGFloat = 48
        public static let menuWidth: CGFloat = 250
        public static let menuMinWidth: CGFloat = 160
        public static let menuItemHeight: CGFloat = 48
        public static let menuGroupGap: CGFloat = 8
        public static let wheelRow: CGFloat = 36
        public static let pill: CGFloat = 34
        public static let groupGap: CGFloat = 2
        public static let rowHeight: CGFloat = 56
        public static let rowHeightTwoLine: CGFloat = 72
        public static let scrubLabelHeight: CGFloat = 32
        public static let scrubLabelGap: CGFloat = 13
        public static let dockIndicatorWidth: CGFloat = 68
        public static let dockIndicatorHeight: CGFloat = 44
        public static let dockPadding: CGFloat = 8
        public static let backdropPeek: CGFloat = 12
        public static let largeTitleHeight: CGFloat = 88
        public static let buttonSmall: CGFloat = 32
        public static let buttonMedium: CGFloat = 44
        public static let buttonLarge: CGFloat = 52
        public static let fieldHeight: CGFloat = 52
        public static let buttonIcon: CGFloat = 20
        public static let fieldBorder: CGFloat = 1.5
        public static let keyboardGap: CGFloat = 16
        public static let chipHeight: CGFloat = 32
        public static let chipIcon: CGFloat = 18
        public static let segmentedHeight: CGFloat = 40
        public static let segmentedInset: CGFloat = 3
        public static let emptyIcon: CGFloat = 48
        public static let spinner: CGFloat = 32
        public static let spinnerSmall: CGFloat = 20
        public static let sliderLabelMin: CGFloat = 44
        public static let sliderGrab: CGFloat = 48
        public static let badgeInset: CGFloat = 6
        public static let badgeDrop: CGFloat = 8
        public static let avatarSmall: CGFloat = 32
        public static let avatar: CGFloat = 40
        public static let avatarLarge: CGFloat = 56
        public static let tabHeight: CGFloat = 48
        public static let tabIndicator: CGFloat = 3
        public static let fabMenuItem: CGFloat = 56
        public static let floatingDockHeight: CGFloat = 64
        public static let floatingDockItem: CGFloat = 48
        public static let floatingDockIndicator: CGFloat = 40
        public static let floatingDockPadding: CGFloat = 8
        public static let floatingDockGap: CGFloat = 8
        public static let floatingDockAction: CGFloat = 56
        public static let floatingDockMargin: CGFloat = 16
        public static let railWidth: CGFloat = 96
        public static let railItemPitch: CGFloat = 64
        public static let sidebarWidth: CGFloat = 280
        public static let listPaneWidth: CGFloat = 360
        public static let listPaneMin: CGFloat = 280
        public static let detailPaneMin: CGFloat = 320
        public static let paneHandleWidth: CGFloat = 24
        public static let sheetMaxWidth: CGFloat = 640
        public static let formSheetMargin: CGFloat = 48
        public static let undoMaxWidth: CGFloat = 560
        public static let feedMaxWidth: CGFloat = 640
        public static let bpMedium: CGFloat = 600
        public static let bpTwoPane: CGFloat = 720
        public static let bpExpanded: CGFloat = 840
        public static let bpLarge: CGFloat = 1200
        public static let bpExtraLarge: CGFloat = 1600
        public static let bpLowHeight: CGFloat = 480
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
