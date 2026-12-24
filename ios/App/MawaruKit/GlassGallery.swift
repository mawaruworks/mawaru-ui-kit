import MawaruUI
import SwiftUI
import UIKit

/*
 * 自作ガラスの部品集。自作するのは「長押しのメニューと絵文字の帯」と「標準にない形の浮いた部品」だけ。
 * タブバー・ボタン・スイッチなどは標準（ここでも標準の TabView と .glass のボタンを使っている）。
 * ガラスの透け方と伸び方が見えるよう、後ろは色のついた模様にしている。
 */
struct GlassLabRoot: View {
    @State private var tab: Int = {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-glassLabTab"), i + 1 < args.count, let n = Int(args[i + 1]) { return n }
        return 0
    }()

    var body: some View {
        TabView(selection: $tab) {
            Tab(value: 0) {
                GlassMenuLab()
            } label: {
                Label { Text("メニュー") } icon: { MawaruIcon.message.image }
            }
            Tab(value: 1) {
                GlassPartsPage()
                    .glassMenuHost(labelWeight: .bold)
            } label: {
                Label { Text("部品") } icon: { MawaruIcon.layers.image }
            }
        }
    }
}

/// ガラス越しに見える色の模様
struct GlassBackdrop: View {
    var body: some View {
        ZStack {
            LinearGradient(colors: [Color(red: 0.98, green: 0.85, blue: 0.75), Color(red: 0.78, green: 0.86, blue: 0.99)],
                           startPoint: .topLeading, endPoint: .bottomTrailing)
            Canvas { ctx, size in
                var y: CGFloat = 0
                while y < size.height {
                    ctx.fill(Path(CGRect(x: 0, y: y, width: size.width, height: 10)), with: .color(.white.opacity(0.35)))
                    y += 28
                }
                let dots: [(CGFloat, CGFloat, CGFloat, Color)] = [
                    (0.2, 0.18, 70, .orange), (0.8, 0.3, 90, .pink), (0.3, 0.55, 80, .teal),
                    (0.75, 0.7, 70, .purple), (0.15, 0.85, 60, .yellow),
                ]
                for (x, y, r, c) in dots {
                    ctx.fill(Path(ellipseIn: CGRect(x: size.width * x - r, y: size.height * y - r, width: r * 2, height: r * 2)), with: .color(c.opacity(0.55)))
                }
            }
        }
        .ignoresSafeArea()
    }
}

private struct SectionLabel: View {
    let text: String
    var body: some View {
        Text(text).font(.footnote.weight(.semibold)).foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 6)
    }
}

// MARK: 部品のページ

struct GlassPartsPage: View {
    @State private var sortTry = 0
    @State private var last = "—"
    @State private var bold = false
    @State private var list = false
    @State private var draft = ""
    @State private var drawer = ProcessInfo.processInfo.arguments.contains("-glassLabDrawer")
    @State private var sheet = ProcessInfo.processInfo.arguments.contains("-glassLabSheet")

