import MawaruUI
import SwiftUI

/// Containers タブの行で開く器の見本（ページ・検索・メニュー以外）
enum ContainerDemo: String, Identifiable {
    case detent = "k-detent"
    case steps = "k-steps"
    case editor = "k-editor"
    case drawer = "k-drawer"
    case dialog = "k-dialog"
    case inputDialog = "k-input-dialog"
    case actionSheet = "k-action-sheet"
    case undo = "k-undo"
    var id: String { rawValue }
}

private struct ContainerDemos: ViewModifier {
    @Binding var demo: ContainerDemo?
    let undo: UndoCenter
    let openDrawer: () -> Void
    @State private var name = ""

    private func binding(_ d: ContainerDemo) -> Binding<Bool> {
        Binding(get: { demo == d }, set: { if !$0 { demo = nil } })
    }

    func body(content: Content) -> some View {
        content
            .onChange(of: demo) { _, d in
                switch d {
                case .drawer: demo = nil; openDrawer()
                case .undo: demo = nil; deleted()
                case .inputDialog: name = t("sample_note_name")
                default: break
                }
            }
            .sheet(isPresented: binding(.detent)) { DetentSheet() }
            .sheet(isPresented: binding(.steps)) { ExportSheet() }
            .sheet(isPresented: binding(.editor)) { EditorSheet(undo: undo) }
            // 確認ダイアログ：iOS 標準のアラート。削除は赤（destructive）
            .alert(t("delete_note_title"), isPresented: binding(.dialog)) {
                Button(t("cancel"), role: .cancel) {}
                Button(t("delete"), role: .destructive) { deleted() }
            } message: {
                Text(t("delete_note_body"))
            }
            // 入力ダイアログ：iOS 標準のアラートに入力欄
            .alert(t("rename_note_title"), isPresented: binding(.inputDialog)) {
                TextField(t("rename_note_title"), text: $name)
                Button(t("cancel"), role: .cancel) {}
                Button(t("rename")) { undo.show(t("renamed")) }
            }
            // 操作の選択肢：iOS 標準のアクションシート
            .confirmationDialog(t("sample_note_name"), isPresented: binding(.actionSheet), titleVisibility: .visible) {
                Button(t("share")) { undo.show(t("shared")) }
                Button(t("duplicate")) { undo.show(t("duplicated")) }
                Button(t("delete"), role: .destructive) { undo.show(t("deleted")) }
            }
    }

    private func deleted() {
        MawaruHaptics.confirm()
        undo.show(t("note_deleted"), actionLabel: t("undo")) {}
    }
}

extension View {
    func containerDemos(_ demo: Binding<ContainerDemo?>, undo: UndoCenter, openPage: @escaping () -> Void, openDrawer: @escaping () -> Void) -> some View {
        modifier(ContainerDemos(demo: demo, undo: undo, openDrawer: openDrawer))
    }
}

/// 高さが変わるシート：半分で開き、引き上げると全画面
private struct DetentSheet: View {
    @State private var nav = SheetNav(0)
    var body: some View {
        MawaruSheet(nav: nav, height: .halfAndFull, title: { _ in t("places") }) { _ in
            ScrollView {
                LazyVStack(spacing: 0) {
                    ForEach(0..<24, id: \.self) { i in
                        PlainRow(t("place_n", i + 1), supporting: t("meters_away", (i + 1) * 120), shape: groupShape(i, 24), action: {})
                            .padding(.bottom, MawaruTokens.Layout.groupGap)
                    }
                }
                .padding(.bottom, MawaruTokens.Space.xl)
            }
        }
    }
}

/// シートの中で進む：書き出し → 形式ごとの品質
private struct ExportSheet: View {
    enum Page: Hashable { case root, quality(String) }
    @State private var nav = SheetNav(Page.root)
    @State private var quality = ["PDF": "standard", "PNG": "high", "SVG": "standard"]
    @State private var format = "PDF"
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        MawaruSheet(
            nav: nav,
            title: { p in if case .quality(let f) = p { t("export_quality", f) } else { t("export") } },
            confirm: { p in p == .root ? { dismiss() } : nil }
        ) { p in
            switch p {
            case .root:
                VStack(spacing: 0) {
                    ForEach(Array(["PDF", "PNG", "SVG"].enumerated()), id: \.offset) { i, f in
                        PlainRow(f, shape: groupShape(i, 3), selected: f == format, action: {
                            format = f
                            nav.push(.quality(f))
                        }) {
                            EmptyView()
                        } trailing: {
                            RowValue(t("quality_" + (quality[f] ?? "standard")))
                        }
                        .padding(.bottom, MawaruTokens.Layout.groupGap)
                    }
                }
            case .quality(let f):
                VStack(spacing: 0) {
                    let options = ["low", "standard", "high", "best"]
                    ForEach(Array(options.enumerated()), id: \.offset) { i, q in
                        PlainRow(t("quality_" + q), shape: groupShape(i, options.count), action: {
                            quality[f] = q
                            nav.pop()
                        }) {
                            EmptyView()
                        } trailing: {
                            if quality[f] == q { MawaruIconView(.check) }
                        }
                        .padding(.bottom, MawaruTokens.Layout.groupGap)
                    }
                    SectionFooter(t("quality_hint"))
                }
            }
        }
    }
}

/// 全画面の編集：下から全画面で上がる。書きかけなら閉じる前に破棄を確かめる
private struct EditorSheet: View {
    let undo: UndoCenter
    @State private var nav = SheetNav(0)
    @State private var text = ""
    @State private var confirmDiscard = false
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        MawaruSheet(nav: nav, height: .full, title: { _ in t("new_note") }, confirm: { _ -> (() -> Void)? in
            if text.isEmpty { return nil }
            return { undo.show(t("saved")); dismiss() }
        }) { _ in
            TextField(t("write_something_ellipsis"), text: $text, axis: .vertical)
                .mawaruFont(.body)
                .padding(.horizontal, MawaruTokens.Space.xxl)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        }
        .interactiveDismissDisabled(!text.isEmpty)
    }
}
