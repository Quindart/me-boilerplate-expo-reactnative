package expo.modules.beacon

import android.content.Context
import android.util.Log
import android.os.Build
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import org.altbeacon.beacon.*
import android.os.Handler
import android.os.Looper

class DnmBeaconManager(private val context: Context) : BeaconConsumer {
    private var beaconManager: BeaconManager = BeaconManager.getInstanceForApplication(context)
    private var beaconDetectionCallback: ((Collection<Beacon>) -> Unit)? = null
    private var shouldStartRanging = false
    private var isRanging = false
    private var isBound = false
    
   
    private var handler: Handler = Handler(Looper.getMainLooper())
    private var forceRestartRunnable: Runnable? = null
    private var lastRssiValues = mutableMapOf<String, Double>()
    private val rssiHistory = mutableMapOf<String, MutableList<Double>>()
    private var stuckDetectionCount = 0
    private val maxStuckCount = 3
    private val forceRestartInterval = 15000L 
    private var rangeNotifierAttached = false
    
    // Throttling variables
    private var lastSentTime = 0L
    private val minSendInterval = 200L // Reduced from 1000L for more responsive RSSI updates
    
    init {
        setupBeaconManager()
        setupBeaconParsers()
    }

    private fun setupBeaconManager() {
        beaconManager.apply {
            // Optimized scan periods for real-time RSSI response
            foregroundScanPeriod = 500L 
            foregroundBetweenScanPeriod = 0L  
            backgroundScanPeriod = 2000L 
            backgroundBetweenScanPeriod = 0L  
            
        }
        Log.d("DnmBeaconManager", "Android Version: ${Build.VERSION.SDK_INT}")
        Log.d("DnmBeaconManager", "BeaconManager setup with real-time RSSI configuration")
        Log.d("DnmBeaconManager", "Scan periods: ${beaconManager.foregroundScanPeriod}ms scan, ${beaconManager.foregroundBetweenScanPeriod}ms gap")
        Log.d("DnmBeaconManager", "Throttling: ${minSendInterval}ms minimum send interval")
    }
    private fun setupBeaconParsers() {
        beaconManager.beaconParsers.apply {
            clear()
            // iBeacon layout
            add(BeaconParser().setBeaconLayout("m:2-3=0215,i:4-19,i:20-21,i:22-23,p:24-24"))
            Log.d("DnmBeaconManager", "Added iBeacon parser")
            
            // AltBeacon layout  
            add(BeaconParser().setBeaconLayout("m:2-3=beac,i:4-19,i:20-21,i:22-23,p:24-24"))
            Log.d("DnmBeaconManager", "Added AltBeacon parser")
            
            // Eddystone UID layout
            add(BeaconParser().setBeaconLayout("s:0-1=feaa,m:2-2=00,p:3-3:-41,i:4-13,i:14-19"))
            Log.d("DnmBeaconManager", "Added Eddystone UID parser")
            
            // Eddystone URL layout
            add(BeaconParser().setBeaconLayout("s:0-1=feaa,m:2-2=10,p:3-3:-41,i:4-20v"))
            Log.d("DnmBeaconManager", "Added Eddystone URL parser")
            
            // Generic BLE beacon layout
            add(BeaconParser().setBeaconLayout("m:0-3=4c000215,i:4-19,i:20-21,i:22-23,p:24-24"))
            Log.d("DnmBeaconManager", "Added Generic BLE parser")
            
            // Custom layout for manufacturer data
            add(BeaconParser().setBeaconLayout("m:0-0=ff,i:1-6"))
            Log.d("DnmBeaconManager", "Added Custom manufacturer data parser")
        }
        Log.d("DnmBeaconManager", "Total beacon parsers: ${beaconManager.beaconParsers.size}")
    }
    override fun onBeaconServiceConnect() {
        Log.d("DnmBeaconManager", "onBeaconServiceConnect called")
        isBound = true
        if (!rangeNotifierAttached) {
            beaconManager.addRangeNotifier { beacons, region ->
            Log.d("DnmBeaconManager", "RangeNotifier: ${beacons.size} beacons detected")
        if (beacons.isNotEmpty()) {
            // Log RSSI values for debugging
            beacons.forEach { beacon ->
                Log.d("DnmBeaconManager", "Beacon ${beacon.bluetoothAddress}: RSSI=${beacon.rssi}")
            }
            detectRssiStuck(beacons)
            // Check for significant RSSI changes before sending
            val currentTime = System.currentTimeMillis()
            val hasSignificantChanges = beacons.any { beacon ->
                val key = beacon.bluetoothAddress
                val currentRssi = beacon.rssi.toDouble()
                val lastRssi = lastRssiValues[key] ?: 0.0
                Math.abs(currentRssi - lastRssi) > 1.0 // RSSI changed by more than 1dBm
            }
            // Send data if significant changes detected or enough time passed
            if (hasSignificantChanges || currentTime - lastSentTime >= minSendInterval) {
                // Update last RSSI values
                beacons.forEach { beacon ->
                    lastRssiValues[beacon.bluetoothAddress] = beacon.rssi.toDouble()
                }
                beaconDetectionCallback?.invoke(beacons)
                lastSentTime = currentTime
                Log.d("DnmBeaconManager", "Sent beacon data - significant changes: $hasSignificantChanges")
            }
        } else {
            Log.d("DnmBeaconManager", "No beacons detected in this scan cycle")
      }
    }
        rangeNotifierAttached = true
  }
  val region = Region("all-beacons", null, null, null)
  if (shouldStartRanging) {
    startRangingInternal(region)
  
  }
}
    private fun detectRssiStuck(beacons: Collection<Beacon>) {
        var stuckBeacons = 0
        beacons.forEach { beacon ->
            val key = beacon.bluetoothAddress
            val currentRssi = beacon.rssi.toDouble()
            // Lưu lịch sử RSSI (giữ 3 giá trị gần nhất)
            if (!rssiHistory.containsKey(key)) {
                rssiHistory[key] = mutableListOf()
            }
            
            val history = rssiHistory[key]!!
            history.add(currentRssi)
            if (history.size > 6) {
                history.removeAt(0)
            }
            
            if (history.size >= 5) {
                val distinctValues = history.distinct()
                if (distinctValues.size == 1) {
                    stuckBeacons++
                    Log.w("DnmBeaconManager", "Stuck RSSI detected: $key = $currentRssi (history: $history)")
                }
            }
        }
        if (stuckBeacons > 0) {
            stuckDetectionCount++
            Log.w("DnmBeaconManager", "Detected $stuckBeacons stuck RSSI values (count: $stuckDetectionCount)")
            
            if (stuckDetectionCount >= 1) { // Trigger ngay lập tức
                Log.w("DnmBeaconManager", "Too many stuck RSSI detected, forcing restart...")
                forceRestart()
                stuckDetectionCount = 0
            }
        } else {
            stuckDetectionCount = 0 // Reset counter if no stuck detected
        }
    }

