package dev.earshot.ui.controls

import android.content.Context
import android.media.AudioManager
import androidx.lifecycle.viewModelScope
import dev.earshot.core.HeadphoneEq
import dev.earshot.core.HeadphoneRepository
import dev.earshot.core.HeadphoneState
import dev.earshot.core.ModeMeaning
import dev.earshot.core.ModeResolver
import dev.earshot.core.ModeSetting
import dev.earshot.core.NoiseSettings
import dev.earshot.ui.common.EarshotViewModel
import dev.earshot.ui.common.UiMessenger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class ControlMode { QUIET, AWARE, HIGH, LOW, OFF }
internal data class ModeChoice(val index: Int, val mode: ControlMode)
internal const val DEFAULT_VOLUME_LIMIT = 50
internal data class Volume(val level: Int, val max: Int) {
    val percent get() = level * 100 / max
    fun allowed(percent: Int) = max * percent / 100
}

internal class ControlsModel(
    private val headphones: HeadphoneRepository,
    messenger: UiMessenger,
    context: Context,
) : EarshotViewModel(messenger) {
    val state = headphones.state
    private val audio = context.applicationContext.getSystemService(AudioManager::class.java)
    private val settings = context.applicationContext.getSharedPreferences("earshot_controls", Context.MODE_PRIVATE)
    private val limit = MutableStateFlow(settings.getInt("volume_limit", DEFAULT_VOLUME_LIMIT).coerceIn(0, 100))
    val volumeLimit = limit.asStateFlow()
    private val output = MutableStateFlow<Volume?>(null)
    val volume = output.asStateFlow()

    fun reloadVolume() {
        viewModelScope.launch {
            output.value = withContext(Dispatchers.IO) { readVolume() }
        }
    }

    fun setVolume(level: Int) = launchCatching {
        output.value = withContext(Dispatchers.IO) {
            val current = readVolume() ?: return@withContext null
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, level.coerceIn(0, current.allowed(limit.value)), 0)
            readVolume()
        }
    }

    private fun readVolume(): Volume? {
        if (audio.isVolumeFixed) return null
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return if (max > 0) Volume(audio.getStreamVolume(AudioManager.STREAM_MUSIC), max) else null
    }

    suspend fun candidates() = headphones.deviceCandidates().filter {
        it.isAudioDevice || it.looksLikeBose || it.address == state.value.connection.deviceAddress
    }

    fun chooseDevice(address: String, name: String?) = launchCatching { headphones.chooseDevice(address, name) }

    fun saveVolumeLimit(percent: Int) = launchCatching {
        require(percent in 0..100)
        withContext(Dispatchers.IO) {
            check(settings.edit().putInt("volume_limit", percent).commit()) { "Could not save the volume limit." }
        }
        limit.value = percent
    }

    fun refresh() {
        reloadVolume()
        if (state.value.isConnected) launchCatching { headphones.refresh() }
        else headphones.connect()
    }

    fun mode(index: Int) = launchCatching { headphones.setMode(index) }
    fun noise(settings: NoiseSettings) = launchCatching { headphones.setNoise(settings) }
    fun equalizer(settings: HeadphoneEq) = launchCatching { headphones.setEq(settings) }
}

internal fun HeadphoneState.modeChoices(): List<ModeChoice> {
    if (!isConnected || !capabilities.listeningModes) return emptyList()
    val legacySteps = modes.any { it.isPreset && it.name == "Low" } &&
        modes.any { it.isPreset && it.name == "High" }
    return modes.filter { it.isConfigured && it.isPreset }.mapNotNull { mode ->
        val label = when (ModeResolver.meaningOf(mode)) {
            ModeMeaning.QUIET -> if (legacySteps) ControlMode.HIGH else ControlMode.QUIET
            ModeMeaning.AWARE -> ControlMode.AWARE
            ModeMeaning.OFF -> ControlMode.OFF
            ModeMeaning.CUSTOM -> if (legacySteps && mode.name == "Low") ControlMode.LOW else null
            ModeMeaning.ADAPTIVE -> null
        } ?: return@mapNotNull null
        ModeChoice(mode.index, label)
    }.distinctBy { it.mode }
}

internal fun HeadphoneState.adjustableNoise(): NoiseSettings? {
    if (!isConnected || !capabilities.noiseCancelling) return null
    val mode = currentMode
    val editableLevel = mode?.isEditable == true &&
        (mode.changeableSettings?.contains(ModeSetting.CANCELLING_LEVEL) != false)
    if (!capabilities.liveNoiseControl && !editableLevel) return null
    return noise?.takeIf { it.ancEnabled && !it.windBlock }
}
