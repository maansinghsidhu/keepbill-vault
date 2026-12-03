package io.appfactory.keepbill

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.appfactory.keepbill.platform.AppLocaleManager
import io.appfactory.keepbill.ui.KeepBillAction
import io.appfactory.keepbill.ui.KeepBillApp
import io.appfactory.keepbill.ui.KeepBillViewModel

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: KeepBillViewModel

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as KeepBillApplication
        val container = app.appContainer
        val factory =
            object : AbstractSavedStateViewModelFactory(this, intent?.extras) {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    key: String,
                    modelClass: Class<T>,
                    handle: SavedStateHandle,
                ): T = KeepBillViewModel(app, container, handle) as T
            }
        viewModel = ViewModelProvider(this, factory)[KeepBillViewModel::class.java]

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            val widthClass = calculateWindowSizeClass(this).widthSizeClass
            KeepBillApp(viewModel = viewModel, widthSizeClass = widthClass)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = extractSingleUri(intent)
                if (uri != null) {
                    viewModel.onAction(KeepBillAction.ImportSharedOrPickedUri(uri, intent.type))
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractMultipleUris(intent)
                if (uris.isNotEmpty()) {
                    viewModel.onAction(KeepBillAction.ImportBatchUris(uris))
                }
            }
        }
        val mode = intent.getStringExtra(EXTRA_LAUNCH_MODE)
        if (!mode.isNullOrBlank()) {
            viewModel.onAction(KeepBillAction.LaunchMode(mode))
        }
    }

    private fun extractSingleUri(intent: Intent): Uri? {
        val streamUri =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
        val clipUri = intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
        return streamUri ?: clipUri
    }

    private fun extractMultipleUris(intent: Intent): List<Uri> {
        val streamList =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
            }
        val result =
            if (streamList.isNotEmpty()) {
                streamList
            } else {
                val clip = intent.clipData
                if (clip == null) {
                    emptyList()
                } else {
                    (0 until clip.itemCount).mapNotNull { idx -> clip.getItemAt(idx)?.uri }
                }
            }
        return result
    }

    companion object {
        const val EXTRA_LAUNCH_MODE = "extra_launch_mode"
        const val MODE_SNAP_RECEIPT = "snap_receipt"
        const val MODE_SCAN_SERIAL = "scan_serial"
        const val MODE_EXPIRY_RADAR = "expiry_radar"
    }
}
