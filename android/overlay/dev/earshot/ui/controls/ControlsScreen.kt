package dev.earshot.ui.controls

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.earshot.R
import dev.earshot.core.ConnectionStatus
import dev.earshot.core.HeadphoneCandidate
import dev.earshot.core.HeadphoneEq
import dev.earshot.ui.common.earshotViewModel
import dev.earshot.extras.HeadphoneLabels
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
internal fun ControlsRoute(
    contentPadding: PaddingValues,
    @StringRes setup: Int?,
    onSetup: () -> Unit,
) {
    val context = LocalContext.current
    val model = earshotViewModel { ControlsModel(it.headphones, it.messenger, context) }
    val headphone by model.state.collectAsStateWithLifecycle()
    val volume by model.volume.collectAsStateWithLifecycle()
    val volumeLimit by model.volumeLimit.collectAsStateWithLifecycle()
    var pickerOpen by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf(emptyList<HeadphoneCandidate>()) }
    LaunchedEffect(pickerOpen) {
        if (pickerOpen) candidates = runCatching { model.candidates() }.getOrDefault(emptyList())
    }
    DisposableEffect(context, model) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = model.reloadVolume()
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        model.reloadVolume()
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    // Discard pending slider drags when the user switches to another headset.
    key(headphone.connection.deviceAddress) {
        val noise = headphone.adjustableNoise()
        ControlsScreen(
            contentPadding = contentPadding,
            name = HeadphoneLabels.displayName(headphone)?.let(HeadphoneLabels::compactName),
            battery = HeadphoneLabels.batteryShort(headphone).takeIf { headphone.isConnected },
            status = headphone.connection.status,
            busy = headphone.isBusy,
            modes = headphone.modeChoices(),
            selectedMode = headphone.currentModeIndex,
            level = noise?.cancellingLevel,
            volume = volume,
            volumeLimit = volumeLimit,
            onSaveLimit = { model.saveVolumeLimit(it) },
            pickerOpen = pickerOpen,
            candidates = candidates,
            onPicker = { pickerOpen = it },
            onChoose = { model.chooseDevice(it.address, it.name) },
            eq = headphone.eq?.takeIf { headphone.isConnected && headphone.capabilities.ownSettings },
            onRefresh = model::refresh,
            setup = setup,
            onSetup = onSetup,
            onMode = { model.mode(it) },
            onLevel = { if (noise != null) model.noise(noise.copy(cancellingLevel = it)) },
            onVolume = { model.setVolume(it) },
            onEq = { model.equalizer(it) },
        )
    }
}

