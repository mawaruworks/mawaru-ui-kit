import MawaruUI
import SwiftUI
import UIKit

/*
 * 自作の長押しメニューと、iOS 標準のメニューを触り比べる画面。
 * 上の切り替えで、同じ吹き出しの長押しを「標準」「自作」にする。中身（行・アイコン）は同じ。
 * 起動引数 -glassMenuLab でこの画面から始まる。-glassMenuLabMode system|glass で最初の切り替え。
 */
struct GlassMenuLab: View {
    enum Mode: String, CaseIterable { case system, glass }
    @State private var mode: Mode = {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-glassMenuLabMode"), i + 1 < args.count, let m = Mode(rawValue: args[i + 1]) { return m }
        return .glass
    }()
    @State private var last = "—"
    @State private var bold = ProcessInfo.processInfo.arguments.contains("-glassMenuLabBold")
    @State private var reacted: [String: Set<String>] = [:]
    private let emojis = ["❤️", "👍", "😂", "😮", "😢", "🙏"]

    private var items: [(String, MawaruIcon, Bool)] {
        [("返信", .arrowBack, false), ("コピー", .copy, false), ("編集", .pencil, false), ("削除", .trash, true)]
    }

    var body: some View {
        ZStack(alignment: .top) {
            Stripes().ignoresSafeArea()
            VStack(spacing: 16) {
                Picker("", selection: $mode) {
                    Text("標準").tag(Mode.system)
                    Text("自作").tag(Mode.glass)
                }
                .pickerStyle(.segmented)
                .padding(.horizontal, 16)
                Toggle("自作の字を太く（Android 版と同じ）", isOn: $bold)
                    .font(.footnote)
                    .padding(.horizontal, 16)
                Text("選んだもの：\(last)").font(.footnote).foregroundStyle(.secondary)
                Spacer().frame(height: 160)
                HStack {
                    Spacer()
                    bubble("こんにちは、今日どうする？")
                }
                .padding(.horizontal, 16)
                HStack {
                    bubble("夜ごはん何にする？", leading: true)
                    Spacer()
                }
                .padding(.horizontal, 16)
                Spacer()
            }
            .padding(.top, 8)
        }
        .glassMenuHost(labelWeight: bold ? .bold : .regular)
    }

    @ViewBuilder
    private func bubble(_ text: String, leading: Bool = false) -> some View {
        let label = VStack(alignment: leading ? .leading : .trailing, spacing: 2) {
            Text(text)
                .font(.system(size: 17))
                .foregroundStyle(leading ? Color.primary : .white)
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
                .background(leading ? Color(uiColor: .systemGray5) : Color.blue, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
            if let r = reacted[text], !r.isEmpty, mode == .glass {
                Text(emojis.filter(r.contains).joined()).font(.system(size: 15))
            }
        }
        switch mode {
        case .glass:
            label.glassContextMenu(reactions: {
                GlassReactions(emojis, selected: reacted[text] ?? []) { emoji in
                    guard let emoji else { last = "ほかの絵文字"; return }
                    if reacted[text, default: []].remove(emoji) == nil { reacted[text, default: []].insert(emoji) }
                    last = emoji
                }
            }) {
                items.map { title, icon, destructive in
                    GlassMenuItem(title, icon: icon, destructive: destructive) { last = title }
                }
            }
        case .system:
            // SwiftUI の contextMenu は中で UIKit の標準メニュー（UIContextMenuInteraction）を使う
            label.contentShape(.contextMenuPreview, RoundedRectangle(cornerRadius: 18, style: .continuous))
                .contextMenu {
                    ForEach(items, id: \.0) { title, icon, destructive in
                        Button(role: destructive ? .destructive : nil) { last = title } label: {
                            Label { Text(title) } icon: { icon.image }
                        }
                    }
                }
        }
    }
}

/// 透け方とゆがみを見るための縞（計ったときと同じ）
private struct Stripes: View {
    var body: some View {
        Canvas { ctx, size in
            var y: CGFloat = 0
            while y < size.height {
                ctx.fill(Path(CGRect(x: 0, y: y, width: size.width, height: 12)), with: .color(Color(uiColor: .systemGray5)))
                y += 24
            }
        }
        .background(Color(uiColor: .systemBackground))
    }
}
