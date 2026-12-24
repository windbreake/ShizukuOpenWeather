package app.weather.android.data

import app.weather.android.model.LifeIndex
import kotlin.math.roundToInt

/** Derives practical life index suggestions when a provider does not expose an official indices API. */
internal object LifeIndexEstimator {
    fun estimate(
        feelsLikeTemp: Double?,
        currentTemp: Double,
        uvIndex: Double?,
        precipitationChance: Int,
        windSpeedKph: Int,
        airQualityIndex: Int,
    ): List<LifeIndex> {
        val temp = feelsLikeTemp ?: currentTemp
        val (dressingCategory, dressingText) = when {
            temp <= -10 -> "严寒" to "气温极低，建议穿羽绒服、厚毛衣及保暖裤，注意防风防冻。"
            temp <= 0 -> "寒冷" to "天气寒冷，建议穿厚棉服或羽绒服，搭配围巾手套。"
            temp <= 10 -> "较冷" to "早晚偏冷，建议穿大衣、薄羽绒或抓绒外套。"
            temp <= 18 -> "凉爽" to "体感凉爽，建议穿风衣、夹克或针织衫等春秋装。"
            temp <= 25 -> "舒适" to "温度适宜，长袖衬衫或薄外套即可。"
            temp <= 30 -> "偏热" to "天气较热，建议穿轻薄透气的短袖衣物。"
            else -> "炎热" to "气温较高，建议穿清凉短袖并注意防暑补水。"
        }

        val (sportCategory, sportText) = when {
            precipitationChance >= 60 -> "较不宜" to "降雨概率较高，建议改为室内运动。"
            airQualityIndex > 150 -> "不宜" to "空气污染较重，请避免剧烈户外运动。"
            temp <= -8 || temp >= 34 -> "较不宜" to "体感温度偏极端，户外运动请注意时间与防护。"
            windSpeedKph >= 35 -> "较不宜" to "风力较大，户外运动请留意防风与安全。"
            else -> "适宜" to "气象条件较为适合户外活动，注意适度补水。"
        }

        val (carWashCategory, carWashText) = when {
            precipitationChance >= 50 -> "不宜" to "近期有降雨可能，洗车后易再次弄脏。"
            windSpeedKph >= 35 -> "较不宜" to "风力较大，沙尘易附着车身。"
            else -> "适宜" to "近期降水概率较低，适合洗车。"
        }

        return buildList {
            add(LifeIndex("3", "穿衣指数", dressingCategory, dressingText, estimated = true))
            if (uvIndex != null && uvIndex.isFinite()) {
                val roundedUv = (uvIndex * 10).roundToInt() / 10.0
                val (uvCategory, uvText) = when {
                    uvIndex < 3 -> "最弱" to "紫外线较弱，一般无需特别防护。"
                    uvIndex < 6 -> "中等" to "紫外线指数 $roundedUv，外出建议涂抹防晒霜或佩戴墨镜。"
                    uvIndex < 8 -> "较强" to "紫外线指数 $roundedUv，建议做好遮阳与防晒措施。"
                    uvIndex < 11 -> "很强" to "紫外线指数 $roundedUv，正午前后尽量减少暴晒。"
                    else -> "极强" to "紫外线指数 $roundedUv，请尽量避免阳光直射。"
                }
                add(LifeIndex("5", "紫外线指数", uvCategory, uvText, estimated = true))
            }
            add(LifeIndex("1", "运动指数", sportCategory, sportText, estimated = true))
            add(LifeIndex("2", "洗车指数", carWashCategory, carWashText, estimated = true))
        }
    }
}
