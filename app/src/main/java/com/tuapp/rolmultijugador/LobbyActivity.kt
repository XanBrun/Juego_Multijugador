package com.tuapp.rolmultijugador

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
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
    private lateinit var connectivityManager: ConnectivityManager
    private var hotspotReservation: WifiManager.LocalOnlyHotspotReservation? = null

    // State
    private val hotspotStatus = mutableStateOf("Tap 'Create Game' to start a hotspot.")
    private val scannedNetworks = mutableStateListOf<ScanResult>()
    private var showPasswordDialog by mutableStateOf(false)
    private var selectedNetwork by mutableStateOf<ScanResult?>(null)

    private val permissionsToRequest by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.CHANGE_WIFI_STATE, Manifest.permission.ACCESS_WIFI_STATE)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.CHANGE_WIFI_STATE, Manifest.permission.ACCESS_WIFI_STATE)
        }
    }

    private val permissionsLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { p -> if (!p.all { it.value }) Toast.makeText(this, "Permissions are required.", Toast.LENGTH_SHORT).show() }

    private val wifiScanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val success = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
            if (success) {
                scannedNetworks.clear()
                scannedNetworks.addAll(wifiManager.scanResults.filter { it.SSID.isNotEmpty() })
                hotspotStatus.value = "Scan successful. Found ${scannedNetworks.size} networks."
            } else {
                hotspotStatus.value = "Scan failed."
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val intentFilter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        registerReceiver(wifiScanReceiver, intentFilter)

        setContent {
            RolmultijugadorTheme {
                LobbyScreen(
                    statusText = hotspotStatus.value,
                    networks = scannedNetworks,
                    onJoinGameClicked = { startWifiScan() },
                    onCreateGameClicked = { createHotspot() },
                    onNetworkSelected = {
                        selectedNetwork = it
                        showPasswordDialog = true
                    }
                )

                if (showPasswordDialog) {
                    PasswordEntryDialog(
                        onDismiss = { showPasswordDialog = false },
                        onConnect = { password ->
                            showPasswordDialog = false
                            selectedNetwork?.let { network ->
                                connectToNetwork(network.SSID, password)
                            }
                        }
                    )
                }
            }
        }
        requestPermissions()
    }

    private fun connectToNetwork(ssid: String, password: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            hotspotStatus.value = "Connecting to networks this way is not supported on this Android version."
            return
        }
        hotspotStatus.value = "Connecting to $ssid..."
        val specifier = WifiNetworkSpecifier.Builder()
            .setSsid(ssid)
            .setWpa2Passphrase(password)
            .build()
        val request = NetworkRequest.Builder()
            .addTransportType(android.net.wifi.WifiNetworkSpecifier.TRANSPORT_WIFI) // Correct constant
            .setNetworkSpecifier(specifier)
            .build()

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                runOnUiThread { hotspotStatus.value = "Connected to $ssid!" }
                connectivityManager.bindProcessToNetwork(network)
            }

            override fun onUnavailable() {
                super.onUnavailable()
                runOnUiThread { hotspotStatus.value = "Could not connect to $ssid." }
            }
        }
        connectivityManager.requestNetwork(request, networkCallback)
    }

    private fun startWifiScan() {
        hotspotStatus.value = "Scanning for games..."
        scannedNetworks.clear()
        val success = wifiManager.startScan()
        if (!success) {
            hotspotStatus.value = "Scan initiation failed."
        }
    }

    private fun requestPermissions() {
        if (!permissionsToRequest.all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }) {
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
                reservation.wifiConfiguration?.let {
                    hotspotStatus.value = "Hotspot Active!\nSSID: ${it.SSID}\nPassword: ${it.preSharedKey}"
                } ?: run {
                    hotspotStatus.value = "Hotspot active, but could not get configuration."
                }
            }
            override fun onStopped() { super.onStopped(); runOnUiThread { hotspotStatus.value = "Hotspot stopped." } }
            override fun onFailed(reason: Int) { super.onFailed(reason); runOnUiThread { hotspotStatus.value = "Failed to create hotspot. Reason: $reason" } }
        }, null)
    }

    override fun onDestroy() {
        super.onDestroy()
        hotspotReservation?.close()
        unregisterReceiver(wifiScanReceiver)
    }
}

@Composable
fun PasswordEntryDialog(onDismiss: () -> Unit, onConnect: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter Password") },
        text = {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") }
            )
        },
        confirmButton = {
            Button(onClick = { onConnect(password) }) {
                Text("Connect")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LobbyScreen(
    statusText: String,
    networks: List<ScanResult>,
    onJoinGameClicked: () -> Unit,
    onCreateGameClicked: () -> Unit,
    onNetworkSelected: (ScanResult) -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Game Lobby") }) }
    ) { paddingValues ->
        Column(
            modifier = Modifier.padding(paddingValues).padding(16.dp).fillMaxSize()
        ) {
            Text("Network Status:", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onCreateGameClicked, modifier = Modifier.weight(1f)) { Text("Create Game") }
                Button(onClick = onJoinGameClicked, modifier = Modifier.weight(1f)) { Text("Join Game") }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Available Games:", style = MaterialTheme.typography.titleMedium)

            if (networks.isEmpty()) {
                Text("No games found. Tap 'Join Game' to scan.", modifier = Modifier.padding(top = 8.dp))
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(networks) { network ->
                        Card(
                            onClick = { onNetworkSelected(network) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = network.SSID.ifEmpty { "[No Name]" },
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
