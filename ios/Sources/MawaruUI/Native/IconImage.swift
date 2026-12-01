import SwiftUI
import UIKit

public extension MawaruIcon {
    /// iOS 標準の部品（タブバー・ツールバー・メニュー・Label など）に渡す画像。
    /// テンプレート画像なので、色は置いた場所の文字色・選択色に合わせて OS が塗る
    func uiImage(size: CGFloat = 24) -> UIImage {
        let path = SVGPathCache.path(for: self).cgPath
        let scale = size / 24
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: size, height: size))
        let image = renderer.image { ctx in
            let c = ctx.cgContext
            c.scaleBy(x: scale, y: scale)
            c.addPath(path)
            c.setStrokeColor(UIColor.black.cgColor)
            c.setFillColor(UIColor.black.cgColor)
            if isFilled {
                c.fillPath()
            } else {
                c.setLineWidth(MawaruIconView.stroke)
                c.setLineCap(.round)
                c.setLineJoin(.round)
                c.strokePath()
            }
        }
        return image.withRenderingMode(.alwaysTemplate)
    }

    /// SwiftUI の Image として（標準の Label・Tab・Menu の icon に）
    var image: Image { Image(uiImage: uiImage()) }
}
