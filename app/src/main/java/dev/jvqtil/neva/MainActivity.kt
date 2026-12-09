package dev.jvqtil.neva

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import dev.jvqtil.neva.data.NevaDatabase
import dev.jvqtil.neva.data.NevaRepository
import dev.jvqtil.neva.ui.NevaNavHost
import dev.jvqtil.neva.ui.NevaTheme
import androidx.core.content.edit

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val database =
            NevaDatabase.getInstance(applicationContext)

        val repository =
            NevaRepository(database.entryDao())

        setContent {
            NevaTheme {
                NevaNavHost(repository)
            }
        }

        window.decorView.post {
            requestNotificationPermissionOnce()
        }
    }

    private fun requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }

        val preferences = getSharedPreferences(
            "neva_preferences",
            MODE_PRIVATE,
        )

        if (preferences.getBoolean("notification_permission_requested", false)) {
            return
        }

        preferences.edit {
            putBoolean("notification_permission_requested", true)
        }

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        notificationPermissionLauncher.launch(
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }
}