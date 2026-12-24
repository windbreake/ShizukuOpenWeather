# Android 天气数据源

在 Android 设置页选择数据源，填写自己的 Key 后点击“保存设置并刷新”。Key 使用现有 Android Keystore 设置存储加密保存在本机。

| 数据源 | 凭据 | 当前接入范围 |
| --- | --- | --- |
| Open-Meteo | 不需要 Key | 实况、逐小时、每日预报、US AQI |
| 和风天气 | API Host、API Key | 实况、逐小时、每日预报、可选空气质量和官方预警 |
| OpenWeatherMap | API Key | Current Weather、5-day / 3-hour Forecast、可选 Air Pollution |
| WeatherAPI.com | API Key | Forecast API（请求 3 天）、逐小时、可选空气质量与预警 |

## 数据解释

- OpenWeatherMap 免费预报接口为三小时间隔；首页显示接下来四个预报点，不会插值冒充逐小时实测。每日高低温由返回的预报点聚合，尤其当天剩余时段不代表全天极值。
- WeatherAPI.com 实际可用天数、空气质量、预警取决于账号套餐和地区，界面按返回的实际天数显示。
- OpenWeatherMap 空气质量为 1–5 等级，WeatherAPI.com US EPA 为 1–6 等级。界面保留等级标签，不将等级转换为伪造的 0–500 AQI 数值。
- 不自动混用不同天气源；切换来源后使用独立缓存身份。
- 新增源需要用户自己的有效 Key。没有 Key 的编译或离线检查不能替代真实接口联调。

## 设计参考

参考 [KDE Human Interface Guidelines](https://develop.kde.org/hig/) 的“默认简洁、按需强大”、清晰导航和状态反馈原则。Android 端继续使用 Jetpack Compose，不引入 KDE/Qt 运行时。
