import UIKit

/*
 * 戻る操作は iOS 標準（左端からのスワイプ）。キットはナビゲーションバーを自分で描くので
 * 標準のバーは隠すが、隠すと SwiftUI では左端スワイプまで効かなくなる。
 * ここで標準の戻るジェスチャーをそのまま生かす（動き・追従・取り消しは UIKit の標準のまま）。
 */
extension UINavigationController: @retroactive UIGestureRecognizerDelegate {
    override open func viewDidLoad() {
        super.viewDidLoad()
        interactivePopGestureRecognizer?.delegate = self
    }

    public func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        gestureRecognizer == interactivePopGestureRecognizer ? viewControllers.count > 1 : true
    }

}