    fun setBeaconDetectionCallback(callback: (Collection<Beacon>) -> Unit) {
        beaconDetectionCallback = callback
    }
    fun startScanning() {
        runDiagnostics()
        
        shouldStartRanging = true
        
        if (!isBound) {
            Log.d("DnmBeaconManager", "Binding BeaconManager...")
            beaconManager.bind(this)
        } else {
            val region = Region("all-beacons", null, null, null)
            startRangingInternal(region)
        }
    }
    private fun startRangingInternal(region: Region) {
        try {
            beaconManager.startRangingBeacons(region)
            isRanging = true
            Log.d("DnmBeaconManager", "Started ranging beacons")
        } catch (e: Exception) {
            Log.e("DnmBeaconManager", "Error starting ranging: ${e.message}", e)
            isRanging = false
        }
    }
    private fun scheduleForceRestart() {
        if (forceRestartRunnable != null) {
            Log.d("DnmBeaconManager", "Force restart timer already running, skipping...")
            return
        }
        
        forceRestartRunnable = object : Runnable {
            override fun run() {
                if (isRanging && shouldStartRanging) {
                    Log.d("DnmBeaconManager", "Performing scheduled restart to prevent RSSI stuck")
                    forceRestart()
                    // Schedule next restart only if still ranging
                    if (isRanging && shouldStartRanging) {
                        handler.postDelayed(this, forceRestartInterval)
                    } else {
                        forceRestartRunnable = null
                    }
                } else {
                    forceRestartRunnable = null
                }
            }
        }
        handler.postDelayed(forceRestartRunnable!!, forceRestartInterval)
        Log.d("DnmBeaconManager", "Scheduled force restart in ${forceRestartInterval}ms")
    }

