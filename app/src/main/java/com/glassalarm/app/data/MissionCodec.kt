package com.glassalarm.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** JSON mapping shared by SharedPreferences, alarm intents and the mission preview screen. */
object MissionCodec {

    fun toJson(m: Mission): JSONObject {
        val o = JSONObject()
            .put("id", m.id)
            .put("type", m.type.key)
            .put("gridSize", m.gridSize)
            .put("targetTiles", m.targetTiles)
            .put("phraseCount", m.phraseCount)
            .put("textLong", m.textLong)
            .put("mathCount", m.mathCount)
            .put("mathDifficulty", m.mathDifficulty)
            .put("barcodeScans", m.barcodeScans)
            .put("shakeCount", m.shakeCount)
            .put("shakeStrength", m.shakeStrength.toDouble())
        if (m.aiItems.isNotEmpty()) o.put("aiItems", JSONArray(m.aiItems))
        if (m.barcodeValue != null) o.put("barcodeValue", m.barcodeValue)
        if (m.barcodeFormat != null) o.put("barcodeFormat", m.barcodeFormat)
        return o
    }

    fun fromJson(o: JSONObject): Mission? {
        val type = MissionType.fromKey(o.optString("type", "")) ?: return null
        val itemsArr = o.optJSONArray("aiItems")
        val items = buildList {
            if (itemsArr != null) {
                for (j in 0 until itemsArr.length()) {
                    val v = itemsArr.optString(j, "")
                    if (v.isNotBlank()) add(v)
                }
            }
        }
        return Mission(
            id = o.optString("id", "").ifBlank { UUID.randomUUID().toString() },
            type = type,
            aiItems = items,
            barcodeValue = if (o.has("barcodeValue") && !o.isNull("barcodeValue")) o.getString("barcodeValue") else null,
            barcodeFormat = if (o.has("barcodeFormat") && !o.isNull("barcodeFormat")) o.getString("barcodeFormat") else null,
            gridSize = o.optInt("gridSize", 4).coerceIn(3, 6),
            targetTiles = o.optInt("targetTiles", 5).coerceIn(2, 12),
            phraseCount = o.optInt("phraseCount", 1).coerceIn(1, 3),
            textLong = o.optBoolean("textLong", false),
            mathCount = o.optInt("mathCount", 3).coerceIn(1, 5),
            mathDifficulty = o.optInt("mathDifficulty", 1).coerceIn(0, 2),
            barcodeScans = o.optInt("barcodeScans", 1).coerceIn(1, 3),
            shakeCount = o.optInt("shakeCount", 25).coerceIn(5, 100),
            shakeStrength = o.optDouble("shakeStrength", 12.5).toFloat().coerceIn(8f, 22f),
        )
    }
}
