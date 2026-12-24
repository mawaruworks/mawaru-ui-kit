import SwiftUI
import QuartzCore

/*
 * 引っ張ると形が動くガラスの素材。
 *
 * iOS 26 標準の長押しメニューを計った値（ios/Tools/MenuProbe/MEASUREMENTS.md）をそのまま式にしたもの。
 * 見た目（透け方・光）は Apple の glassEffect に任せ、ここでは「指の方へ寄る・伸び縮みする・離すと戻る」だけを作る。
 * メニュー以外（絵文字の帯・ドロワー・入力欄など）も、この GlassPull をつなげば同じ手応えになる。
 */

/// 伸び縮みの強さとばね。値は標準のメニューを計ったもの
public struct GlassPullTuning: Sendable {
    /// メニューの外 1pt あたりの伸びとずれ（大きさに対する割合）
    public var strength: CGFloat = 1.68e-4
    /// メニューの中で動いた分は、外の何倍に数えるか
    public var insideFactor: CGFloat = 0.2
    /// これより先は効きをゆるめる（計れた範囲の外。伸びすぎないように）
    public var softLimit: CGFloat = 300
    /// ずれを計る大きさの下限。計ったメニュー（250×188）より小さいもの（絵文字の帯など）でも、同じくらい動くように
    public var minimumSize = CGSize(width: 250, height: 188)
    /// 指について行くときのずれのばね
    public var followOffset = GlassSpring.Parameters(response: 0.27, damping: 0.3)
    /// 指について行くときの伸び縮みのばね
    public var followStretch = GlassSpring.Parameters(response: 0.97, damping: 0.6)
    /// 離して戻るときのばね
    public var release = GlassSpring.Parameters(response: 0.6, damping: 0.5)
    /// 指の速さで一瞬ふくらむ伸び（1pt/秒あたり）と、その上限
    public var velocityStretch: CGFloat = 2.5e-6
    public var velocityStretchLimit: CGFloat = 0.02

    public init() {}
    public static let standard = GlassPullTuning()
}

/// いまの形：ずれと倍率。倍率の基準点は anchor
public struct GlassPullShape: Equatable, Sendable {
    public var offset: CGSize = .zero
    public var scale = CGSize(width: 1, height: 1)
    public static let rest = GlassPullShape()
}

/// 引っ張り量から形を決める式（ばねの行き先）
public enum GlassPullMath {
    /// 引っ張り量：中で動いた分 × insideFactor ＋ 外に出た分。縦横べつ
    public static func pull(start: CGPoint, finger: CGPoint, rect: CGRect, tuning: GlassPullTuning = .standard) -> CGVector {
        func clamp(_ p: CGPoint) -> CGPoint {
            CGPoint(x: min(max(p.x, rect.minX), rect.maxX), y: min(max(p.y, rect.minY), rect.maxY))
        }
        let s = clamp(start), f = clamp(finger)
        let inside = CGVector(dx: f.x - s.x, dy: f.y - s.y)
        let beyond = CGVector(dx: finger.x - f.x, dy: finger.y - f.y)
        return CGVector(
            dx: soften(inside.dx * tuning.insideFactor + beyond.dx, tuning.softLimit),
            dy: soften(inside.dy * tuning.insideFactor + beyond.dy, tuning.softLimit)
        )
    }

    /// 形：ずれは大きさに比例、倍率は引いた向きに伸びて横に縮む
    public static func shape(pull p: CGVector, size: CGSize, tuning: GlassPullTuning = .standard) -> GlassPullShape {
        let a = tuning.strength
        return GlassPullShape(
            offset: CGSize(width: a * max(size.width, tuning.minimumSize.width) * p.dx,
                           height: a * max(size.height, tuning.minimumSize.height) * p.dy),
            scale: CGSize(width: 1 + a * (abs(p.dx) - abs(p.dy)), height: 1 + a * (abs(p.dy) - abs(p.dx)))
        )
    }

    /// softLimit までは比例、その先はゆるく（ゴムのように）
    public static func soften(_ v: CGFloat, _ limit: CGFloat) -> CGFloat {
        let m = abs(v)
        guard m > limit else { return v }
        let extra = m - limit
        return (limit + extra / (1 + extra / limit)) * (v < 0 ? -1 : 1)
    }
}

