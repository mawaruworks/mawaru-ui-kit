import MawaruUI
import SwiftUI
import UIKit

/*
 * 自作ガラスの部品集。下のタブバー（これも自作）で「メニュー」「ボタン」「スイッチ」を行き来する。
 * ガラスの透け方と伸び方が見えるよう、後ろは色のついた模様にしている。
 */
struct GlassLabRoot: View {
    @State private var tab: Int = {
        let args = ProcessInfo.processInfo.arguments
        if let i = args.firstIndex(of: "-glassLabTab"), i + 1 < args.count, let n = Int(args[i + 1]) { return n }
        return 0
    }()

    var body: some View {
        ZStack(alignment: .bottom) {
            Group {
                switch tab {
                case 0: GlassMenuLab()
                case 1: GlassButtonsPage()
                default: GlassControlsPage()
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            GlassTabBar([
                GlassTabItem(.message, "メニュー"),
                GlassTabItem(.click, "ボタン"),
                GlassTabItem(.selector, "スイッチ"),
            ], selection: $tab)
            .padding(.horizontal, 40)
            .padding(.bottom, 8)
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

private struct PageTitle: View {
    let title: String
    let note: String
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.system(size: 28, weight: .bold))
            Text(note).font(.footnote).foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct SectionLabel: View {
    let text: String
    var body: some View {
        Text(text).font(.footnote.weight(.semibold)).foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}

// MARK: ボタンのページ

struct GlassButtonsPage: View {
    @State private var last = "—"
    @State private var bold = false
    @State private var italic = false
    @State private var list = false

    var body: some View {
        ZStack {
            GlassBackdrop()
            VStack(spacing: 18) {
                PageTitle(title: "ボタン", note: "押すとふくらみ、押したまま引っ張ると伸びる。最後に押したもの：\(last)")

                SectionLabel(text: "ボタン")
                HStack(spacing: 12) {
                    GlassButton("キャンセル") { last = "キャンセル" }
                    GlassButton("送る", icon: .arrowForward, style: .prominent) { last = "送る" }
                }

                SectionLabel(text: "アイコンボタン")
                HStack(spacing: 14) {
                    GlassIconButton(.close, label: "閉じる") { last = "閉じる" }
                    GlassIconButton(.share, label: "共有") { last = "共有" }
                    GlassIconButton(.heart, label: "いいね") { last = "いいね" }
                    GlassIconButton(.moreVert, label: "その他") { last = "その他" }
                }

                SectionLabel(text: "書式バー（メモ）")
                GlassToolbar([
                    GlassToolbarItem(.typography, label: "太字", isOn: bold) { bold.toggle(); last = "太字" },
                    GlassToolbarItem(.pencil, label: "斜体", isOn: italic) { italic.toggle(); last = "斜体" },
                    GlassToolbarItem(.menu, label: "箇条書き", isOn: list) { list.toggle(); last = "箇条書き" },
                    GlassToolbarItem(.check, label: "チェック") { last = "チェック" },
                    GlassToolbarItem(.photo, label: "写真") { last = "写真" },
                    GlassToolbarItem(.link, label: "リンク") { last = "リンク" },
                ])

                SectionLabel(text: "カード（どんな形にも .glassPullable を付けられる）")
                VStack(alignment: .leading, spacing: 6) {
                    Text("今日の予定").font(.headline)
                    Text("19:00 夜ごはん・駅前のお店").font(.subheadline).foregroundStyle(.secondary)
                }
                .padding(18)
                .frame(maxWidth: .infinity, alignment: .leading)
                .glassEffect(.regular, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
                .glassPullable(RoundedRectangle(cornerRadius: 28, style: .continuous))

                Spacer()
            }
            .padding(.horizontal, 20)
            .padding(.top, 12)
        }
    }
}

// MARK: スイッチのページ

struct GlassControlsPage: View {
    @State private var notify = true
    @State private var sound = false
    @State private var volume = 0.4
    @State private var range = 1

    var body: some View {
        ZStack {
            GlassBackdrop()
            VStack(spacing: 18) {
                PageTitle(title: "スイッチ", note: "つまみや印を押すとガラスのレンズになり、動かす速さで伸びる")

                SectionLabel(text: "スイッチ")
                VStack(spacing: 0) {
                    row("通知") { GlassToggle(isOn: $notify, label: "通知") }
                    Divider().padding(.leading, 16)
                    row("音") { GlassToggle(isOn: $sound, label: "音") }
                }
                .glassEffect(.regular, in: RoundedRectangle(cornerRadius: 24, style: .continuous))

                SectionLabel(text: "スライダー：\(Int(volume * 100))")
                GlassSlider(value: $volume, label: "音量")
                    .padding(.horizontal, 4)

                SectionLabel(text: "切り替え")
                GlassSegmented(["日", "週", "月", "年"], selection: $range)

                Spacer()
            }
            .padding(.horizontal, 20)
            .padding(.top, 12)
        }
    }

    private func row(_ title: String, @ViewBuilder control: () -> some View) -> some View {
        HStack {
            Text(title)
            Spacer()
            control()
        }
        .padding(.horizontal, 16)
        .frame(height: 52)
    }
}
