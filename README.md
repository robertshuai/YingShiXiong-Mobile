<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="112" height="112" alt="影视熊应用图标">
</p>

<h1 align="center">影视熊手机版</h1>

<p align="center">把自己的片库带到手机上。从找片、选集到续播，都在影视熊里完成。</p>

<p align="center">
  <img src="https://img.shields.io/badge/版本-1.1.0-6656E8" alt="版本 1.1.0">
  <img src="https://img.shields.io/badge/Android-5.0%2B-167B55" alt="Android 5.0 及以上">
  <a href="#项目进展"><img src="https://img.shields.io/badge/状态-持续开发中-2867B2" alt="持续开发中"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/许可证-MIT-343A46" alt="MIT 许可证"></a>
</p>

<p align="center">
  <a href="https://github.com/robertshuai/YingShiXiong-Mobile/releases"><strong>下载 Android 安装包</strong></a> ·
  <a href="#为什么做影视熊">项目初衷</a> ·
  <a href="#快速开始">快速开始</a> ·
  <a href="#项目进展">项目进展</a> ·
  <a href="https://github.com/robertshuai/YingShiXiong-Mobile/issues">反馈与建议</a>
</p>

## 为什么做影视熊

> 我想做一个自己愿意每天打开的观影 App。

在手机上追剧，经常得在多个视频 App 之间切换。同一部剧的片源、会员和观看记录分散在不同平台，打开网页找片时，又容易被广告和弹窗打断。我想把有权访问的片源接入一个顺手的播放器，让找片、播放和续播都回到同一个地方。

影视熊就是这个想法的实践。我用 **Vibe Coding** 把日常观影时遇到的摩擦变成改进项，借助 AI 快速试做，再根据实际使用打磨。应用通过用户配置的 **MacCMS API** 读取片库，平台会员权益和内容访问权限仍由各服务提供方管理。

## 为手机观看优化

| 场景 | 你可以做什么 |
| --- | --- |
| **找片** | 按分类浏览和筛选，在已配置的资源站内搜索，打开详情查看简介、线路和选集。 |
| **接着看** | 收藏常看的影片，通过播放记录回到上次的进度。支持设置片头片尾跳过。 |
| **换个屏幕看** | 把播放投到兼容设备，也可以下载支持的内容供离线观看。 |
| **全屏播放** | 直接在画面上调进度、亮度和音量。播放页显示电量，首页保留手机系统状态栏。 |

## 播放体验

在视频画面上操作，无需先调出控制栏。

| 手势 | 操作 |
| --- | --- |
| 左右滑动 | 预览播放进度，松手后跳到对应位置 |
| 左半屏上下滑动 | 调整屏幕亮度 |
| 右半屏上下滑动 | 调整媒体音量 |

播放使用 **AndroidX Media3 / ExoPlayer**，支持 HLS 点播。切换剧集、线路以及恢复进度都在同一播放流程中完成。

## 快速开始

1. 打开 [GitHub Releases](https://github.com/robertshuai/YingShiXiong-Mobile/releases)，在正式版本的 **Assets** 中下载 APK 并安装。也可以[从源码构建正式版](#本地构建)。
2. 打开应用的 **设置中心**，进入资源站配置，添加自己的 MacCMS 服务器地址。
3. 返回首页，浏览分类或搜索影片，打开详情并选择线路和剧集。

影视熊需要接入可用的 MacCMS 视频 API。片库、线路和可下载内容取决于你配置的资源站。

## 项目进展

| 版本 | 状态 | 当前方向 |
| --- | --- | --- |
| **Android 手机版** | 持续维护与开发 | 打磨手机播放操作、资源站兼容性、投屏与离线体验。 |
| **Android TV 版** | 规划与开发中 | 面向电视大屏和遥控器操作，后续将以独立项目公开。 |

## 反馈与贡献

遇到播放、搜索、投屏或下载问题，欢迎通过 **GitHub Issues** 反馈。功能建议也欢迎提交，可以直接说清楚你在哪个场景遇到了什么麻烦，希望应用怎么处理。

- **报告 Bug**：附上应用版本、手机型号与 Android 版本、复现步骤，有截图或日志更好。提交前请遮盖站点凭据和个人信息。
- **提出功能建议**：描述实际使用场景、现在的操作方式，以及你希望得到的结果。

[浏览已有 Issues](https://github.com/robertshuai/YingShiXiong-Mobile/issues) · [提交反馈或功能建议](https://github.com/robertshuai/YingShiXiong-Mobile/issues/new)

## 项目结构

| 模块 | 职责 |
| --- | --- |
| [`:app`](app/) | **当前发布的影视熊手机版**。包含基于 Compose 的首页、筛选、详情、播放页和设置。 |
| [`:shared`](shared/) | 共享数据和业务逻辑，包括 MacCMS 接入、播放状态、离线下载和本地存储。 |
| [`:core`](core/) | 共享基础组件。 |
| [`:app-mobile`](app-mobile/) | 仓库中保留的独立应用模块，使用自己的包名和版本配置。 |

界面采用 **Kotlin · Jetpack Compose · Material 3**，通过 **Hilt** 注入依赖。网络和存储使用 **Retrofit · OkHttp · Room**，图片由 **Coil** 加载。

## 本地构建

准备 **JDK 17** 和 **Android SDK Platform 34**。每次打包前递增 `:app` 的 `versionName` 和 `versionCode`，然后在仓库根目录构建一个正式 APK。

```bash
./gradlew :app:assembleRelease
```

| 产物 | 输出路径 |
| --- | --- |
| Release | `app/build/outputs/apk/release/影视熊-v1.1.5.apk` |

应用 ID 为 `com.yingshixiong.mobile`，当前 `versionCode` 为 `10105`。

<details>
<summary>配置本地签名</summary>

在仓库根目录创建 `signing.local.properties`，填写你自己的签名配置。

```properties
storeFile=/absolute/path/to/your-keystore.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

配置后，Debug 和 Release 使用同一签名。没有本地配置时，Debug 使用默认调试签名，Release 生成未签名的 APK。签名文件和配置已通过 `.gitignore` 排除。

</details>

## 许可证

使用 [MIT 许可证](LICENSE)。原有版权声明见许可证文件。