    private fun forceRestart() {
        Log.d("DnmBeaconManager", "Force restarting beacon scanning...")
        val wasDesired = shouldStartRanging  
        hardStopScanning()
        handler.postDelayed({
            if (wasDesired && shouldStartRanging) {
               Log.d("DnmBeaconManager", "Restarting after force stop...")
               if (isBound) {
                   val region = Region("all-beacons", null, null, null)
                   startRangingInternal(region)
               } else {
                   beaconManager.bind(this)
               }
         }
        }, 1000)
    }

    fun stopScanning() {
        Log.d("DnmBeaconManager", "stopScanning called")
        shouldStartRanging = false
        // Cleanup handler callbacks to prevent memory leak
        forceRestartRunnable?.let { handler.removeCallbacks(it) }
        forceRestartRunnable = null
        // Clear all pending callbacks
        handler.removeCallbacksAndMessages(null)
        if (isRanging) {
            try {
                val region = Region("all-beacons", null, null, null)
                beaconManager.stopRangingBeacons(region)
                isRanging = false
                Log.d("DnmBeaconManager", "Stopped ranging beacons")
            } catch (e: Exception) {
                Log.e("DnmBeaconManager", "Error stopping ranging: ${e.message}", e)
            }
        }
        // Clear RSSI history to free memory
        lastRssiValues.clear()
        rssiHistory.clear()
        stuckDetectionCount = 0
    }

    private fun hardStopScanning() {
        Log.d("DnmBeaconManager", "Hard stopping beacon scanning...")
        handler.removeCallbacksAndMessages(null)
        forceRestartRunnable = null
        if (isRanging) {
            try {
                val region = Region("all-beacons", null, null, null)
                beaconManager.stopRangingBeacons(region)
                isRanging = false
            } 
            catch (e: Exception) {
                Log.e("DnmBeaconManager", "Error in hard stop: ${e.message}", e)
            }
        }
        try {
            beaconManager.removeAllRangeNotifiers()
            rangeNotifierAttached = false
            Log.d("DnmBeaconManager", "Removed all range notifiers")
        } catch (e: Exception) {
            Log.e("DnmBeaconManager", "Error removing notifiers: ${e.message}", e)
    }
        if (isBound) {
            try {
                beaconManager.unbind(this)
                isBound = false
                Log.d("DnmBeaconManager", "Unbound beacon manager for hard reset")
            } catch (e: Exception) {
                Log.e("DnmBeaconManager", "Error unbinding: ${e.message}", e)
            }
        }

        lastRssiValues.clear()
        stuckDetectionCount = 0
}
    fun forceRefresh() {
        Log.d("DnmBeaconManager", "Force refresh requested")
        if (isRanging) {
            forceRestart()
        }
    }
    
    private fun runDiagnostics() {
        Log.d("DnmBeaconManager", "=== BEACON DIAGNOSTICS ===")
        
        // Check Bluetooth
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val bluetoothAdapter = bluetoothManager.adapter
        
        if (bluetoothAdapter == null) {
            Log.e("DnmBeaconManager", "Bluetooth not supported")
            return
        }
        
        Log.d("DnmBeaconManager", "Bluetooth enabled: ${bluetoothAdapter.isEnabled}")
        Log.d("DnmBeaconManager", "Bluetooth state: ${bluetoothAdapter.state}")
        
        // Check BLE support
        val hasBLE = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        Log.d("DnmBeaconManager", "BLE supported: $hasBLE")
        
        // Check permissions
        val permissions = arrayOf(
            "android.permission.BLUETOOTH",
            "android.permission.BLUETOOTH_ADMIN", 
            "android.permission.BLUETOOTH_SCAN",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION"
        )
        
        permissions.forEach { permission ->
            val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            Log.d("DnmBeaconManager", "Permission $permission: ${if (granted) "GRANTED" else "DENIED"}")
        }
        
        Log.d("DnmBeaconManager", "BeaconManager parsers: ${beaconManager.beaconParsers.size}")
        Log.d("DnmBeaconManager", "Foreground scan period: ${beaconManager.foregroundScanPeriod}ms")
        Log.d("DnmBeaconManager", "=== END DIAGNOSTICS ===")
    }

    override fun getApplicationContext(): Context = context
    override fun unbindService(connection: android.content.ServiceConnection) = context.unbindService(connection)
    override fun bindService(intent: android.content.Intent, connection: android.content.ServiceConnection, flags: Int) = context.bindService(intent, connection, flags)
}