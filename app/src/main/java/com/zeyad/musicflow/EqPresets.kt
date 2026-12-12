package com.zeyad.musicflow

import androidx.annotation.StringRes
import kotlin.math.ln

/**
 * إعداد صوت جاهز: منحنى كسب (dB) عند ترددات قياسية.
 * بيتحوّل لأي عدد باندات في الجهاز بالاستيفاء على مقياس لوغاريتمي، فنفس الإعداد بيطلع صح على كل التليفونات.
 */
class EqPreset(val id: String, @StringRes val labelRes: Int, private val gains: List<Float>) {

    fun gainAt(hz: Int): Float {
        val freqs = EqPresets.FREQS
        if (hz <= freqs.first()) return gains.first()
        if (hz >= freqs.last()) return gains.last()
        val i = freqs.indexOfLast { it <= hz }
        val x0 = ln(freqs[i].toDouble())
        val x1 = ln(freqs[i + 1].toDouble())
        val t = ((ln(hz.toDouble()) - x0) / (x1 - x0)).toFloat()
        return gains[i] + (gains[i + 1] - gains[i]) * t
    }
}

object EqPresets {
    const val CUSTOM_ID = "custom"
    const val BALANCED_ID = "balanced"

    /** 32Hz .. 16kHz */
    val FREQS = listOf(32, 64, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    val all: List<EqPreset> = listOf(
        // منحنى هادي: جهير دافي + وضوح في الأصوات + هواء خفيف في الحدة (يناسب أغلب الأغاني والسماعات)
        preset(BALANCED_ID, R.string.preset_balanced, 1.0f, 1.5f, 1.0f, 0f, -0.5f, 0f, 0.5f, 1.0f, 1.5f, 1.0f),
        preset("flat", R.string.preset_flat, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        preset("bass", R.string.preset_bass, 6f, 6f, 4.5f, 2f, 0.5f, 0f, 0f, 0f, 0f, 0f),
        preset("vocal", R.string.preset_vocal, -3f, -3f, -2f, -0.5f, 1f, 2f, 3f, 3.5f, 1.5f, 0f),
        preset("rock", R.string.preset_rock, 4f, 4f, 3f, 1f, -1.5f, -0.5f, 1.5f, 3f, 4f, 3.5f),
        preset("pop", R.string.preset_pop, -1f, -0.5f, 1f, 2.5f, 3f, 2f, 0.5f, -1f, -1f, -1.5f),
        preset("hiphop", R.string.preset_hiphop, 5f, 5f, 4f, 1.5f, 0f, 1f, 1.5f, 0.5f, 1f, 2f),
        preset("electronic", R.string.preset_electronic, 4.5f, 4.5f, 3.5f, 0f, -2f, 1f, 0.5f, 2.5f, 4f, 3.5f),
        preset("classical", R.string.preset_classical, 1f, 1f, 1f, 0f, 0f, 0f, 0f, 0.5f, 2f, 2.5f),
        preset("treble", R.string.preset_treble, -1f, -1f, -0.5f, 0f, 0f, 0.5f, 2f, 3.5f, 5f, 5f),
        preset("voice", R.string.preset_voice, -6f, -5f, -3f, 0f, 1.5f, 3f, 3f, 1.5f, -1f, -3f),
        // تعويض ضعف السمع للجهير والحدة وقت الصوت الواطي
        preset("loudness", R.string.preset_loudness, 5f, 4.5f, 3f, 0.5f, 0f, 0f, 0.5f, 1.5f, 3f, 3.5f),
    )

    fun byId(id: String): EqPreset = all.firstOrNull { it.id == id } ?: all.first()

    private fun preset(id: String, @StringRes label: Int, vararg gains: Float): EqPreset {
        require(gains.size == FREQS.size) { "Preset $id must define ${FREQS.size} gains" }
        return EqPreset(id, label, gains.toList())
    }
}
