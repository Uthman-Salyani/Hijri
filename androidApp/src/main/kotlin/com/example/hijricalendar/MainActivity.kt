package com.example.hijricalendar

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.example.hijricalendar.platform.AndroidAppBridge
import com.example.hijricalendar.platform.PlatformPermissionHandler

class MainActivity : ComponentActivity() {

    private var pendingLocationCallback: ((Double?, Double?) -> Unit)? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Permission result picked up on resume via PlatformPermissionHandler.checkStatus() */ }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val callback = pendingLocationCallback
        pendingLocationCallback = null
        if (granted) {
            val coords = PlatformPermissionHandler.readBestLastKnownLocation(this)
            callback?.invoke(coords?.first, coords?.second)
        } else {
            callback?.invoke(null, null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        AndroidAppBridge.requestNotificationPermissionCallback = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        AndroidAppBridge.requestLocationCallback = { callback ->
            pendingLocationCallback = callback
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        setContent {
            App()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        AndroidAppBridge.requestNotificationPermissionCallback = null
        AndroidAppBridge.requestLocationCallback = null
    }
}
