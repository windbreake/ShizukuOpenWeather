package app.weather.android.data

import org.json.JSONObject

/** Numeric strings are common in v7; blank/null/invalid values must not become zero. */
internal fun JSONObject.weatherNumber(key: String): Double? =
    if (isNull(key)) null else optString(key).toDoubleOrNull()?.takeIf { it.isFinite() }

internal fun JSONObject.cleanString(key: String): String =
    if (isNull(key)) "" else optString(key).trim().takeUnless { it == "null" }.orEmpty()

internal fun selectAirIndex(root: JSONObject?): JSONObject? {
    val items = root?.optJSONArray("indexes") ?: return null
    val indexes = (0 until items.length()).mapNotNull { items.optJSONObject(it) }
        .filter { (it.weatherNumber("aqi") ?: -1.0) >= 0 }
    return indexes.firstOrNull { it.cleanString("code") == "cn-mee" }
        ?: indexes.firstOrNull { it.cleanString("code") != "qaqi" }
        ?: indexes.firstOrNull()
}

internal fun pollutantSummary(root: JSONObject?): String? {
    val items = root?.optJSONArray("pollutants") ?: return null
    return (0 until items.length()).mapNotNull { index ->
        val item = items.optJSONObject(index) ?: return@mapNotNull null
        val concentration = item.optJSONObject("concentration") ?: return@mapNotNull null
        val value = concentration.weatherNumber("value")?.takeIf { it >= 0 } ?: return@mapNotNull null
        val unit = concentration.cleanString("unit")
        val name = item.cleanString("name")
        if (name.isBlank()) null else "$name $value $unit".trim()
    }.joinToString(" · ").takeIf { it.isNotBlank() }
}
