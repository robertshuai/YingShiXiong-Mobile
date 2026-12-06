# 影视熊手机版

影视熊是一款 Android 手机端 MacCMS 客户端。配置自己的 MacCMS API 后，可以浏览分类、搜索影片、查看详情和选集，并在应用内播放。应用包名为 `com.yingshixiong.mobile`，当前版本为 **1.1.0**（`versionCode 10100`）。

## 主要功能

- 分类筛选、站内搜索、收藏、播放记录和断点续播。
- 播放时左右滑动调整进度，左侧上下滑动调整亮度，右侧上下滑动调整媒体音量。
- 首页显示系统状态栏，播放页显示电量和电量百分比。
- 支持片头片尾跳过、投屏和离线下载。

## 技术栈

- **语言与界面**：Kotlin、Jetpack Compose、Material 3、Navigation Compose。
- **播放与图片**：AndroidX Media3（ExoPlayer、HLS）、Coil。
- **数据与网络**：Room、Retrofit、OkHttp。
- **依赖注入与构建**：Hilt、Gradle Wrapper。

## 本地构建

使用 JDK 17 和 Android SDK Platform 34。主应用位于 `:app` 模块。

```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

APK 输出到 `app/build/outputs/apk/`。配置 `signing.local.properties` 中的 `storeFile`、`storePassword`、`keyAlias` 和 `keyPassword` 后，Debug 和 Release 使用同一个签名。未配置时 Debug 使用 Android 默认调试签名，Release 生成未签名的 APK。签名配置和密钥库保存在本机。

## 许可证

本项目使用 [MIT 许可证](LICENSE)，版权声明见许可证文件。
