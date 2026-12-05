package io.appfactory.meterlens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.meterlens.platform.AppLocaleManager
import io.appfactory.meterlens.ui.AppNavDestination
import io.appfactory.meterlens.ui.AppRoot

class MainActivity : ComponentActivity() {
    private var launchDest by mutableStateOf(AppNavDestination.METERS)
    private var sharedUri by mutableStateOf<Uri?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState != null) {
            savedInstanceState.getString(KEY_LAUNCH_DEST)?.let { name ->
                runCatching { AppNavDestination.valueOf(name) }.getOrNull()?.let { launchDest = it }
            }
            sharedUri =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    savedInstanceState.getParcelable(KEY_SHARED_URI, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    savedInstanceState.getParcelable(KEY_SHARED_URI)
                }
        } else {
            parseIntent(intent)
        }
        setContent {
            AppRoot(
                initialDestination = launchDest,
                sharedImageUri = sharedUri,
                onConsumeLaunchRequest = {
                    sharedUri = null
                    launchDest = AppNavDestination.METERS
                },
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_LAUNCH_DEST, launchDest.name)
        outState.putParcelable(KEY_SHARED_URI, sharedUri)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_SCAN_OCR -> launchDest = AppNavDestination.OCR_SCAN
            ACTION_LOG_READING -> launchDest = AppNavDestination.LOG_READING
            ACTION_BILL_FORECAST -> launchDest = AppNavDestination.ANALYTICS
            Intent.ACTION_SEND -> {
                val incomingUri = extractStreamUri(intent)
                if (incomingUri != null) {
                    sharedUri = incomingUri
                    launchDest = AppNavDestination.OCR_SCAN
                }
            }
        }
        intent.action = null
        intent.removeExtra(Intent.EXTRA_STREAM)
    }

    private fun extractStreamUri(intent: Intent): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }

    companion object {
        private const val KEY_LAUNCH_DEST = "launch_dest"
        private const val KEY_SHARED_URI = "shared_uri"
        const val ACTION_SCAN_OCR = "io.appfactory.meterlens.action.SCAN_OCR"
        const val ACTION_LOG_READING = "io.appfactory.meterlens.action.LOG_READING"
        const val ACTION_BILL_FORECAST = "io.appfactory.meterlens.action.BILL_FORECAST"
    }
}
