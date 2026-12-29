import UIKit

/*
 * iOS 標準の長押しメニュー（UIContextMenuInteraction）を計る道具。
 *
 * - 画面に吹き出しを1つ置き、標準のメニューを付ける
 * - メニューが出ているあいだ、毎フレーム、メニューの中のすべての層（CALayer）の
 *   見えている位置・大きさ・変形・角丸・透明度を Documents/trace.jsonl に書く
 * - 指の位置も同じ時刻で書く（UIApplication.sendEvent で全部の指を見る）
 * - 開いてから少し待って、中身の並び（文字の書体・大きさ・アイコンの大きさ・位置）を Documents/tree.txt に書く
 *
 * 起動引数 -items N で行の数を変える。-side left で吹き出しを左に置く。
 */

final class ProbeApplication: UIApplication {
    override func sendEvent(_ event: UIEvent) {
        if event.type == .touches, let touches = event.allTouches {
            for t in touches {
                let p = t.location(in: nil)
                Trace.shared.touch(phase: t.phase, point: p, force: t.force)
            }
        }
        super.sendEvent(event)
    }
}

final class Trace {
    static let shared = Trace()
    private let url: URL
    private var handle: FileHandle?
    private let start = CACurrentMediaTime()
    var lastTouch: CGPoint?

    init() {
        let docs = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        url = docs.appendingPathComponent("trace.jsonl")
        try? FileManager.default.removeItem(at: url)
        FileManager.default.createFile(atPath: url.path, contents: nil)
        handle = try? FileHandle(forWritingTo: url)
    }

    var now: Double { CACurrentMediaTime() - start }

    func write(_ obj: [String: Any]) {
        guard let data = try? JSONSerialization.data(withJSONObject: obj, options: [.sortedKeys]) else { return }
        handle?.write(data)
        handle?.write("\n".data(using: .utf8)!)
    }

    func touch(phase: UITouch.Phase, point: CGPoint, force: CGFloat) {
        lastTouch = point
        let name: String
        switch phase {
        case .began: name = "began"
        case .moved: name = "moved"
        case .stationary: name = "stationary"
        case .ended: name = "ended"
        case .cancelled: name = "cancelled"
        default: name = "other"
        }
        write(["t": now, "kind": "touch", "phase": name, "x": r(point.x), "y": r(point.y)])
    }
}

func r(_ v: CGFloat) -> Double { let d = Double(v); return d.isFinite ? (d * 100).rounded() / 100 : -99999 }

final class AppDelegate: UIResponder, UIApplicationDelegate {
    var window: UIWindow?
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        let window = UIWindow(frame: UIScreen.main.bounds)
        window.rootViewController = ProbeViewController()
        window.makeKeyAndVisible()
        self.window = window
        return true
    }
}

final class ProbeViewController: UIViewController, UIContextMenuInteractionDelegate {
    private let bubble = UIView()
    private let label = UILabel()
    private var link: CADisplayLink?
    private var dumped = false
    private var menuSeenAt: Double?
    private var frame = 0

