package br.com.dmakerlabs.aio.analog

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import br.com.dmakerlabs.aio.analog.ui.AnalogApp
import br.com.dmakerlabs.aio.protocol.CommunicationMode

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<AnalogViewModel>()

    private var pendingBluetoothAction: PendingBluetoothAction? = null

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            continuePendingBluetoothAction()
        } else {
            pendingBluetoothAction = null
            viewModel.onBluetoothPermissionDenied()
        }
    }

    private val bluetoothEnableLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (viewModel.isBluetoothEnableRequired()) {
            pendingBluetoothAction = null
            viewModel.onBluetoothEnableCancelled()
        } else {
            continuePendingBluetoothAction()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AnalogApp(
                viewModel = viewModel,
                onShare = { shareText(viewModel.buildSharePayload()) },
                onConnectRequested = { handleTransportAction(PendingBluetoothAction.CONNECT) },
                onRefreshRequested = { handleTransportAction(PendingBluetoothAction.REFRESH) },
            )
        }
    }

    private fun handleTransportAction(action: PendingBluetoothAction) {
        if (viewModel.uiState.value.communicationMode != CommunicationMode.BLUETOOTH_CLASSIC) {
            dispatchAction(action)
            return
        }

        if (!viewModel.isBluetoothSupported()) {
            dispatchAction(action)
            return
        }

        pendingBluetoothAction = action
        continuePendingBluetoothAction()
    }

    private fun continuePendingBluetoothAction() {
        val action = pendingBluetoothAction ?: return

        if (viewModel.uiState.value.communicationMode != CommunicationMode.BLUETOOTH_CLASSIC) {
            dispatchPendingBluetoothAction()
            return
        }

        if (viewModel.isBluetoothPermissionRequired()) {
            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            return
        }

        if (viewModel.isBluetoothEnableRequired()) {
            bluetoothEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return
        }

        dispatchAction(action)
        pendingBluetoothAction = null
    }

    private fun dispatchPendingBluetoothAction() {
        val action = pendingBluetoothAction ?: return
        pendingBluetoothAction = null
        dispatchAction(action)
    }

    private fun dispatchAction(action: PendingBluetoothAction) {
        when (action) {
            PendingBluetoothAction.CONNECT -> viewModel.connect()
            PendingBluetoothAction.REFRESH -> viewModel.refreshNow()
        }
    }

    private fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Compartilhar status AIO"))
    }

    private enum class PendingBluetoothAction {
        CONNECT,
        REFRESH,
    }
}
