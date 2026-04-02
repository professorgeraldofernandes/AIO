package br.com.dmakerlabs.aioplot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import br.com.dmakerlabs.aio.protocol.AioRealtimeBridge
import br.com.dmakerlabs.aioplot.ui.AioPlotTheme
import br.com.dmakerlabs.aioplot.ui.PlotApp

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<PlotViewModel>()
    private var isReceiverRegistered = false

    private val liveSampleReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val jsonText = intent?.getStringExtra(AioRealtimeBridge.EXTRA_SAMPLE_JSON) ?: return
            viewModel.onExternalSampleJson(jsonText)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsState()
            AioPlotTheme(darkTheme = state.isDarkTheme) {
                PlotApp(
                    viewModel = viewModel,
                    onShare = { shareText(viewModel.buildSharePayload()) },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        registerLiveReceiverIfNeeded()
    }

    override fun onStop() {
        unregisterLiveReceiverIfNeeded()
        super.onStop()
    }

    private fun registerLiveReceiverIfNeeded() {
        if (isReceiverRegistered) return

        val filter = IntentFilter(AioRealtimeBridge.ACTION_LIVE_SAMPLE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(liveSampleReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(liveSampleReceiver, filter)
        }
        isReceiverRegistered = true
    }

    private fun unregisterLiveReceiverIfNeeded() {
        if (!isReceiverRegistered) return
        runCatching { unregisterReceiver(liveSampleReceiver) }
        isReceiverRegistered = false
    }

    private fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Compartilhar status do gráfico"))
    }
}
