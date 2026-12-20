鸿福蓝牙雷达：HTML UI + Android BLE 原生桥接

本方案保留 HTML/CSS/JavaScript 雷达界面，Android 原生部分只负责真实 BLE 扫描并把 RSSI 回调给网页。普通 Android Chrome 网页不能直接读取 BLE 扫描回调 RSSI，所以需要安装一次 APK 容器。

构建：
1. 安装 Android Studio（建议最新版稳定版）和 Android SDK 35。
2. Android Studio > Open，打开解压后的 HongfuBleRadar_Hybrid 文件夹。
3. 等待 Gradle Sync 完成（首次需联网下载插件）。
4. Build > Build Bundle(s) / APK(s) > Build APK(s)。
5. APK：app/build/outputs/apk/debug/app-debug.apk
6. 安装手机，打开蓝牙并授予“附近设备”权限。
7. ESP32-C3 必须广播 BLE 设备名 HONGFU-FINDER；启动 APP 后点击“开始真实扫描”。

注意：
- 当前交付 Android Studio 项目源码，不是已编译 APK。
- 如果 ESP32 广播名称不匹配，需同步修改 MainActivity.kt 的 targetName。
- 目前用设备名称过滤，广播包必须在主广播包中包含 Local Name。若设备名称只在 Scan Response 中，部分手机/系统可能无法按名称过滤；届时改为先扫描全部设备再检查 scanRecord.deviceName。
- RSSI 距离估算不精确，环境影响很大。


云端自动编译 APK（无需本机安装 Android Studio）：
1. 将整个项目上传到自己的 GitHub 仓库（仓库根目录应包含 settings.gradle.kts）。
2. 推送到 main 分支，或在 GitHub 仓库 Actions 页面手动运行 “Build Android APK”。
3. 等待工作流完成，在该次运行页面的 Artifacts 下载 hongfu-ble-radar-debug-apk。
4. 解压得到 app-debug.apk，传到 Android 手机安装。
说明：这是未签名的 debug APK，适合测试安装；云端构建仍需用户自行触发 GitHub Actions。