    var body: some View {
        ZStack {
            GlassBackdrop()
            ScrollView {
                VStack(spacing: 14) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("部品").font(.system(size: 28, weight: .bold))
                        Text("どれも触ると光り、引っ張ると伸びる。最後に押したもの：\(last)")
                            .font(.footnote).foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    SectionLabel(text: "押して開くメニュー（標準の Menu の代わり。区切り・チェックつき）")
                    HStack {
                        GlassMenuButton(items: {
                            [GlassMenuItem("新しい順", checked: sortTry == 0) { sortTry = 0 },
                             GlassMenuItem("古い順", checked: sortTry == 1) { sortTry = 1 },
                             GlassMenuItem("名前順", checked: sortTry == 2) { sortTry = 2 },
                             GlassMenuItem("共有", icon: .share, startsSection: true) {},
                             GlassMenuItem("削除", icon: .trash, destructive: true) {}]
                        }) {
                            Label("並び順", systemImage: "arrow.up.arrow.down")
                        }
                        .buttonStyle(.glass)
                        .accessibilityIdentifier("pulldown-demo")
                        Spacer()
                    }

                    SectionLabel(text: "書式バー（メモ）")
                    GlassToolbar([
                        GlassToolbarItem(.typography, label: "太字", isOn: bold) { bold.toggle(); last = "太字" },
                        GlassToolbarItem(.menu, label: "箇条書き", isOn: list) { list.toggle(); last = "箇条書き" },
                        GlassToolbarItem(.check, label: "チェック") { last = "チェック" },
                        GlassToolbarItem(.photo, label: "写真") { last = "写真" },
                        GlassToolbarItem(.link, label: "リンク") { last = "リンク" },
                    ])

                    SectionLabel(text: "カード")
                    GlassCard(onTap: { last = "予定のカード" }) {
                        VStack(alignment: .leading, spacing: 6) {
                            Text("今日の予定").font(.headline)
                            Text("19:00 夜ごはん・駅前のお店").font(.subheadline).foregroundStyle(.secondary)
                        }
                    }
                    GlassCard {
                        HStack(spacing: 12) {
                            MawaruIconView(.heart, size: 26).foregroundStyle(.pink)
                            VStack(alignment: .leading, spacing: 2) {
                                Text("付き合って 412 日").font(.headline)
                                Text("次の記念日まで あと 18 日").font(.subheadline).foregroundStyle(.secondary)
                            }
                        }
                    }

                    SectionLabel(text: "引き出し（ドロワー）")
                    Button("引き出しを開く") { drawer = true }
                        .buttonStyle(.glass)
                        .frame(maxWidth: .infinity, alignment: .leading)

                    SectionLabel(text: "シートの閉じる・決定（標準のボタンに、まわるのアイコン）")
                    Button("シートを開く") { sheet = true }
                        .buttonStyle(.glass)
                        .frame(maxWidth: .infinity, alignment: .leading)

                    SectionLabel(text: "入力欄まわり（下に固定）")
                    Text("入力欄のガラスを引っ張ると伸びる。字を入れると送るボタンが出る。＋と送るは標準のガラスのボタン。")
                        .font(.footnote).foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.horizontal, 20)
                .padding(.top, 12)
                .padding(.bottom, 24)
            }
            .scrollDismissesKeyboard(.interactively)
        }
        .safeAreaInset(edge: .bottom) {
            GlassComposer(text: $draft, placeholder: "メッセージ", onAttach: { last = "添付" }) {
                last = "送った：\(draft)"
                draft = ""
            }
            .padding(.horizontal, 12)
            .padding(.bottom, 8)
        }
        .sheet(isPresented: $sheet) {
            NavigationStack {
                List {
                    Text("左上の × と右上の ✓ は iOS 標準のガラスのボタン。中の絵だけまわるのアイコン。")
                        .font(.subheadline)
                }
                .navigationTitle("予定を追加")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    MawaruSheetToolbar(onClose: { last = "閉じる"; sheet = false },
                                       onConfirm: { last = "決定"; sheet = false })
                }
            }
            .presentationDetents([.medium, .large])
        }
        .glassDrawer(isPresented: $drawer) {
            VStack(alignment: .leading, spacing: 4) {
                Text("Nook").font(.system(size: 26, weight: .bold)).padding(.bottom, 12)
                ForEach([("トーク", MawaruIcon.message), ("カレンダー", .calendar), ("メモ", .fileText), ("写真", .photo), ("設定", .settings)], id: \.0) { title, icon in
                    Button {
                        last = title
                        drawer = false
                    } label: {
                        HStack(spacing: 14) {
                            MawaruIconView(icon, size: 22)
                            Text(title).font(.system(size: 17))
                            Spacer()
                        }
                        .foregroundStyle(Color(uiColor: .label))
                        .padding(.horizontal, 14)
                        .frame(height: 48)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 10)
            .padding(.top, 64)
        }
    }
}
