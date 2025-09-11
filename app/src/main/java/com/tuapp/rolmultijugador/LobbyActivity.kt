
package com.tuapp.rolmultijugador

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.tuapp.rolmultijugador.ui.theme.RolmultijugadorTheme

class LobbyActivity : ComponentActivity() {

    private lateinit var wifiManager: WifiManager
    private var hotspotReservation: WifiManager.LocalOnlyHotspotReservation? = null

    private val permissionsToRequest by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            createHotspot()
        } else {
            Toast.makeText(this, "Permissions are required to create a game.", Toast.LENGTH_LONG).show()
        }
    }

    private val hotspotStatus = mutableStateOf("Tap 'Create Game' to start a hotspot.")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wifiManager = getSystemService(Context.WIFI_SERVICE) as WifiManager
        setContent {
            RolmultijugadorTheme {
                LobbyScreen(
                    statusText = hotspotStatus.value,
                    onJoinGameClicked = { Toast.makeText(this, "Join Game: Not implemented", Toast.LENGTH_SHORT).show() },
                    onCreateGameClicked = { requestPermissions() }
                )
            }
        }
    }

    private fun requestPermissions() {
        if (permissionsToRequest.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }) {
            createHotspot()
        } else {
            permissionsLauncher.launch(permissionsToRequest)
        }
    }

    private fun createHotspot() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            hotspotStatus.value = "Hotspot creation is not supported on this Android version."
            return
        }

        hotspotStatus.value = "Creating hotspot..."
        wifiManager.startLocalOnlyHotspot(object : WifiManager.LocalOnlyHotspotCallback() {
            override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation) {
                super.onStarted(reservation)
                hotspotReservation = reservation
                val config = reservation.wifiConfiguration
                config?.let {
                    hotspotStatus.value = "Hotspot Active!\nSSID: ${it.SSID}\nPassword: ${it.preSharedKey}"
                } ?: run {
                    hotspotStatus.value = "Hotspot active, but could not get configuration."
                }
            }

            override fun onStopped() {
                super.onStopped()
                hotspotStatus.value = "Hotspot stopped."
            }

            override fun onFailed(reason: Int) {
                super.onFailed(reason)
                hotspotStatus.value = "Failed to create hotspot. Reason: $reason"
            }
        }, null)
    }

    override fun onDestroy() {
        super.onDestroy()
        hotspotReservation?.close()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyScreen(
    statusText: String,
    onJoinGameClicked: () -> Unit,
    onCreateGameClicked: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Game Lobby") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            Text("Network Status:", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onCreateGameClicked, modifier = Modifier.weight(1f)) {
                    Text("Create Game")
                }
                Button(onClick = onJoinGameClicked, modifier = Modifier.weight(1f)) {
                    Text("Join Game")
                }
            }
        }
    }
}
