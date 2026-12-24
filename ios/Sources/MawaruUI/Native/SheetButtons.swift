import SwiftUI

/*
 * シートの左上の「閉じる」と右上の「決定」。
 * ボタン自体は iOS 26 標準（Button(role: .close / .confirm)）のままで、丸いガラス・押したときの動き・置き場所は OS 任せ。
 * 中の絵だけ、まわるのアイコン（close / check）に差し替えて、ほかの画面のアイコンとそろえる。
 */

/// シートの「閉じる」。.toolbar の ToolbarItem(placement: .cancellationAction) に置く
public struct MawaruCloseButton: View {
    @Environment(\.mawaruLanguage) private var language
    let action: () -> Void

    public init(action: @escaping () -> Void) { self.action = action }

    public var body: some View {
        Button(role: .close, action: action) {
            MawaruIcon.close.image
        }
        .accessibilityLabel(language == .ja ? "閉じる" : "Close")
    }
}

/// シートの「決定」。.toolbar の ToolbarItem(placement: .confirmationAction) に置く
public struct MawaruConfirmButton: View {
    @Environment(\.mawaruLanguage) private var language
    let action: () -> Void

    public init(action: @escaping () -> Void) { self.action = action }

    public var body: some View {
        Button(role: .confirm, action: action) {
            MawaruIcon.check.image
        }
        .accessibilityLabel(language == .ja ? "完了" : "Done")
    }
}

/// まとめて置くとき用：左上に閉じる、あれば右上に決定
public struct MawaruSheetToolbar: ToolbarContent {
    let onClose: () -> Void
    let onConfirm: (() -> Void)?

    public init(onClose: @escaping () -> Void, onConfirm: (() -> Void)? = nil) {
        self.onClose = onClose
        self.onConfirm = onConfirm
    }

    public var body: some ToolbarContent {
        ToolbarItem(placement: .cancellationAction) {
            MawaruCloseButton(action: onClose).accessibilityIdentifier("sheet-close")
        }
        if let onConfirm {
            ToolbarItem(placement: .confirmationAction) {
                MawaruConfirmButton(action: onConfirm).accessibilityIdentifier("sheet-confirm")
            }
        }
    }
}
