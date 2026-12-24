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
  <strong>English</strong> | <a href="README.zh-CN.md">简体中文</a> | <a href="README.ja.md">日本語</a>
</p>

A clean, lightweight Android weather app built with Kotlin and Jetpack Compose. It works out of the box with Open-Meteo (no API key required) and supports QWeather, OpenWeatherMap, and WeatherAPI.com with local encrypted credential storage and customizable dashboard cards.

## Features

- **Multi-Source Weather**: Defaults to free **Open-Meteo** with optional switching to **QWeather**, **OpenWeatherMap**, and **WeatherAPI.com**. API keys are encrypted locally with Android Keystore.
- **Customizable Home Cards**: Toggle and reorder dashboard tiles directly from the home screen — details, official alerts, 24-hour forecast, air quality, life indices, sunrise/sunset & moon phase, Windy radar shortcut, and 7-day forecast.
- **Location Search & GPS**: Search cities and districts globally (via Open-Meteo geocoding or optional AMap Web API) and switch between saved locations or your current GPS location.
- **Appearance & Motion**: Supports system/light/dark themes, custom wallpaper with contrast overlay boost, translucent cards with adjustable opacity, and smooth page transitions.
- **Multi-Language Support**: Full **English**, **Simplified Chinese**, and **Japanese** translations with **Follow System** mode and instant in-app switching.
- **Offline Fallback & Update Check**: Automatically caches weather data locally for offline viewing and checks GitHub Releases for new versions with an in-app update dialog.

## Project Structure

```mermaid
flowchart LR
    UI["Compose UI<br/>(ui/)"] --> VM["WeatherViewModel"]
    VM --> REPO["WeatherRepository"]
    REPO --> DB[("SQLite Cache<br/>(WeatherDatabase.kt)")]
    REPO --> STORE["Encrypted Settings<br/>(SecureSettingsStore.kt)"]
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
│       │   ├── data/                  # API sources, caching, encrypted store, update checker
│       │   ├── model/                 # Weather models, JSON codecs, code mappers
│       │   └── ui/                    # Dashboard, locations, settings, about, license, theme
│       └── res/
│           ├── values/                # English (default fallback)
│           ├── values-zh/             # Simplified Chinese
│           ├── values-ja/             # Japanese
│           ├── drawable-nodpi/        # App icon asset
│           └── xml/locales_config.xml # Per-app language config (Android 13+)
├── docs/
│   ├── android-weather-providers.md   # Provider setup notes
│   └── licenses/                      # Third-party data notices
├── build.gradle.kts
├── settings.gradle.kts
└── LICENSE
```

## Usage Guide

### 1. Install

Download the latest APK from [GitHub Releases](https://github.com/windbreake/ShizukuOpenWeather/releases) and install it on an Android 8.0+ (`minSdk = 26`) device.

### 2. Data Sources

> **Recommended: [QWeather API](https://dev.qweather.com/)** — for the most complete experience (real-time weather, hourly & daily forecasts, optional air quality, and official severe weather alerts). Open-Meteo remains the default so the app works immediately without setup.
>
> - **QWeather Developer Platform**: https://dev.qweather.com/
> - **QWeather API Documentation**: https://dev.qweather.com/en/docs/api/
> - **API Host Configuration**: https://dev.qweather.com/en/docs/configuration/api-host/

- **QWeather (recommended)**: Sign up at the [QWeather Developer Platform](https://dev.qweather.com/), create a project/credential to get your **API Key** and dedicated **API Host** (see the [API Host guide](https://dev.qweather.com/en/docs/configuration/api-host/) and [API docs](https://dev.qweather.com/en/docs/api/)), then enter them in **Settings → Weather Data Source**.
- **Open-Meteo (default)**: No API key needed. Works immediately after launch.
- **OpenWeatherMap / WeatherAPI.com**: Open **Settings → Weather Data Source**, select your provider, and enter your API Key. Keys are stored encrypted on-device and never leave it.
- **AMap Web API (optional)**: Enter a key in Settings to enhance Chinese district-level location search.

For detailed field differences between providers, see [`docs/android-weather-providers.md`](docs/android-weather-providers.md).

### 3. Build from Source

Requires JDK 17+ (or 21), Android SDK 35, and Gradle 8.9.

```bash
git clone https://github.com/windbreake/ShizukuOpenWeather.git
cd ShizukuOpenWeather
gradle :apps:android:assembleDebug
```

The built APK will be located at `apps/android/build/outputs/apk/debug/android-debug.apk`.

## Tests

```bash
gradle :apps:android:testDebugUnitTest :apps:android:lintDebug
```

## License

[MIT License](LICENSE)
