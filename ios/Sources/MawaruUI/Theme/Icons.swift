import SwiftUI

/*
 * アイコン：Tabler Icons（24 の座標、線の太さ 1.75、端と角が丸い）。SF Symbols は使わない。
 * データは Android 版と同じ（scripts/build-ios.mjs が MawaruIcons.kt から MawaruIcon.swift を作る）。
 * 色は foregroundStyle に従う。大きさは size（既定 24）。線の太さは大きさに合わせて伸び縮みする。
 */
public struct MawaruIconView: View {
    /// 線の太さ（24 の座標のうちの幅）。Allo の本文の太さに合わせる
    public static let stroke: CGFloat = 1.75

    let icon: MawaruIcon
    let size: CGFloat
    @Environment(\.layoutDirection) private var direction

    public init(_ icon: MawaruIcon, size: CGFloat = 24) {
        self.icon = icon
        self.size = size
    }

    public var body: some View {
        let shape = IconShape(icon: icon)
        Group {
            if icon.isFilled {
                shape.fill(style: FillStyle(eoFill: false))
            } else {
                shape.stroke(style: StrokeStyle(lineWidth: Self.stroke * size / 24, lineCap: .round, lineJoin: .round))
            }
        }
        .frame(width: size, height: size)
        .scaleEffect(x: icon.autoMirror && direction == .rightToLeft ? -1 : 1, y: 1)
        .accessibilityHidden(true)
    }
}

/// アイコンの形（24 の座標を枠の大きさに引き伸ばす）
public struct IconShape: Shape {
    public let icon: MawaruIcon
    public init(icon: MawaruIcon) { self.icon = icon }

    public func path(in rect: CGRect) -> Path {
        let base = SVGPathCache.path(for: icon)
        let s = min(rect.width, rect.height) / 24
        return base.applying(CGAffineTransform(a: s, b: 0, c: 0, d: s, tx: rect.minX, ty: rect.minY))
    }
}

enum SVGPathCache {
    nonisolated(unsafe) private static var cache: [MawaruIcon: Path] = [:]
    private static let lock = NSLock()

    static func path(for icon: MawaruIcon) -> Path {
        lock.lock(); defer { lock.unlock() }
        if let p = cache[icon] { return p }
        let p = SVGPath.parse(icon.pathData)
        cache[icon] = p
        return p
    }
}

/// SVG の d 属性を Path にする（M L H V C S Q T A Z と小文字の相対形）
enum SVGPath {
    static func parse(_ d: String) -> Path {
        var path = Path()
        var tokens = Tokenizer(d)
        var cmd: Character = "M"
        var cur = CGPoint.zero, start = CGPoint.zero
        var lastCtrl: CGPoint? = nil // S・T の折り返し用
        var lastCmd: Character = " "

        while let next = tokens.peek() {
            if case .command(let c) = next { cmd = c; _ = tokens.next() }
            let rel = cmd.isLowercase
            let up = Character(cmd.uppercased())
            func num() -> CGFloat { tokens.number() ?? 0 }
            func pt() -> CGPoint {
                let x = num(), y = num()
                return rel ? CGPoint(x: cur.x + x, y: cur.y + y) : CGPoint(x: x, y: y)
            }
            switch up {
            case "M":
                cur = pt(); start = cur; path.move(to: cur)
                // M のあとに続く座標は L として扱う
                cmd = rel ? "l" : "L"
                lastCtrl = nil
            case "L":
                cur = pt(); path.addLine(to: cur); lastCtrl = nil
            case "H":
                let x = num(); cur = CGPoint(x: rel ? cur.x + x : x, y: cur.y); path.addLine(to: cur); lastCtrl = nil
            case "V":
                let y = num(); cur = CGPoint(x: cur.x, y: rel ? cur.y + y : y); path.addLine(to: cur); lastCtrl = nil
            case "C":
                let c1 = pt(), c2 = pt(), e = pt()
                path.addCurve(to: e, control1: c1, control2: c2); cur = e; lastCtrl = c2
            case "S":
                let c1 = (lastCmd == "C" || lastCmd == "S") ? reflect(lastCtrl, cur) : cur
                let c2 = pt(), e = pt()
                path.addCurve(to: e, control1: c1, control2: c2); cur = e; lastCtrl = c2
            case "Q":
                let c = pt(), e = pt()
                path.addQuadCurve(to: e, control: c); cur = e; lastCtrl = c
            case "T":
                let c = (lastCmd == "Q" || lastCmd == "T") ? reflect(lastCtrl, cur) : cur
                let e = pt()
                path.addQuadCurve(to: e, control: c); cur = e; lastCtrl = c
            case "A":
                let rx = num(), ry = num(), rot = num()
                let large = tokens.flag(), sweep = tokens.flag()
                let e = pt()
                arc(&path, from: cur, to: e, rx: rx, ry: ry, angle: rot, large: large, sweep: sweep)
                cur = e; lastCtrl = nil
            case "Z":
                path.closeSubpath(); cur = start; lastCtrl = nil
            default:
                _ = tokens.next()
            }
            lastCmd = up
            if up == "Z", let n = tokens.peek(), case .number = n { cmd = rel ? "l" : "L" }
        }
        return path
    }

