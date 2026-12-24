<p align="center">
  <img src="apps/android/src/main/res/drawable-nodpi/app_icon_source.png" alt="Shizuku Weather" width="96">
</p>

<h1 align="center">Shizuku Weather</h1>

<p align="center">
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/License-MIT-3daee9.svg"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3ddc84.svg">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0-7f52ff.svg">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285f4.svg">
</p>

<p align="center">
  <a href="README.md">English</a> | <strong>简体中文</strong> | <a href="README.ja.md">日本語</a>
</p>

一个简洁轻量的 Android 天气应用，基于 Kotlin 与 Jetpack Compose 构建。默认免密接入 Open-Meteo 开箱即用，同时支持和风天气、OpenWeatherMap 与 WeatherAPI.com，提供本机加密密钥存储与可自定义首页卡片。

## 功能

- **多数据源天气**：默认免费使用 **Open-Meteo**，也可切换至 **和风天气**、**OpenWeatherMap** 与 **WeatherAPI.com**。API Key 通过 Android Keystore 加密保存在本机。
- **自定义首页卡片**：支持在首页底部直接勾选和排序磁贴卡片，包括详情指标、官方预警、24 小时分时预报、空气质量、生活指数、日出日落与月相、Windy 雷达入口以及 7 日预报。
- **地点搜索与定位**：支持全球城市及区县搜索（Open-Meteo 地理编码，可选高德 Web API），支持保存多个地点或一键使用当前位置。
- **外观与动效**：支持跟随系统 / 浅色 / 深色主题、自定义背景图片与文字对比增强、半透明卡片透明度调节以及流畅的页面转场动画。
- **多语言支持**：内置 **简体中文**、**English**、**日本語** 三套界面语言，默认 **跟随系统**，也支持在设置中即时切换。
- **离线缓存与检查更新**：自动缓存本地数据用于断网兜底；支持在设置中对比 GitHub Releases 检查新版本并弹出更新详情窗。

## 项目结构

```mermaid
flowchart LR
    UI["Compose 界面<br/>(ui/)"] --> VM["WeatherViewModel"]
    VM --> REPO["WeatherRepository"]
    REPO --> DB[("SQLite 缓存<br/>(WeatherDatabase.kt)")]
    REPO --> STORE["加密设置存储<br/>(SecureSettingsStore.kt)"]
    REPO --> CLIENT["WeatherApiClient"]
    CLIENT --> OM["Open-Meteo"]
    CLIENT --> QW["和风天气"]
    CLIENT --> OWM["OpenWeatherMap"]
    CLIENT --> WA["WeatherAPI.com"]
```

```text
ShizukuOpenWeather/
├── apps/android/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/app/weather/android/
│       │   ├── MainActivity.kt
│       │   ├── WeatherViewModel.kt
│       │   ├── data/                  # 多数据源、本地缓存、加密存储、更新检查
│       │   ├── model/                 # 数据模型、JSON 序列化、天气码映射
│       │   └── ui/                    # 首页、地点、设置、关于、开源协议、主题
│       └── res/
│           ├── values/                # English（默认兜底）
│           ├── values-zh/             # 简体中文
│           ├── values-ja/             # 日本語
│           ├── drawable-nodpi/        # 应用图标资源
│           └── xml/locales_config.xml # Android 13+ 系统级应用语言配置
├── docs/
│   ├── android-weather-providers.md   # 数据源配置说明
│   └── licenses/                      # 第三方数据许可声明
├── build.gradle.kts
├── settings.gradle.kts
└── LICENSE
```

## 使用指南

### 1. 安装

前往 [GitHub Releases](https://github.com/windbreake/ShizukuOpenWeather/releases) 下载最新 APK，安装至 Android 8.0+（`minSdk = 26`）设备即可使用。

### 2. 配置数据源

> **推荐使用：[和风天气 API](https://dev.qweather.com/)** —— 数据维度更完整（支持实况、逐小时与每日预报、可选空气质量及官方灾害预警）。应用默认使用免密 Open-Meteo，开箱即可体验；如需更佳体验，建议切换至和风天气。
>
> - **和风天气开放平台**：https://dev.qweather.com/
> - **和风天气开发文档**：https://dev.qweather.com/docs/api/

- **和风天气（推荐）**：前往 [和风天气开放平台](https://dev.qweather.com/) 注册并创建项目凭据，参考 [开发文档](https://dev.qweather.com/docs/api/) 获取 **API Key** 与专属 **API Host** 后，在 **设置 → 气象数据来源** 中填写。
- **Open-Meteo（默认）**：无需任何 API Key，打开即可直接获取天气与空气质量。
- **OpenWeatherMap / WeatherAPI.com**：在 **设置 → 气象数据来源** 中切换并填入对应的 API Key。密钥仅加密保存在本机。
- **高德 Web API（可选）**：填写后可增强国内区县级地点搜索精度。

各数据源支持的字段差异详见 [`docs/android-weather-providers.md`](docs/android-weather-providers.md)。

### 3. 本地构建

需要 JDK 17+（或 21）、Android SDK 35 与 Gradle 8.9。

```bash
git clone https://github.com/windbreake/ShizukuOpenWeather.git
cd ShizukuOpenWeather
gradle :apps:android:assembleDebug
```

构建产物位于 `apps/android/build/outputs/apk/debug/android-debug.apk`。

## 测试

```bash
gradle :apps:android:testDebugUnitTest :apps:android:lintDebug
```

## 开源协议

[MIT License](LICENSE)
