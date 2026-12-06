<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="112" height="112" alt="影视熊应用图标">
</p>

<h1 align="center">影视熊手机版</h1>

<p align="center">面向 Android 手机的 MacCMS 影视客户端。接入自己的资源站，把浏览、追剧和播放放在一个应用里。</p>

<p align="center">
  <img src="https://img.shields.io/badge/版本-1.1.0-6656E8" alt="版本 1.1.0">
  <img src="https://img.shields.io/badge/Android-5.0%2B-167B55" alt="Android 5.0 及以上">
  <a href="LICENSE"><img src="https://img.shields.io/badge/许可证-MIT-343A46" alt="MIT 许可证"></a>
</p>

<p align="center">
  <a href="#快速开始">快速开始</a> ·
  <a href="#播放体验">播放体验</a> ·
  <a href="#项目结构">项目结构</a> ·
  <a href="#本地构建">本地构建</a>
</p>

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

1. 构建并安装下方生成的 APK。当前源码对应 **v1.1.0**。
2. 打开应用的 **设置中心**，进入资源站配置，添加自己的 MacCMS 服务器地址。
3. 返回首页，浏览分类或搜索影片，打开详情并选择线路和剧集。

影视熊需要接入可用的 MacCMS 视频 API。片库、线路和可下载内容取决于你配置的资源站。

## 项目结构

| 模块 | 职责 |
| --- | --- |
| [`:app`](app/) | **当前发布的影视熊手机版**。包含基于 Compose 的首页、筛选、详情、播放页和设置。 |
| [`:shared`](shared/) | 共享数据和业务逻辑，包括 MacCMS 接入、播放状态、离线下载和本地存储。 |
| [`:core`](core/) | 共享基础组件。 |
| [`:app-mobile`](app-mobile/) | 仓库中保留的独立应用模块，使用自己的包名和版本配置。 |

界面采用 **Kotlin · Jetpack Compose · Material 3**，通过 **Hilt** 注入依赖。网络和存储使用 **Retrofit · OkHttp · Room**，图片由 **Coil** 加载。

## 本地构建

准备 **JDK 17** 和 **Android SDK Platform 34**，在仓库根目录运行。

```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

| 产物 | 输出路径 |
| --- | --- |
| Debug | `app/build/outputs/apk/debug/影视熊-v1.1.0-debug.apk` |
| Release | `app/build/outputs/apk/release/影视熊-v1.1.0.apk` |

应用 ID 为 `com.yingshixiong.mobile`，当前 `versionCode` 为 `10100`。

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