@Composable
private fun ControlsScreen(
    contentPadding: PaddingValues,
    name: String?,
    battery: String?,
    status: ConnectionStatus,
    busy: Boolean,
    modes: List<ModeChoice>,
    selectedMode: Int?,
    level: Int?,
    volume: Volume?,
    volumeLimit: Int,
    onSaveLimit: (Int) -> Unit,
    pickerOpen: Boolean,
    candidates: List<HeadphoneCandidate>,
    onPicker: (Boolean) -> Unit,
    onChoose: (HeadphoneCandidate) -> Unit,
    eq: HeadphoneEq?,
    onRefresh: () -> Unit,
    @StringRes setup: Int?,
    onSetup: () -> Unit,
    onMode: (Int) -> Unit,
    onLevel: (Int) -> Unit,
    onVolume: (Int) -> Unit,
    onEq: (HeadphoneEq) -> Unit,
) {
    val connecting = status == ConnectionStatus.CONNECTING
    val connected = status == ConnectionStatus.CONNECTED
    var settingsOpen by remember { mutableStateOf(false) }
    var equalizerOpen by remember { mutableStateOf(false) }
    BoxWithConstraints(
        Modifier.fillMaxSize().padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        val compact = maxHeight < 400.dp
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth()
                .padding(horizontal = if (compact) 16.dp else 24.dp, vertical = if (compact) 6.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Box {
                        Text(
                            name ?: stringResource(R.string.controls_headphones),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.clickable(enabled = setup == null) { onPicker(true) }
                                .padding(vertical = 6.dp).testTag("controls.headphones"),
                        )
                        DropdownMenu(expanded = pickerOpen, onDismissRequest = { onPicker(false) }) {
                            if (candidates.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.onboarding_no_devices)) },
                                    enabled = false, onClick = {},
                                )
                            }
                            candidates.forEach { candidate ->
                                DropdownMenuItem(
                                    text = { Text(candidate.name?.let(HeadphoneLabels::compactName) ?: stringResource(R.string.controls_headphones)) },
                                    onClick = { onPicker(false); onChoose(candidate) },
                                )
                            }
                        }
                    }
                    if (battery != null) Text(
                        stringResource(R.string.controls_battery, battery),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!connected) Text(
                        stringResource(when {
                            setup == R.string.action_bluetooth_settings -> R.string.status_no_paired_device
                            setup != null -> R.string.status_no_permission
                            connecting -> R.string.status_connecting
                            else -> R.string.status_disconnected
                        }),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (connecting) {
                    CircularProgressIndicator(Modifier.padding(10.dp).size(18.dp))
                } else if (connected) {
                    IconButton(onClick = onRefresh, enabled = !busy) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.action_refresh))
                    }
                }
                IconButton(onClick = { settingsOpen = true }) {
                    Icon(Icons.Default.Settings, stringResource(R.string.controls_limit_title))
                }
            }

            if (!connected && !connecting) {
                TextButton(onClick = if (setup == null) onRefresh else onSetup) {
                    Text(stringResource(setup ?: R.string.action_connect))
                }
            }
            if (modes.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    modes.forEach { choice ->
                        val title = stringResource(when (choice.mode) {
                            ControlMode.QUIET -> R.string.noise_label_quiet
                            ControlMode.AWARE -> R.string.noise_label_aware
                            ControlMode.HIGH -> R.string.controls_high
                            ControlMode.LOW -> R.string.controls_low
                            ControlMode.OFF -> R.string.controls_off
                        })
                        FilterChip(
                            selected = selectedMode == choice.index,
                            onClick = { if (selectedMode != choice.index) onMode(choice.index) },
                            label = { Text(title) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f).testTag("controls.mode.${choice.mode.name.lowercase()}"),
                        )
                    }
                }
            }
            if (level != null) {
                LevelControl(stringResource(R.string.noise_cancelling), level, 0..10, !busy, onLevel)
            }
            if (volume != null) {
                HorizontalDivider()
                val allowed = volume.allowed(volumeLimit)
                LevelControl(
                    stringResource(R.string.controls_output_volume), volume.level.coerceAtMost(allowed),
                    0..allowed.coerceAtLeast(1), allowed > 0, onVolume,
                    format = { stringResource(R.string.controls_percent, it * 100 / volume.max) },
                    displayedLevel = volume.level,
                )
            }
            if (eq != null) {
                HorizontalDivider()
                TextButton(onClick = { equalizerOpen = !equalizerOpen }, enabled = !busy) {
                    Text(stringResource(R.string.sound_headphone_eq))
                }
                if (equalizerOpen) {
                    AlertDialog(
                        onDismissRequest = { equalizerOpen = false },
                        title = { Text(stringResource(R.string.sound_headphone_eq)) },
                        text = {
                            Column {
                                LevelControl(stringResource(R.string.sound_bass), eq.bass, -10..10, !busy, { onEq(eq.copy(bass = it)) })
                                LevelControl(stringResource(R.string.sound_mid), eq.mid, -10..10, !busy, { onEq(eq.copy(mid = it)) })
                                LevelControl(stringResource(R.string.sound_treble), eq.treble, -10..10, !busy, { onEq(eq.copy(treble = it)) })
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { equalizerOpen = false }) { Text(stringResource(R.string.action_ok)) }
                        },
                    )
                }
            }
        }
    }
    if (settingsOpen) VolumeLimitDialog(volumeLimit, onSaveLimit) { settingsOpen = false }
}

@Composable
private fun VolumeLimitDialog(current: Int, onSave: (Int) -> Unit, onClose: () -> Unit) {
    var value by remember { mutableStateOf(current) }
    var confirmation by remember { mutableStateOf(0) }
    val percent = stringResource(R.string.controls_percent, value)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.controls_limit_title)) },
        text = {
            when (confirmation) {
                0 -> LevelControl(
                    stringResource(R.string.controls_limit_title), value, 0..100, true,
                    { value = it }, format = { stringResource(R.string.controls_percent, it) },
                )
                1 -> Text(stringResource(R.string.controls_warn_limit))
                else -> Text(stringResource(R.string.controls_confirm_limit, percent))
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = {
            TextButton(onClick = {
                if (value > DEFAULT_VOLUME_LIMIT && value > current && confirmation < 2) confirmation++
                else { onSave(value); onClose() }
            }) {
                Text(stringResource(if (confirmation == 1) R.string.action_ok else R.string.action_save))
            }
        },
    )
}

@Composable
private fun LevelControl(
    label: String,
    level: Int,
    range: IntRange,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    format: @Composable (Int) -> String = { it.toString() },
    displayedLevel: Int = level,
) {
    var draft by remember { mutableStateOf<Float?>(null) }
    var pending by remember { mutableStateOf<Int?>(null) }
    var sentFrom by remember { mutableStateOf(level) }
    LaunchedEffect(pending, level) {
        if (pending != null) {
            // Keep the released thumb in place until the controller reports its applied value.
            // If it never reports a change, show the last confirmed value again.
            if (level == sentFrom && pending != level) delay(2_000)
            pending = null
        }
    }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(format(draft?.roundToInt() ?: pending ?: displayedLevel), style = MaterialTheme.typography.bodyMedium)
        }
        Slider(
            value = (draft ?: pending?.toFloat() ?: level.toFloat())
                .coerceIn(range.first.toFloat(), range.last.toFloat()),
            onValueChange = {
                draft = it
                pending = null
            },
            onValueChangeFinished = {
                val next = draft?.roundToInt()
                if (next != null && next != level) {
                    sentFrom = level
                    pending = next
                    onChange(next)
                }
                draft = null
            },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}
