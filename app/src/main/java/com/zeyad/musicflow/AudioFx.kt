package com.zeyad.musicflow

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

data class EqSettings(
    val enabled: Boolean = true,
    val presetId: String = EqPresets.BALANCED_ID,
    val customGains: List<Float> = emptyList(),
    val bass: Int = 0,          // 0..1000
    val virtualizer: Int = 0,   // 0..1000
    val loudnessMb: Int = 0,    // 0..AudioFx.MAX_LOUDNESS_MB
)

/** مواصفات المعادل على الجهاز ده: الترددات ومدى الكسب والمؤثرات المدعومة. */
data class EqInfo(
    val centerFreqsHz: List<Int>,
    val minDb: Float,
    val maxDb: Float,
    val bassSupported: Boolean,
    val virtualizerSupported: Boolean,
    val loudnessSupported: Boolean,
)

/**
 * بيربط المعادل والمؤثرات بجلسة الصوت بتاعة المشغّل ويحفظ الإعدادات.
 * التطبيق والـ Service في نفس الـ process، فمفيش حاجة للتواصل بين العمليات.
 */
object AudioFx {
    const val MAX_STRENGTH = 1000
    const val MAX_LOUDNESS_MB = 800

    var info by mutableStateOf<EqInfo?>(null)
        private set
    var settings by mutableStateOf(EqSettings())
        private set

    private var prefs: SharedPreferences? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null

    fun init(context: Context) {
        if (prefs != null) return
        val stored = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = stored
        settings = readSettings(stored)
    }

    @Synchronized
    fun attach(audioSessionId: Int) {
        releaseEffects()
        if (audioSessionId == 0) return
        equalizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
        loudness = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
        info = equalizer?.let { buildInfo(it) }
        applyAll()
    }

    @Synchronized
    fun release() {
        releaseEffects()
        info = null
    }

    // ---------------------------------------------------------------- تغيير الإعدادات
    fun setEnabled(enabled: Boolean) = update { it.copy(enabled = enabled) }

    fun selectPreset(id: String) {
        if (id == EqPresets.CUSTOM_ID) {
            val seed = info?.let { gainsFor(settings, it) } ?: emptyList()
            update { it.copy(presetId = id, customGains = seed) }
        } else {
            update { it.copy(presetId = id) }
        }
    }

    fun setBandGain(band: Int, db: Float) {
        val current = info?.let { gainsFor(settings, it) } ?: return
        if (band !in current.indices) return
        val edited = current.toMutableList().also { it[band] = db }
        update { it.copy(presetId = EqPresets.CUSTOM_ID, customGains = edited) }
    }

    fun setBass(value: Int) = update { it.copy(bass = value) }
    fun setVirtualizer(value: Int) = update { it.copy(virtualizer = value) }
    fun setLoudness(valueMb: Int) = update { it.copy(loudnessMb = valueMb) }
    fun reset() = update { EqSettings() }

    /** الكسب الفعلي (dB) لكل باند على الجهاز، حسب الإعداد الجاهز أو المخصص. */
    fun gainsFor(settings: EqSettings, info: EqInfo): List<Float> {
        val bands = info.centerFreqsHz.size
        if (settings.presetId == EqPresets.CUSTOM_ID) {
            return if (settings.customGains.size == bands) settings.customGains else List(bands) { 0f }
        }
        val preset = EqPresets.byId(settings.presetId)
        return info.centerFreqsHz.map { preset.gainAt(it).coerceIn(info.minDb, info.maxDb) }
    }

    // ---------------------------------------------------------------- داخلي
    private fun update(transform: (EqSettings) -> EqSettings) {
        settings = transform(settings)
        persist(settings)
        applyAll()
    }

    @Synchronized
    private fun applyAll() {
        val s = settings
        val eqInfo = info
        equalizer?.let { eq ->
            runCatching {
                eq.setEnabled(s.enabled)
                if (eqInfo != null) {
                    gainsFor(s, eqInfo).forEachIndexed { band, db ->
                        eq.setBandLevel(band.toShort(), (db * 100).roundToInt().toShort())
                    }
                }
            }
        }
        bassBoost?.let { effect ->
            runCatching {
                if (effect.strengthSupported) effect.setStrength(s.bass.toShort())
                effect.setEnabled(s.enabled && s.bass > 0)
            }
        }
        virtualizer?.let { effect ->
            runCatching {
                if (effect.strengthSupported) effect.setStrength(s.virtualizer.toShort())
                effect.setEnabled(s.enabled && s.virtualizer > 0)
            }
        }
        loudness?.let { effect ->
            runCatching {
                effect.setTargetGain(s.loudnessMb)
                effect.setEnabled(s.enabled && s.loudnessMb > 0)
            }
        }
    }

    private fun buildInfo(eq: Equalizer): EqInfo {
        val range = eq.bandLevelRange
        return EqInfo(
            centerFreqsHz = (0 until eq.numberOfBands.toInt()).map { eq.getCenterFreq(it.toShort()) / 1000 },
            minDb = range[0] / 100f,
            maxDb = range[1] / 100f,
            bassSupported = bassBoost?.strengthSupported == true,
            virtualizerSupported = virtualizer?.strengthSupported == true,
            loudnessSupported = loudness != null,
        )
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudness?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudness = null
    }

    private fun persist(s: EqSettings) {
        val editor = prefs?.edit() ?: return
        editor.putBoolean(KEY_ENABLED, s.enabled)
        editor.putString(KEY_PRESET, s.presetId)
        editor.putString(KEY_CUSTOM, s.customGains.joinToString(","))
        editor.putInt(KEY_BASS, s.bass)
        editor.putInt(KEY_VIRTUALIZER, s.virtualizer)
        editor.putInt(KEY_LOUDNESS, s.loudnessMb)
        editor.apply()
    }

    private fun readSettings(p: SharedPreferences) = EqSettings(
        enabled = p.getBoolean(KEY_ENABLED, true),
        presetId = p.getString(KEY_PRESET, null) ?: EqPresets.BALANCED_ID,
        customGains = p.getString(KEY_CUSTOM, "").orEmpty().split(",").mapNotNull { it.toFloatOrNull() },
        bass = p.getInt(KEY_BASS, 0),
        virtualizer = p.getInt(KEY_VIRTUALIZER, 0),
        loudnessMb = p.getInt(KEY_LOUDNESS, 0),
    )

    private const val PREFS_NAME = "audio_fx"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_PRESET = "preset"
    private const val KEY_CUSTOM = "custom"
    private const val KEY_BASS = "bass"
    private const val KEY_VIRTUALIZER = "virtualizer"
    private const val KEY_LOUDNESS = "loudness"
}
