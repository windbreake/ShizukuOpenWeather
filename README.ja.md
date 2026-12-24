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
  <a href="README.md">English</a> | <a href="README.zh-CN.md">简体中文</a> | <strong>日本語</strong>
</p>

Kotlin と Jetpack Compose で構築したシンプルで軽量な Android 天気アプリです。API キー不要の Open-Meteo をデフォルトで備え、和風天気（QWeather）・OpenWeatherMap・WeatherAPI.com にも対応しています。

## 主な機能

- **マルチデータソース対応**：無料の **Open-Meteo** をデフォルトで使用し、**QWeather**・**OpenWeatherMap**・**WeatherAPI.com** に切り替え可能。API キーは Android Keystore で端末内に暗号化保存されます。
- **ホームカードのカスタマイズ**：ホーム画面下部から表示カード（詳細、公式警報、24 時間予報、大気質、生活指数、日の出・日の入と月齢、Windy レーダー、週間予報）のオン/オフと並び替えができます。
- **地域検索と現在地**：世界中の都市・市区町村を検索し（Open-Meteo ジオコーディング、任意の AMap Web API 対応）、複数地点の保存や GPS 現在地取得が可能です。
- **外観とアニメーション**：システム/ライト/ダークテーマ、カスタム背景画像と視認性強化オーバーレイ、半透明カードの不透明度調整、滑らかな画面遷移に対応。
- **多言語対応**：**英語**・**簡体字中国語**・**日本語** に対応し、**システムに従う** モードおよびアプリ内での即時切り替えが可能です。
- **オフラインキャッシュと更新確認**：ローカルに天気データをキャッシュしオフライン時にも表示可能。GitHub Releases を確認してアプリ内ダイアログで新バージョンを通知します。

## プロジェクト構成

```mermaid
flowchart LR
    UI["Compose UI<br/>(ui/)"] --> VM["WeatherViewModel"]
    VM --> REPO["WeatherRepository"]
    REPO --> DB[("SQLite キャッシュ<br/>(WeatherDatabase.kt)")]
    REPO --> STORE["暗号化設定<br/>(SecureSettingsStore.kt)"]
    REPO --> CLIENT["WeatherApiClient"]
    CLIENT --> OM["Open-Meteo"]
    CLIENT --> QW["QWeather"]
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
│       │   ├── data/                  # API ソース、キャッシュ、暗号化保存、更新確認
│       │   ├── model/                 # データモデル、JSON、天気コード変換
│       │   └── ui/                    # ホーム、地域、設定、このアプリについて、ライセンス
│       └── res/
│           ├── values/                # English（デフォルト）
│           ├── values-zh/             # 簡体字中国語
│           ├── values-ja/             # 日本語
│           ├── drawable-nodpi/        # アプリアイコン
│           └── xml/locales_config.xml # Android 13+ アプリ別言語設定
├── docs/
│   ├── android-weather-providers.md   # データソース設定メモ
│   └── licenses/                      # サードパーティデータライセンス
├── build.gradle.kts
├── settings.gradle.kts
└── LICENSE
```

## 使い方

### 1. インストール

[GitHub Releases](https://github.com/windbreake/ShizukuOpenWeather/releases) から最新の APK をダウンロードし、Android 8.0+（`minSdk = 26`）端末にインストールします。

### 2. データソース設定

> **推奨：[和風天気（QWeather）API](https://dev.qweather.com/)** —— 実況・時間別/週間予報に加え、大気質や公式警報まで最も充実したデータを取得できます。アプリは初期状態で API キー不要の Open-Meteo を利用しますが、より充実した体験には和風天気の利用を推奨します。
>
> - **QWeather 開発者プラットフォーム**：https://dev.qweather.com/
> - **QWeather API ドキュメント**：https://dev.qweather.com/en/docs/api/
> - **API Host 設定ガイド**：https://dev.qweather.com/en/docs/configuration/api-host/

- **QWeather（推奨）**：[QWeather 開発者プラットフォーム](https://dev.qweather.com/) でプロジェクトと認証情報を作成し、[API Host 設定ガイド](https://dev.qweather.com/en/docs/configuration/api-host/) および [API ドキュメント](https://dev.qweather.com/en/docs/api/) を参考に **API Key** と **API Host** を取得して、**設定 → 気象データソース** に入力してください。
- **Open-Meteo（デフォルト）**：API キー不要ですぐに利用できます。
- **OpenWeatherMap / WeatherAPI.com**：**設定 → 気象データソース** から切り替え、API キーを入力してください。キーは端末内に暗号化保存されます。
- **AMap Web API（任意）**：設定すると中国国内の市区町村検索を補強できます。

各データソースの対応項目の違いは [`docs/android-weather-providers.md`](docs/android-weather-providers.md) を参照してください。

### 3. ソースからビルド

JDK 17+（または 21）、Android SDK 35、Gradle 8.9 が必要です。

```bash
git clone https://github.com/windbreake/ShizukuOpenWeather.git
cd ShizukuOpenWeather
gradle :apps:android:assembleDebug
```

生成された APK は `apps/android/build/outputs/apk/debug/android-debug.apk` に出力されます。

## テスト

```bash
gradle :apps:android:testDebugUnitTest :apps:android:lintDebug
```

## ライセンス

[MIT License](LICENSE)