/// ばね1本（位置と速さ）。毎フレーム step で進める
public struct GlassSpring: Sendable {
    public struct Parameters: Sendable {
        public var response: Double
        public var damping: Double
        public init(response: Double, damping: Double) {
            self.response = response
            self.damping = damping
        }
    }

    public var value: Double
    public var velocity: Double = 0
    public init(_ value: Double) { self.value = value }

    public mutating func step(to target: Double, dt: Double, _ p: Parameters) {
        let w = 2 * Double.pi / p.response
        // 細かく割って進める（120Hz でも 60Hz でも同じ動きになるように）
        let n = max(1, Int(ceil(dt / (1.0 / 480))))
        let h = dt / Double(n)
        for _ in 0..<n {
            let a = -w * w * (value - target) - 2 * p.damping * w * velocity
            velocity += a * h
            value += velocity * h
        }
    }

    public func isSettled(at target: Double, tolerance: Double = 0.001) -> Bool {
        abs(value - target) < tolerance && abs(velocity) < tolerance * 10
    }
}

/// 指を追いかけて形を動かすもの。画面はこれの shape・glow を読む
@MainActor
@Observable
public final class GlassPullMotion {
    public private(set) var shape = GlassPullShape.rest
    /// 光：位置（rect の中）・直径・濃さ
    public private(set) var glowCenter: CGPoint = .zero
    public private(set) var glowDiameter: CGFloat = 160
    public private(set) var glowOpacity: Double = 0
    public var tuning = GlassPullTuning.standard

    @ObservationIgnored private var tx = GlassSpring(0)
    @ObservationIgnored private var ty = GlassSpring(0)
    @ObservationIgnored private var sx = GlassSpring(1)
    @ObservationIgnored private var sy = GlassSpring(1)
    @ObservationIgnored private var gx = GlassSpring(0)
    @ObservationIgnored private var gy = GlassSpring(0)
    @ObservationIgnored private var gd = GlassSpring(160)
    @ObservationIgnored private var go = GlassSpring(0)
    @ObservationIgnored private var target = GlassPullShape.rest
    @ObservationIgnored private var glowTarget = (center: CGPoint.zero, diameter: CGFloat(160), opacity: 0.0)
    @ObservationIgnored private var touching = false
    @ObservationIgnored private var start: CGPoint = .zero
    @ObservationIgnored private var rect: CGRect = .zero
    @ObservationIgnored private var lastFinger: CGPoint = .zero
    @ObservationIgnored private var lastTime: CFTimeInterval = 0
    @ObservationIgnored private var velocity = CGVector.zero
    @ObservationIgnored private var link: CADisplayLink?
    @ObservationIgnored private var lastTick: CFTimeInterval = 0

    public init() {}

    /// 指が触れた。rect は止まっているときの枠（指と同じ座標）
    public func touchBegan(at point: CGPoint, in rect: CGRect) {
        self.rect = rect
        start = point
        lastFinger = point
        lastTime = CACurrentMediaTime()
        velocity = .zero
        touching = true
        let local = clampLocal(point)
        if go.value < 0.01 { gx = GlassSpring(local.x); gy = GlassSpring(local.y); gd = GlassSpring(160) }
        glowTarget = (local, 160, 0.5)
        run()
    }

    public func touchMoved(to point: CGPoint) {
        guard touching else { return }
        let now = CACurrentMediaTime()
        let dt = max(now - lastTime, 1.0 / 240)
        let v = CGVector(dx: (point.x - lastFinger.x) / dt, dy: (point.y - lastFinger.y) / dt)
        // 速さはなめらかに（指の点はとびとびに来る）
        velocity = CGVector(dx: velocity.dx * 0.6 + v.dx * 0.4, dy: velocity.dy * 0.6 + v.dy * 0.4)
        lastFinger = point
        lastTime = now
        let p = GlassPullMath.pull(start: start, finger: point, rect: rect, tuning: tuning)
        target = GlassPullMath.shape(pull: p, size: rect.size, tuning: tuning)
        let moved = hypot(point.x - start.x, point.y - start.y)
        glowTarget = (clampLocal(point), moved > 8 ? 310 : 160, moved > 8 ? 0.25 : 0.5)
        run()
    }

