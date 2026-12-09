package io.github.direraven1143.antigravityremote

import org.json.JSONArray
import org.json.JSONObject

data class QuickPhrase(
    val label: String,
    val prompt: String,
    val autoSubmit: Boolean = false
)

/**
 * Pure JSON codecs for user-customizable mobile quick phrases and Google account labels.
 */
object CustomQuickPhrases {
    val DEFAULT_PHRASES: List<QuickPhrase> = listOf(
        QuickPhrase(
            label = "先给方案",
            prompt = "请先分析原因并给出修改方案，暂不要直接修改代码。",
            autoSubmit = false
        ),
        QuickPhrase(
            label = "中文简报",
            prompt = "请用简体中文简短汇报当前进展、改动文件与测试结果。",
            autoSubmit = true
        )
    )

    fun encodeJson(phrases: List<QuickPhrase>): String {
        val arr = JSONArray()
        for (item in phrases) {
            val label = item.label.trim()
            val prompt = item.prompt.trim()
            if (label.isEmpty() || prompt.isEmpty()) continue
            arr.put(
                JSONObject().apply {
                    put("label", label.take(24))
                    put("prompt", prompt.take(400))
                    put("autoSubmit", item.autoSubmit)
                }
            )
        }
        return arr.toString()
    }

    fun decodeJson(raw: String?): List<QuickPhrase> {
        if (raw == null) return DEFAULT_PHRASES
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<QuickPhrase>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val label = obj.optString("label", "").trim()
                val prompt = obj.optString("prompt", "").trim()
                if (label.isEmpty() || prompt.isEmpty()) continue
                result.add(
                    QuickPhrase(
                        label = label.take(24),
                        prompt = prompt.take(400),
                        autoSubmit = obj.optBoolean("autoSubmit", false)
                    )
                )
            }
            result
        }.getOrDefault(DEFAULT_PHRASES)
    }

    fun encodeAccountAliases(aliases: Map<Int, String>): String {
        val obj = JSONObject()
        for ((idx, name) in aliases) {
            if (idx < 0) continue
            val clean = name.trim().take(24)
            if (clean.isNotEmpty()) {
                obj.put(idx.toString(), clean)
            }
        }
        return obj.toString()
    }

    fun decodeAccountAliases(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = linkedMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val idx = k.toIntOrNull() ?: continue
                val alias = obj.optString(k, "").trim().take(24)
                if (idx >= 0 && alias.isNotEmpty()) {
                    out[idx] = alias
                }
            }
            out
        }.getOrDefault(emptyMap())
    }
}
