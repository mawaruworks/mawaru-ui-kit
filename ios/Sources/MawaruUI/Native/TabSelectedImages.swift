import SwiftUI
import UIKit

/*
 * 標準のタブバーの「選んでいるときの絵」（塗り）。
 *
 * iOS 26 の標準のタブバーは、タブの項目に image（線）と selectedImage（塗り）を別々に渡しておくと、
 * レンズの中に塗り、外に線を描く。なのでレンズを指でなぞっているあいだ、レンズにかかった部分だけ塗りになる。
 * SwiftUI の Tab は絵を1枚しか渡せないので、ラベルには線の絵を渡し、塗りの絵はこれで UIKit のタブの項目に直接入れる。
 *
 *   TabView(selection: $tab) {
 *       Tab(value: 0) { … } label: { Label("ホーム") { MawaruIcon.widgets.image } }
 *       …
 *   }
 *   .mawaruTabSelectedImages([MawaruIcon.widgetsFilled.uiImage(), …], selection: tab)
 *
 * 並びはタブの順（検索タブなど、塗りのないタブは後ろに置くか nil）。
 */
public extension View {
    /// 標準のタブバーの各タブに、選んでいるときの絵（塗り）を渡す。selection は選んでいるタブ（変わったときに入れ直すため）
    func mawaruTabSelectedImages<Selection: Hashable>(_ images: [UIImage?], selection: Selection) -> some View {
        background {
            // 線の絵から塗りの絵を作るのは Finder の中で、絵が変わったときだけ（毎回作ると、描き直しのたびに
            // 別の絵として3つとも入れ直され、タブバーが組み直されて重かった。Nook 2026-12-30）
            TabSelectedImages(images: images, tick: selection.hashValue)
                .frame(width: 0, height: 0)
                .accessibilityHidden(true)
        }
    }
}

private struct TabSelectedImages: UIViewControllerRepresentable {
    let images: [UIImage?]
    let tick: Int

    func makeUIViewController(context: Context) -> Finder { Finder() }

    func updateUIViewController(_ finder: Finder, context: Context) {
        finder.images = images
        finder.apply()
    }

    final class Finder: UIViewController {
        /// 渡された絵（UIImage(named:) は同じものを返すので、同じかは === で見る）
        var images: [UIImage?] = [] {
            didSet {
                let same = oldValue.count == images.count && zip(oldValue, images).allSatisfy { $0 === $1 }
                if !same { templates = images.map { $0?.withRenderingMode(.alwaysTemplate) } }
            }
        }
        /// タブの項目に入れる塗りの絵。渡された絵が変わったときだけ作り直す
        private var templates: [UIImage?] = []

        override func viewDidAppear(_ animated: Bool) {
            super.viewDidAppear(animated)
            apply()
        }

        /// SwiftUI がタブの項目を作り直すことがあるので、描き直しのたびに、SwiftUI が入れたあとで上書きする
        func apply() {
            DispatchQueue.main.async { [weak self] in
                guard let self, let tabs = self.findTabBarController() else { return }
                for (i, controller) in (tabs.viewControllers ?? []).enumerated() where i < self.templates.count {
                    guard let image = self.templates[i] else { continue }
                    if controller.tabBarItem.selectedImage !== image { controller.tabBarItem.selectedImage = image }
                }
            }
        }

        /// 自分の上か、窓のいちばん下から、タブの UITabBarController を探す
        private func findTabBarController() -> UITabBarController? {
            if let tabs = tabBarController { return tabs }
            var queue: [UIViewController] = view.window?.rootViewController.map { [$0] } ?? []
            while !queue.isEmpty {
                let vc = queue.removeFirst()
                if let tabs = vc as? UITabBarController { return tabs }
                queue += vc.children
                if let presented = vc.presentedViewController { queue.append(presented) }
            }
            return nil
        }
    }
}
