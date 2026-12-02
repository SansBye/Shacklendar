// swift-tools-version: 5.6
import PackageDescription

// Shacklendar iOS 版（Swift Playgrounds App 包格式）
// 打开方式：macOS 上用 Xcode 14+ 直接打开本文件夹；或 iPad/Mac 上用 Swift Playgrounds 4 打开。
// 如需上架 App Store，可在 Xcode 中新建 iOS App 工程并把 Sources 下所有文件加入即可。
let package = Package(
    name: "Shacklendar",
    platforms: [
        .iOS("16.0")
    ],
    products: [
        .iOSApplication(
            name: "Shacklendar",
            targets: ["Shacklendar"],
            bundleIdentifier: "com.shacklendar.app.ios",
            displayVersion: "1.0.0",
            bundleVersion: "1",
            supportedDeviceFamilies: [
                .pad,
                .phone
            ],
            supportedInterfaceOrientations: [
                .portrait
            ]
        )
    ],
    targets: [
        .executableTarget(
            name: "Shacklendar",
            path: "Sources"
        )
    ]
)
