// swift-tools-version: 5.10
// まわる UI キットの iOS 版（SwiftUI）。部品はこのライブラリ MawaruUI に置き、見本アプリ（App/）とキットを使うアプリの両方が読み込む。
import PackageDescription

let package = Package(
    name: "MawaruUI",
    defaultLocalization: "en",
    platforms: [.iOS("26.0")],
    products: [
        .library(name: "MawaruUI", targets: ["MawaruUI"]),
    ],
    targets: [
        .target(
            name: "MawaruUI",
            resources: [
                .copy("Resources/Fonts"),
                .copy("Resources/Allo-OFL.txt"),
                .copy("Resources/MawaruSans-OFL.txt"),
                .copy("Resources/Tabler-LICENSE.txt"),
            ]
        ),
        .testTarget(name: "MawaruUITests", dependencies: ["MawaruUI"]),
    ]
)
