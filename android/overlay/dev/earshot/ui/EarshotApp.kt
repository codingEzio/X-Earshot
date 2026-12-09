package dev.earshot.ui

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.earshot.R
import dev.earshot.core.ConnectionStatus
import dev.earshot.core.HeadphoneEvent
import dev.earshot.ui.controls.ControlsRoute
import dev.earshot.ui.home.PairingDialog
import dev.earshot.ui.nav.NavRequest
import dev.earshot.ui.onboarding.Permissions
import dev.earshot.ui.theme.EarshotTheme
import dev.earshot.ui.theme.earshotBackdrop
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class AutoConnectOnce {
    private val done = AtomicBoolean(false)
    fun claim(): Boolean = done.compareAndSet(false, true)

    companion object {
        val process = AutoConnectOnce()
    }
}

internal fun isOnboardingGate(hasBluetooth: Boolean, status: ConnectionStatus): Boolean =
    !hasBluetooth || status == ConnectionStatus.NO_PERMISSION || status == ConnectionStatus.NO_PAIRED_DEVICE

@Composable
fun EarshotApp(tabRequests: StateFlow<NavRequest?>, onTabRequestHandled: () -> Unit) {
    val context = LocalContext.current
    val deps = remember(context) { UiDependencies.from(context) }
    val preferences = deps.automation.preferences.collectAsStateWithLifecycle()
    val appearance by remember(preferences) { derivedStateOf { preferences.value.appearance } }
    val request by tabRequests.collectAsStateWithLifecycle()
    LaunchedEffect(request) {
        // Existing notifications and widgets now open the same single panel.
        if (request != null) onTabRequestHandled()
    }
    CompositionLocalProvider(LocalUiDependencies provides deps) {
        EarshotTheme(appearance = appearance) { EarshotRoot() }
    }
}

@Composable
private fun EarshotRoot() {
    val deps = LocalUiDependencies.current
    val context = LocalContext.current
    val state = deps.headphones.state.collectAsStateWithLifecycle()
    val pairing by remember(state) { derivedStateOf { state.value.pairing } }
    val status by remember(state) { derivedStateOf { state.value.connection.status } }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasBluetooth by remember { mutableStateOf(Permissions.has(context, Permissions.bluetoothConnect)) }
    var denied by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) hasBluetooth = Permissions.has(context, Permissions.bluetoothConnect)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasBluetooth = Permissions.has(context, Permissions.bluetoothConnect)
        denied = !hasBluetooth && Permissions.isPermanentlyDenied(context, Permissions.bluetoothConnect)
    }
    LaunchedEffect(hasBluetooth) {
        if (hasBluetooth && AutoConnectOnce.process.claim()) deps.headphones.connect()
    }

    pairing?.let { request ->
        PairingDialog(request) {
            accept -> scope.launch { deps.headphones.answerPairing(accept) }
        }
    }
    LaunchedEffect(deps) {
        deps.messenger.messages.collect { snackbar.showSnackbar(it.resolve(context)) }
    }
    LaunchedEffect(deps) {
        deps.headphones.events.collect { event ->
            if (event is HeadphoneEvent.Error) snackbar.showSnackbar(event.message)
        }
    }

    val setup = if (isOnboardingGate(hasBluetooth, status)) {
        when {
            hasBluetooth && status == ConnectionStatus.NO_PAIRED_DEVICE -> R.string.action_bluetooth_settings
            denied -> R.string.action_open_app_settings
            else -> R.string.action_allow_bluetooth
        }
    } else null
    Scaffold(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).earshotBackdrop(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        ControlsRoute(padding, setup) {
            when (setup) {
                R.string.action_bluetooth_settings -> context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                R.string.action_open_app_settings -> Permissions.openAppSettings(context)
                R.string.action_allow_bluetooth -> permissionLauncher.launch(
                    listOfNotNull(Permissions.bluetoothConnect, Permissions.bluetoothScan).toTypedArray()
                )
            }
        }
    }
}