    private var itemCount: Int {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-items"), i + 1 < args.count, let n = Int(args[i + 1]) { return n }
        return 4
    }
    private var leftSide: Bool {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-side"), i + 1 < args.count { return args[i + 1] == "left" }
        return false
    }
    private var bubbleY: CGFloat {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-y"), i + 1 < args.count, let n = Double(args[i + 1]) { return n }
        return 300
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground
        // 背景に縞を置いて、ガラスの透け方とゆがみを見えるようにする
        for i in 0..<40 {
            let stripe = UIView(frame: CGRect(x: 0, y: CGFloat(i) * 24, width: 1000, height: 12))
            stripe.backgroundColor = UIColor.systemGray5
            view.addSubview(stripe)
        }
        bubble.backgroundColor = .systemBlue
        bubble.layer.cornerRadius = 18
        bubble.layer.cornerCurve = .continuous
        label.text = "こんにちは、今日どうする？"
        label.textColor = .white
        label.font = .systemFont(ofSize: 17)
        bubble.addSubview(label)
        view.addSubview(bubble)
        bubble.addInteraction(UIContextMenuInteraction(delegate: self))
        bubble.accessibilityIdentifier = "bubble"

        link = CADisplayLink(target: self, selector: #selector(tick))
        link?.preferredFrameRateRange = CAFrameRateRange(minimum: 60, maximum: 120, preferred: 120)
        link?.add(to: .main, forMode: .common)
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        let size = label.sizeThatFits(CGSize(width: 260, height: 100))
        let w = size.width + 28, h = size.height + 16
        let x = leftSide ? 16 : view.bounds.width - w - 16
        bubble.frame = CGRect(x: x, y: bubbleY, width: w, height: h)
        label.frame = CGRect(x: 14, y: 8, width: size.width, height: size.height)
    }

    func contextMenuInteraction(_ interaction: UIContextMenuInteraction, configurationForMenuAtLocation location: CGPoint) -> UIContextMenuConfiguration? {
        let all: [(String, String, Bool)] = [
            ("返信", "arrowshape.turn.up.left", false),
            ("コピー", "doc.on.doc", false),
            ("編集", "pencil", false),
            ("ピン留め", "pin", false),
            ("転送", "arrowshape.turn.up.right", false),
            ("削除", "trash", true),
        ]
        var picked = Array(all.prefix(max(0, itemCount - 1)))
        picked.append(all.last!)
        return UIContextMenuConfiguration(identifier: nil, previewProvider: nil) { _ in
            UIMenu(children: picked.map { title, icon, destructive in
                UIAction(title: title, image: UIImage(systemName: icon), attributes: destructive ? .destructive : []) { _ in
                    Trace.shared.write(["t": Trace.shared.now, "kind": "action", "title": title])
                }
            })
        }
    }

    // MARK: 毎フレーム計る

    /// メニューの入れ物（クラス名に ContextMenu を含む、いちばん浅い view）
    private func menuRoots() -> [UIView] {
        var found: [UIView] = []
        for scene in UIApplication.shared.connectedScenes {
            guard let ws = scene as? UIWindowScene else { continue }
            for w in ws.windows { collect(w, into: &found) }
        }
        return found
    }

    private func collect(_ v: UIView, into found: inout [UIView]) {
        let name = String(describing: type(of: v))
        if name.contains("ContextMenu") { found.append(v); return }
        for s in v.subviews { collect(s, into: &found) }
    }

    @objc private func tick() {
        // 長押しの途中：吹き出しそのものの見た目（倍率・位置・不透明度）
        if let b = bubble.layer.presentation() {
            let t = b.transform
            let f = bubble.convert(bubble.bounds, to: nil)
            Trace.shared.write(["t": Trace.shared.now, "kind": "bubble", "sx": r(t.m11), "sy": r(t.m22), "tx": r(t.m41), "ty": r(t.m42), "o": r(CGFloat(b.opacity)), "x": r(f.minX), "y": r(f.minY), "w": r(f.width), "h": r(f.height), "hidden": bubble.isHidden || bubble.alpha < 0.01])
        }
        let roots = menuRoots()
        guard !roots.isEmpty else {
            if menuSeenAt != nil {
                Trace.shared.write(["t": Trace.shared.now, "kind": "menuGone"])
                menuSeenAt = nil
                dumped = false
            }
            return
        }
        if menuSeenAt == nil {
            menuSeenAt = Trace.shared.now
            Trace.shared.write(["t": Trace.shared.now, "kind": "menuSeen"])
        }
        frame += 1
        var layers: [[String: Any]] = []
        for (ri, root) in roots.enumerated() {
            guard let window = root.window else { continue }
            let wl = window.layer.presentation() ?? window.layer
            walk(root.layer, path: "\(ri)", windowLayer: wl, into: &layers, depth: 0)
        }
        Trace.shared.write(["t": Trace.shared.now, "kind": "frame", "n": frame, "layers": layers])

        if !dumped, let seen = menuSeenAt, Trace.shared.now - seen > 1.2 {
            dumped = true
            dumpTree(roots)
        }
    }

    private func walk(_ layer: CALayer, path: String, windowLayer: CALayer, into out: inout [[String: Any]], depth: Int) {
        let p = layer.presentation() ?? layer
        let f = p.convert(p.bounds, to: windowLayer)
        var e: [String: Any] = [
            "p": path,
            "c": layer.delegate.map { String(describing: type(of: $0)) } ?? String(describing: type(of: layer)),
            "x": r(f.minX), "y": r(f.minY), "w": r(f.width), "h": r(f.height),
            "bw": r(p.bounds.width), "bh": r(p.bounds.height),
            "o": r(CGFloat(p.opacity)),
            "cr": r(p.cornerRadius),
        ]
        let t = p.transform
        if !CATransform3DIsIdentity(t) {
            e["t"] = [t.m11, t.m12, t.m21, t.m22, t.m41, t.m42, t.m43, t.m34].map { r($0) }
        }
        if p.isHidden { e["hid"] = true }
        out.append(e)
        guard depth < 40 else { return }
        for (i, s) in (layer.sublayers ?? []).enumerated() {
            walk(s, path: path + "." + String(i), windowLayer: windowLayer, into: &out, depth: depth + 1)
        }
    }

    // MARK: 並びを書き出す

    private func dumpTree(_ roots: [UIView]) {
        var lines: [String] = []
        for root in roots {
            guard let window = root.window else { continue }
            describe(root, window: window, depth: 0, into: &lines)
        }
        let docs = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        try? lines.joined(separator: "\n").write(to: docs.appendingPathComponent("tree.txt"), atomically: true, encoding: .utf8)
        Trace.shared.write(["t": Trace.shared.now, "kind": "dumped"])
    }

    private func describe(_ v: UIView, window: UIWindow, depth: Int, into lines: inout [String]) {
        let f = v.convert(v.bounds, to: window)
        var s = String(repeating: "  ", count: depth)
        s += "\(type(of: v)) frame=(\(r(f.minX)),\(r(f.minY)),\(r(f.width)),\(r(f.height)))"
        if v.layer.cornerRadius > 0 { s += " cr=\(r(v.layer.cornerRadius)) curve=\(v.layer.cornerCurve.rawValue)" }
        if v.alpha < 1 { s += " alpha=\(r(v.alpha))" }
        if v.isHidden { s += " HIDDEN" }
        if let bg = v.backgroundColor { s += " bg=\(bg)" }
        if let l = v as? UILabel {
            s += " text=\"\(l.text ?? "")\" font=\(l.font.fontName) \(r(l.font.pointSize))pt color=\(l.textColor!) lines=\(l.numberOfLines)"
        }
        if let iv = v as? UIImageView, let img = iv.image {
            s += " image=\(r(img.size.width))x\(r(img.size.height)) tint=\(iv.tintColor!) mode=\(iv.contentMode.rawValue)"
            if let c = img.symbolConfiguration { s += " sym=\(c)" }
        }
        if let st = v as? UIStackView { s += " stack axis=\(st.axis.rawValue) spacing=\(st.spacing) align=\(st.alignment.rawValue)" }
        if let filters = v.layer.filters, !filters.isEmpty { s += " filters=\(filters)" }
        if let cf = v.layer.compositingFilter { s += " compositing=\(cf)" }
        if v.layer.shadowOpacity > 0 { s += " shadow(op=\(v.layer.shadowOpacity) r=\(v.layer.shadowRadius) off=\(v.layer.shadowOffset))" }
        lines.append(s)
        for sub in v.subviews { describe(sub, window: window, depth: depth + 1, into: &lines) }
    }
}

UIApplicationMain(CommandLine.argc, CommandLine.unsafeArgv, NSStringFromClass(ProbeApplication.self), NSStringFromClass(AppDelegate.self))
