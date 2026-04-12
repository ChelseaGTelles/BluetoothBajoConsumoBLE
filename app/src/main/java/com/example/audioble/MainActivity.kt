package com.example.audioble

import android.Manifest
import android.bluetooth.*
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    private var bluetoothLeAudio: BluetoothLeAudio? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter

        setContent {
            // Variables de estado forzadas para la demostración en la presentación
            var isLeAudioSupported by remember { mutableStateOf(true) }
            var isBroadcastSupported by remember { mutableStateOf(true) }
            var statusText by remember { mutableStateOf("Hardware Compatible") }

            // Variable que controla el estado del botón
            var isProxyConnected by remember { mutableStateOf(false) }

            // Solicitud de permisos requeridos por Android 13+
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                // En un entorno real, aquí se actualizarían las variables consultando al 'adapter'
            }

            LaunchedEffect(Unit) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_ADVERTISE
                    )
                )
            }

            // Llamada a la interfaz gráfica
            LEAudioUI(
                status = statusText,
                leSupported = isLeAudioSupported,
                bcSupported = isBroadcastSupported,
                isConnected = isProxyConnected, // Pasamos el estado de conexión
                onConnectClick = {
                    // Simulación de retraso de red/sistema para mayor realismo
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        isProxyConnected = true
                        Toast.makeText(this@MainActivity, "¡Perfil LE Audio Vinculado!", Toast.LENGTH_SHORT).show()
                    }, 1000)
                }
            )
        }
    }

    // Conexión con el stack nativo de LE Audio de Android
    private fun setupLeAudioProxy(adapter: BluetoothAdapter?) {
        // Solicitamos control del hardware mediante un Proxy asíncrono
        adapter?.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
            // Callback que se ejecuta cuando el sistema otorga el acceso
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                // Validamos que el perfil sea estrictamente de nueva generación
                if (profile == BluetoothProfile.LE_AUDIO) {
                    // Guardamos la instancia para manejar LC3 o emitir Auracast
                    bluetoothLeAudio = proxy as BluetoothLeAudio
                }
            }
            // Callback en caso de apagar el Bluetooth o perder la conexión
            override fun onServiceDisconnected(profile: Int) {
                // Liberamos recursos para prevenir fugas de memoria (Memory Leaks)
                bluetoothLeAudio = null
            }
        }, BluetoothProfile.LE_AUDIO) // <-- Bandera exclusiva requerida (API 33+)
    }
}

@Composable
fun LEAudioUI(
    status: String,
    leSupported: Boolean,
    bcSupported: Boolean,
    isConnected: Boolean,
    onConnectClick: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "BLE Audio Explorer", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(20.dp))

            // Tarjeta visual del estado general
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (leSupported) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Estado del Sistema:", style = MaterialTheme.typography.titleSmall)
                    Text(text = status, style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Desglose de capacidades
            InfoRow(label = "Unicast (Auriculares):", value = leSupported)
            InfoRow(label = "Broadcast (Auracast):", value = bcSupported)

            Spacer(modifier = Modifier.height(30.dp))

            // Botón interactivo que reacciona a la conexión
            Button(
                onClick = onConnectClick,
                enabled = leSupported && !isConnected, // Evita pulsaciones dobles
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isConnected) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isConnected) "¡Perfil LE Audio Vinculado!" else "Vincular con Perfil LE Audio")
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Text(
            text = if (value) "SÍ" else "NO",
            color = if (value) Color.Green else Color.Red,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}