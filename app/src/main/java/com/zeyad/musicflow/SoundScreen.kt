package com.zeyad.musicflow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SoundScreen() {
    val settings = AudioFx.settings
    val info = AudioFx.info

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        ScreenTitle(stringResource(R.string.title_sound))
        EnhancementToggle(settings.enabled) { AudioFx.setEnabled(it) }

        if (info == null) {
            Text(
                text = stringResource(R.string.sound_unavailable),
                color = MutedText,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            PresetChips(settings.presetId) { AudioFx.selectPreset(it) }
            SectionLabel(stringResource(R.string.sound_bands))
            BandSliders(info, AudioFx.gainsFor(settings, info), settings.enabled)
            SectionLabel(stringResource(R.string.sound_effects))
            EffectsSliders(info, settings)
            TextButton(
                onClick = { AudioFx.reset() },
                modifier = Modifier.padding(horizontal = 8.dp),
            ) { Text(stringResource(R.string.reset_sound)) }
        }
    }
}

@Composable
private fun EnhancementToggle(enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.sound_enhancement),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = enabled, onCheckedChange = onChange)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = MutedText,
        fontSize = 13.sp,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun PresetChips(selectedId: String, onSelect: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(EqPresets.all, key = { it.id }) { preset ->
            FilterChip(
                selected = preset.id == selectedId,
                onClick = { onSelect(preset.id) },
                label = { Text(stringResource(preset.labelRes)) },
            )
        }
        item {
            FilterChip(
                selected = selectedId == EqPresets.CUSTOM_ID,
                onClick = { onSelect(EqPresets.CUSTOM_ID) },
                label = { Text(stringResource(R.string.preset_custom)) },
            )
        }
    }
}

@Composable
private fun BandSliders(info: EqInfo, gains: List<Float>, enabled: Boolean) {
    info.centerFreqsHz.forEachIndexed { index, hz ->
        val gain = gains.getOrElse(index) { 0f }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(formatFrequency(hz), fontSize = 13.sp, color = MutedText, modifier = Modifier.width(64.dp))
            Slider(
                value = gain.coerceIn(info.minDb, info.maxDb),
                onValueChange = { AudioFx.setBandGain(index, it) },
                valueRange = info.minDb..info.maxDb,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "%+.1f".format(Locale.US, gain),
                fontSize = 12.sp,
                color = MutedText,
                textAlign = TextAlign.End,
                modifier = Modifier.width(44.dp),
            )
        }
    }
}

@Composable
private fun EffectsSliders(info: EqInfo, settings: EqSettings) {
    if (info.bassSupported) {
        EffectSlider(
            label = stringResource(R.string.effect_bass),
            valueText = percent(settings.bass),
            value = settings.bass,
            max = AudioFx.MAX_STRENGTH,
            enabled = settings.enabled,
            onChange = { AudioFx.setBass(it) },
        )
    }
    if (info.virtualizerSupported) {
        EffectSlider(
            label = stringResource(R.string.effect_virtualizer),
            valueText = percent(settings.virtualizer),
            value = settings.virtualizer,
            max = AudioFx.MAX_STRENGTH,
            enabled = settings.enabled,
            onChange = { AudioFx.setVirtualizer(it) },
        )
    }
    if (info.loudnessSupported) {
        EffectSlider(
            label = stringResource(R.string.effect_loudness),
            valueText = "+%.1f dB".format(Locale.US, settings.loudnessMb / 100f),
            value = settings.loudnessMb,
            max = AudioFx.MAX_LOUDNESS_MB,
            enabled = settings.enabled,
            onChange = { AudioFx.setLoudness(it) },
        )
    }
}

@Composable
private fun EffectSlider(
    label: String,
    valueText: String,
    value: Int,
    max: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text(valueText, color = MutedText)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..max.toFloat(),
            enabled = enabled,
        )
    }
}

private fun percent(value: Int): String = "${value * 100 / AudioFx.MAX_STRENGTH}%"

private fun formatFrequency(hz: Int): String = when {
    hz < 1000 -> "${hz}Hz"
    hz % 1000 == 0 -> "${hz / 1000}kHz"
    else -> "%.1fkHz".format(Locale.US, hz / 1000f)
}
