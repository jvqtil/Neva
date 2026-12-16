package dev.jvqtil.neva

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import dev.jvqtil.neva.data.NevaDatabase
import dev.jvqtil.neva.data.NevaRepository
import dev.jvqtil.neva.ui.NevaNavHost
import dev.jvqtil.neva.ui.NevaTheme

class MainActivity : ComponentActivity() {

    private val sharedText = mutableStateOf<String?>(null)

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        handleShareIntent(intent)
        enableEdgeToEdge()

        val database = NevaDatabase.getInstance(applicationContext)
        val repository = NevaRepository(database.entryDao())

        setContent {
            NevaTheme {
                NevaNavHost(
                    repository = repository,
                    sharedText = sharedText.value,
                    onShareConsumed = {
                        sharedText.value = null
                        intent = Intent(this@MainActivity, MainActivity::class.java)
                    },
                )
            }
        }

        window.decorView.post {
            requestNotificationPermissionOnce()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (
            intent?.action != Intent.ACTION_SEND ||
            intent.type?.startsWith("text/") != true
        ) return

        sharedText.value = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    private fun requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val preferences = getSharedPreferences(
            "neva_preferences",
            MODE_PRIVATE,
        )

        if (preferences.getBoolean("notification_permission_requested", false)) return

        preferences.edit {
            putBoolean("notification_permission_requested", true)
        }

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) return

        notificationPermissionLauncher.launch(
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }
}