    private static func reflect(_ p: CGPoint?, _ about: CGPoint) -> CGPoint {
        guard let p else { return about }
        return CGPoint(x: 2 * about.x - p.x, y: 2 * about.y - p.y)
    }

    /// 楕円の弧を3次ベジエ曲線で近似する（SVG 仕様 F.6 の中心の求め方）
    private static func arc(_ path: inout Path, from p0: CGPoint, to p1: CGPoint, rx rxIn: CGFloat, ry ryIn: CGFloat, angle: CGFloat, large: Bool, sweep: Bool) {
        if p0 == p1 { return }
        var rx = abs(rxIn), ry = abs(ryIn)
        if rx == 0 || ry == 0 { path.addLine(to: p1); return }
        let phi = angle * .pi / 180
        let cosP = cos(phi), sinP = sin(phi)
        let dx = (p0.x - p1.x) / 2, dy = (p0.y - p1.y) / 2
        let x1p = cosP * dx + sinP * dy
        let y1p = -sinP * dx + cosP * dy
        let lambda = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry)
        if lambda > 1 { let s = sqrt(lambda); rx *= s; ry *= s }
        let num = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p
        let den = rx * rx * y1p * y1p + ry * ry * x1p * x1p
        var coef = sqrt(max(0, num / den))
        if large == sweep { coef = -coef }
        let cxp = coef * rx * y1p / ry
        let cyp = -coef * ry * x1p / rx
        let cx = cosP * cxp - sinP * cyp + (p0.x + p1.x) / 2
        let cy = sinP * cxp + cosP * cyp + (p0.y + p1.y) / 2
        func ang(_ ux: CGFloat, _ uy: CGFloat, _ vx: CGFloat, _ vy: CGFloat) -> CGFloat {
            let a = atan2(ux * vy - uy * vx, ux * vx + uy * vy)
            return a
        }
        let theta1 = ang(1, 0, (x1p - cxp) / rx, (y1p - cyp) / ry)
        var dTheta = ang((x1p - cxp) / rx, (y1p - cyp) / ry, (-x1p - cxp) / rx, (-y1p - cyp) / ry)
        if !sweep && dTheta > 0 { dTheta -= 2 * .pi }
        if sweep && dTheta < 0 { dTheta += 2 * .pi }
        let segments = max(1, Int(ceil(abs(dTheta) / (.pi / 2))))
        let delta = dTheta / CGFloat(segments)
        let t = 4 / 3 * tan(delta / 4)
        var th = theta1
        func point(_ a: CGFloat) -> CGPoint {
            CGPoint(x: cx + rx * cos(a) * cosP - ry * sin(a) * sinP, y: cy + rx * cos(a) * sinP + ry * sin(a) * cosP)
        }
        func deriv(_ a: CGFloat) -> CGPoint {
            CGPoint(x: -rx * sin(a) * cosP - ry * cos(a) * sinP, y: -rx * sin(a) * sinP + ry * cos(a) * cosP)
        }
        for i in 0..<segments {
            let a0 = th, a1 = th + delta
            let s = point(a0), e = i == segments - 1 ? p1 : point(a1)
            let d0 = deriv(a0), d1 = deriv(a1)
            path.addCurve(to: e,
                          control1: CGPoint(x: s.x + t * d0.x, y: s.y + t * d0.y),
                          control2: CGPoint(x: e.x - t * d1.x, y: e.y - t * d1.y))
            th = a1
        }
    }

    enum Token { case command(Character), number(CGFloat) }

    struct Tokenizer {
        let chars: [Character]
        var i = 0
        init(_ s: String) { chars = Array(s) }

        mutating func skip() {
            while i < chars.count, chars[i] == " " || chars[i] == "," || chars[i] == "\n" || chars[i] == "\t" { i += 1 }
        }

        mutating func peek() -> Token? {
            skip()
            guard i < chars.count else { return nil }
            let c = chars[i]
            if c.isLetter && c != "e" && c != "E" { return .command(c) }
            let save = i
            defer { i = save }
            return number().map { .number($0) }
        }

        mutating func next() -> Token? {
            skip()
            guard i < chars.count else { return nil }
            let c = chars[i]
            if c.isLetter && c != "e" && c != "E" { i += 1; return .command(c) }
            return number().map { .number($0) }
        }

        /// 数を1つ読む（"-.5.5" のようにつながった数、指数も読む）
        mutating func number() -> CGFloat? {
            skip()
            let begin = i
            if i < chars.count, chars[i] == "-" || chars[i] == "+" { i += 1 }
            var dot = false
            while i < chars.count {
                let c = chars[i]
                if c.isNumber { i += 1 }
                else if c == ".", !dot { dot = true; i += 1 }
                else if c == "e" || c == "E" {
                    i += 1
                    if i < chars.count, chars[i] == "-" || chars[i] == "+" { i += 1 }
                } else { break }
            }
            guard i > begin, let v = Double(String(chars[begin..<i])) else { i = begin; return nil }
            return CGFloat(v)
        }

        /// 弧の大小・向きの旗（"0" か "1"。区切りなしで続くこともある）
        mutating func flag() -> Bool {
            skip()
            guard i < chars.count else { return false }
            let c = chars[i]; i += 1
            return c == "1"
        }
    }
}
