import MawaruUI
import SwiftUI

/*
 * Containers タブの行で開く器の見本。すべて iOS 標準：
 * - 高さが変わるシート：.sheet ＋ presentationDetents（半分で開き、引き上げると全画面。半分のときはガラス）
 * - シートの中で進む：シートの中の NavigationStack（横に送られ、左上が ‹ になる）
 * - 全画面の編集：.sheet（大）。ツールバーにガラスの × と ✓。書きかけなら下スワイプで閉じず、× で破棄を確かめる
 * - 確認・入力：.alert（削除は赤）、操作の選択肢：.confirmationDialog
 * - 取り消し札だけはキットの UndoCenter（iOS に標準がない）
 */
enum ContainerDemo: String, Identifiable {
    case detent = "k-detent"
    case steps = "k-steps"
    case editor = "k-editor"
    case dialog = "k-dialog"
    case inputDialog = "k-input-dialog"
    case actionSheet = "k-action-sheet"
    case undo = "k-undo"
    var id: String { rawValue }
}

private struct ContainerDemos: ViewModifier {
    @Binding var demo: ContainerDemo?
    let undo: UndoCenter
    @State private var name = ""
    @State private var deletedCount = 0

    private func binding(_ d: ContainerDemo) -> Binding<Bool> {
        Binding(get: { demo == d }, set: { if !$0 { demo = nil } })
    }

    func body(content: Content) -> some View {
        content
            .onChange(of: demo) { _, d in
                switch d {
                case .undo: demo = nil; deleted()
                case .inputDialog: name = t("sample_note_name")
                default: break
                }
            }
            .sensoryFeedback(.success, trigger: deletedCount)
            .sheet(isPresented: binding(.detent)) { DetentSheet() }
            .sheet(isPresented: binding(.steps)) { ExportSheet() }
            .sheet(isPresented: binding(.editor)) { EditorSheet(undo: undo) }
            .alert(t("delete_note_title"), isPresented: binding(.dialog)) {
                Button(t("cancel"), role: .cancel) {}
                Button(t("delete"), role: .destructive) { deleted() }
            } message: {
                Text(t("delete_note_body"))
            }
            .alert(t("rename_note_title"), isPresented: binding(.inputDialog)) {
                TextField(t("rename_note_title"), text: $name)
                Button(t("cancel"), role: .cancel) {}
                Button(t("rename")) { undo.show(t("renamed")) }
            }
            .confirmationDialog(t("sample_note_name"), isPresented: binding(.actionSheet), titleVisibility: .visible) {
                Button(t("share")) { undo.show(t("shared")) }
                Button(t("duplicate")) { undo.show(t("duplicated")) }
                Button(t("delete"), role: .destructive) { deleted() }
            }
    }

    private func deleted() {
        deletedCount += 1
        undo.show(t("note_deleted"), actionLabel: t("undo")) {}
    }
}

extension View {
    func containerDemos(_ demo: Binding<ContainerDemo?>, undo: UndoCenter) -> some View {
        modifier(ContainerDemos(demo: demo, undo: undo))
    }
}

/// シートの左上の閉じる（iOS 26 のガラスの丸ボタン。中の絵はまわるのアイコン）
private struct CloseButton: ToolbarContent {
    let action: () -> Void
    var body: some ToolbarContent {
        ToolbarItem(placement: .cancellationAction) {
            MawaruCloseButton(action: action).accessibilityIdentifier("sheet-close")
        }
    }
}

/// 高さが変わるシート：半分で開き、引き上げると全画面
private struct DetentSheet: View {
    @Environment(\.dismiss) private var dismiss
    var body: some View {
        NavigationStack {
            List(0..<24, id: \.self) { i in
                VStack(alignment: .leading, spacing: 2) {
                    Text(t("place_n", i + 1)).mawaruFont(.body)
                    Text(t("meters_away", (i + 1) * 120)).mawaruFont(.supporting).foregroundStyle(Color.secondary)
                }
            }
            .navigationTitle(t("places"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { CloseButton { dismiss() } }
        }
        .presentationDetents([.medium, .large])
    }
}

/// シートの中で進む：書き出し → 形式ごとの品質
private struct ExportSheet: View {
    @State private var quality = ["PDF": "standard", "PNG": "high", "SVG": "standard"]
    @State private var path: [String] = []
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack(path: $path) {
            List(["PDF", "PNG", "SVG"], id: \.self) { f in
                NavigationLink(value: f) {
                    LabeledContent { Text(t("quality_" + (quality[f] ?? "standard"))) } label: { Text(f).mawaruFont(.body) }
                }
            }
            .navigationTitle(t("export"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                CloseButton { dismiss() }
                ToolbarItem(placement: .confirmationAction) {
                    MawaruConfirmButton { dismiss() }
                }
            }
            .navigationDestination(for: String.self) { f in
                List {
                    Section {
                        ForEach(["low", "standard", "high", "best"], id: \.self) { q in
                            Button {
                                quality[f] = q
                                path.removeLast()
                            } label: {
                                HStack {
                                    Text(t("quality_" + q)).mawaruFont(.body).foregroundStyle(Color.primary)
                                    Spacer()
                                    if quality[f] == q { MawaruIcon.check.image }
                                }
                            }
                        }
                    } footer: {
                        Text(t("quality_hint"))
                    }
                }
                .navigationTitle(t("export_quality", f))
                .navigationBarTitleDisplayMode(.inline)
            }
        }
        .presentationDetents([.medium, .large])
    }
}

/// 全画面の編集：書きかけなら下スワイプで閉じず、× で破棄を確かめる
private struct EditorSheet: View {
    let undo: UndoCenter
    @State private var text = ""
    @State private var confirmDiscard = false
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            TextField(t("write_something_ellipsis"), text: $text, axis: .vertical)
                .mawaruFont(.body)
                .padding(.horizontal, MawaruTokens.Space.xl)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                .navigationTitle(t("new_note"))
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    CloseButton { if text.isEmpty { dismiss() } else { confirmDiscard = true } }
                    ToolbarItem(placement: .confirmationAction) {
                        MawaruConfirmButton { undo.show(t("saved")); dismiss() }
                            .disabled(text.isEmpty)
                    }
                }
                .confirmationDialog(t("discard_title"), isPresented: $confirmDiscard, titleVisibility: .visible) {
                    Button(t("discard"), role: .destructive) { dismiss() }
                }
        }
        .interactiveDismissDisabled(!text.isEmpty)
    }
}