    public func touchEnded() {
        guard touching else { return }
        touching = false
        target = .rest
        velocity = .zero
        // 離すと光は広がりながら消える
        glowTarget = (CGPoint(x: gx.value, y: gy.value), 640, 0)
        run()
    }

    /// 開き直すときなど、すぐ元の形にする
    public func reset() {
        touching = false
        target = .rest
        tx = GlassSpring(0); ty = GlassSpring(0); sx = GlassSpring(1); sy = GlassSpring(1)
        go = GlassSpring(0)
        shape = .rest
        glowOpacity = 0
        stop()
    }

    private func clampLocal(_ p: CGPoint) -> CGPoint {
        CGPoint(x: min(max(p.x, rect.minX), rect.maxX) - rect.minX, y: min(max(p.y, rect.minY), rect.maxY) - rect.minY)
    }

    private func run() {
        guard link == nil else { return }
        let link = CADisplayLink(target: Ticker(self), selector: #selector(Ticker.tick))
        link.preferredFrameRateRange = CAFrameRateRange(minimum: 60, maximum: 120, preferred: 120)
        link.add(to: .main, forMode: .common)
        self.link = link
        lastTick = CACurrentMediaTime()
    }

    private func stop() {
        link?.invalidate()
        link = nil
    }

    fileprivate func tick() {
        let now = CACurrentMediaTime()
        let dt = min(now - lastTick, 1.0 / 30)
        lastTick = now

        // 指の速さで一瞬ふくらむ伸び（指が止まると消える）
        if touching, now - lastTime > 0.05 { velocity = CGVector(dx: velocity.dx * 0.8, dy: velocity.dy * 0.8) }
        let k = tuning.velocityStretch, lim = tuning.velocityStretchLimit
        let vs = touching ? max(-lim, min(lim, k * (abs(velocity.dy) - abs(velocity.dx)))) : 0

        let po = touching ? tuning.followOffset : tuning.release
        let ps = touching ? tuning.followStretch : tuning.release
        tx.step(to: target.offset.width, dt: dt, po)
        ty.step(to: target.offset.height, dt: dt, po)
        sx.step(to: target.scale.width - vs, dt: dt, ps)
        sy.step(to: target.scale.height + vs, dt: dt, ps)
        shape = GlassPullShape(offset: CGSize(width: tx.value, height: ty.value), scale: CGSize(width: sx.value, height: sy.value))

        let glowSpring = GlassSpring.Parameters(response: 0.3, damping: 1)
        gx.step(to: glowTarget.center.x, dt: dt, GlassSpring.Parameters(response: 0.18, damping: 1))
        gy.step(to: glowTarget.center.y, dt: dt, GlassSpring.Parameters(response: 0.18, damping: 1))
        gd.step(to: glowTarget.diameter, dt: dt, touching ? glowSpring : GlassSpring.Parameters(response: 0.9, damping: 1))
        go.step(to: glowTarget.opacity, dt: dt, touching ? GlassSpring.Parameters(response: 0.15, damping: 1) : GlassSpring.Parameters(response: 0.5, damping: 1))
        glowCenter = CGPoint(x: gx.value, y: gy.value)
        glowDiameter = gd.value
        glowOpacity = max(0, go.value)

        if !touching, tx.isSettled(at: 0, tolerance: 0.05), ty.isSettled(at: 0, tolerance: 0.05),
           sx.isSettled(at: 1), sy.isSettled(at: 1), go.value < 0.005 {
            shape = .rest
            glowOpacity = 0
            stop()
        }
    }

    /// CADisplayLink が強く持つので、間に挟んで循環を切る
    private final class Ticker: NSObject {
        weak var owner: GlassPullMotion?
        init(_ owner: GlassPullMotion) { self.owner = owner }
        @objc func tick() {
            MainActor.assumeIsolated {
                guard let owner else { return }
                owner.tick()
            }
        }
    }
}

public extension View {
    /// GlassPullMotion の形を当てる。anchor はガラスが元の場所につく角（メニューなら吹き出しの側）
    func glassPull(_ shape: GlassPullShape, anchor: UnitPoint) -> some View {
        scaleEffect(x: shape.scale.width, y: shape.scale.height, anchor: anchor)
            .offset(shape.offset)
    }
}
