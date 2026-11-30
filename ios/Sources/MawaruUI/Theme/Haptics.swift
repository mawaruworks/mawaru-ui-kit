import UIKit

/*
 * 触覚（spec 7）。鳴らす場面は Android と同じ、鳴らし方は iOS 標準（UIFeedbackGenerator）。
 * - 普通のタップ・タブの切り替えでは鳴らさない
 * - 削除など結果が出た瞬間：confirm
 * - メニューを長押しで開いた瞬間・ドックのスクラブに入ったとき：press
 * - 滑らせて項目・タブ・区切りをまたぐとき：tick
 * - 端に当たって止まったとき（ステッパーなど）：reject
 */
@MainActor
public enum MawaruHaptics {
    private static let selection = UISelectionFeedbackGenerator()
    private static let light = UIImpactFeedbackGenerator(style: .light)
    private static let medium = UIImpactFeedbackGenerator(style: .medium)
    private static let notify = UINotificationFeedbackGenerator()

    /// 滑らせて項目をまたぐ（Android の SegmentFrequentTick）
    public static func tick() { selection.selectionChanged() }
    /// 長押しで開いた・スクラブに入った（Android の LongPress / GestureThresholdActivate）
    public static func press() { medium.impactOccurred() }
    /// 軽い手応え（Android の ContextClick）
    public static func soft() { light.impactOccurred() }
    /// 結果が出た瞬間（Android の Confirm）
    public static func confirm() { notify.notificationOccurred(.success) }
    /// 端に当たって止まった（Android の Reject）
    public static func reject() { notify.notificationOccurred(.warning) }
    /// 動かす前に呼ぶと遅れが減る
    public static func prepare() { selection.prepare(); light.prepare() }
}
