package expo.modules.beacon

import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import expo.modules.kotlin.Promise
import android.util.Log
import org.altbeacon.beacon.Beacon
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap


import expo.modules.beacon.processor.RssiProcessor
import expo.modules.beacon.config.ScanConfig

import org.altbeacon.beacon.BeaconManager
import org.altbeacon.beacon.service.RunningAverageRssiFilter

class ScanBeaconModule : Module() {
  private var dnmBeaconManager: DnmBeaconManager? = null
  private var isInitialized = false
  private var currentState = "not_initialized"
  private var validIds: Set<String> = emptySet()
  private var streamRawData: Boolean = false
  private var callbackInterval: Double = 1.0
  private var rssiHistorySize: Int = 1
  private var expSmoothing: Double = 0.4
  private var rssiProcessor: RssiProcessor? = null
  private var smoothingEnabled: Boolean = false
  
  // Accumulation map for beacons (id -> beacon data)
  private val accumulatedBeacons = ConcurrentHashMap<String, MutableMap<String, Any>>()
  private var timerHandler: Handler? = null
  private var timerRunnable: Runnable? = null
  
  override fun definition() = ModuleDefinition {
    Name("ScanBeacon")
    Events("onData", "onStatus")
    Constants(
      "STATE_SCANNING" to "scanning",
      "STATE_NOT_SCANNING" to "not_scanning", 
      "STATE_BLUETOOTH_UNSUPPORTED" to "bluetooth_unsupported",
      "STATE_UNAUTHORIZED" to "unauthorized",
      "STATE_BLUETOOTH_OFF" to "bluetooth_off",
      "PI" to Math.PI
    )
    AsyncFunction("initialize") { props: Map<String, Any>, promise: Promise ->
      try {
        // Parse all initialization parameters
        val validIdsList = props["validIds"] as? List<String> ?: emptyList()
        val callbackIntervalValue = props["callbackInterval"] as? Double ?: 2.0 // Tăng từ 1.0 lên 2.0 giây
        val streamRawDataValue = props["streamRawData"] as? Boolean ?: false
        
        // Parse config object if provided
        val config = props["config"] as? Map<String, Any> ?: emptyMap()
        val rssiHistorySizeValue = config["rssiHistorySize"] as? Int ?: 1
        val expSmoothingValue = config["expSmoothing"] as? Double ?: 0.4
        
        Log.d("ScanBeaconModule", "Initialize called with:")
        Log.d("ScanBeaconModule", "  validIds: $validIdsList")
        Log.d("ScanBeaconModule", "  callbackInterval: $callbackIntervalValue")
        Log.d("ScanBeaconModule", "  streamRawData: $streamRawDataValue")
        Log.d("ScanBeaconModule", "  rssiHistorySize: $rssiHistorySizeValue")
        Log.d("ScanBeaconModule", "  expSmoothing: $expSmoothingValue")
        
        // Store configuration
        validIds = validIdsList.toSet()
        callbackInterval = callbackIntervalValue
        streamRawData = streamRawDataValue
        rssiHistorySize = rssiHistorySizeValue
        expSmoothing = expSmoothingValue
        
        
        // Determine if smoothing should be enabled
        smoothingEnabled = streamRawData
        if (smoothingEnabled) {
          val scanConfig = ScanConfig(
            expSmoothing = expSmoothing,
            rssiHistorySize = rssiHistorySize,
            updateInterval = (callbackInterval * 1000).toLong()
          )
          rssiProcessor = RssiProcessor(scanConfig)
        } else {
          rssiProcessor = null
        }
        
        // Initialize the DnmBeaconManager with enhanced functionality
        val context = appContext.reactContext ?: appContext.currentActivity!!
        dnmBeaconManager = DnmBeaconManager(context).apply {
          setBeaconDetectionCallback { beacons ->
            handleBeaconDetection(beacons)
          }
        }
        
        isInitialized = true
        currentState = "not_scanning"
        
        // Send status update using Handler to ensure main thread
        Handler(Looper.getMainLooper()).post {
          sendEvent("onStatus", mapOf("status" to currentState))
        }
        
        promise.resolve(null)
      } catch (e: Exception) {
        Log.e("ScanBeaconModule", "Error initializing: ${e.message}", e)
        promise.reject("INIT_ERROR", "Failed to initialize beacon scanner: ${e.message}", e)
      }
    }

    Function("getStateOfScan") {
      return@Function currentState
    }

    AsyncFunction("startScan") { promise: Promise ->
      try {
        Log.d("ScanBeaconModule", "Start scan called")
        
        if (!isInitialized) {
          promise.reject("NOT_INITIALIZED", "Module not initialized", null)
          return@AsyncFunction
        }
        
        dnmBeaconManager?.startScanning()
        currentState = "scanning"
        
        // Send status update
        sendEvent("onStatus", mapOf("status" to currentState))
        
        // Start timer for periodic callback
        startPeriodicCallback()
        
        promise.resolve(currentState)
      } catch (e: Exception) {
        Log.e("ScanBeaconModule", "Error starting scan: ${e.message}", e)
        currentState = "not_scanning"
        sendEvent("onStatus", mapOf("status" to currentState))
        promise.reject("START_ERROR", "Failed to start scanning: ${e.message}", e)
      }
    }

    AsyncFunction("stopScan") { promise: Promise ->
      try {
        Log.d("ScanBeaconModule", "Stop scan called")
        
        dnmBeaconManager?.stopScanning()
        currentState = "not_scanning"
        // Send status update
        sendEvent("onStatus", mapOf("status" to currentState))
        // Stop timer and clear accumulated beacons
        stopPeriodicCallback()
        
        promise.resolve(currentState)
      } catch (e: Exception) {
        Log.e("ScanBeaconModule", "Error stopping scan: ${e.message}", e)
        promise.reject("STOP_ERROR", "Failed to stop scanning: ${e.message}", e)
      }
    }

    // Force refresh function to combat RSSI stuck
    AsyncFunction("forceRefresh") { promise: Promise ->
      try {
        Log.d("ScanBeaconModule", "Force refresh called")
        if (!isInitialized) {
          promise.reject("NOT_INITIALIZED", "Module not initialized", null)
          return@AsyncFunction
        }
        // Force refresh the beacon manager
        dnmBeaconManager?.forceRefresh()
        
        // Clear accumulated beacons to get fresh data
        accumulatedBeacons.clear()
        
        promise.resolve("refresh_triggered")
      } catch (e: Exception) {
        Log.e("ScanBeaconModule", "Error forcing refresh: ${e.message}", e)
        promise.reject("REFRESH_ERROR", "Failed to force refresh: ${e.message}", e)
      }
    }

    // Update callback interval function
    AsyncFunction("updateCallbackInterval") { interval: Double, promise: Promise ->
      try {
        Log.d("ScanBeaconModule", "Update callback interval to: $interval")
        
        callbackInterval = if (interval > 0) interval else 1.0
        
        // Restart timer with new interval if currently scanning
        if (currentState == "scanning") {
          stopPeriodicCallback()
          startPeriodicCallback()
        }
        
        promise.resolve(callbackInterval)
      } catch (e: Exception) {
        Log.e("ScanBeaconModule", "Error updating callback interval: ${e.message}", e)
        promise.reject("UPDATE_ERROR", "Failed to update callback interval: ${e.message}", e)
      }
    }

    // Legacy function for compatibility
    AsyncFunction("setValueAsync") { value: String, promise: Promise ->
      Log.d("ScanBeaconModule", "setValueAsync called with: $value")
      promise.resolve(null)
    }
  } // <-- Đây là closing brace cho definition()
  
  // Accumulate beacons, do not send immediately
  private fun handleBeaconDetection(beacons: Collection<Beacon>) {
    try {
      val filteredBeacons = beacons.filter { beacon ->
        val macAddress = beacon.bluetoothAddress
        validIds.isEmpty() || validIds.contains(macAddress)
      }
      filteredBeacons.forEach { beacon ->
        val key = beacon.bluetoothAddress
        val rssiValue = if (smoothingEnabled && rssiProcessor != null) {
          rssiProcessor!!.processRssi(beaconId = key, rawRssi = beacon.rssi, beaconName = beacon.bluetoothName)
        } else {
          beacon.rssi.toDouble()
        }
        val beaconMap: MutableMap<String, Any> = mutableMapOf(
          "id" to beacon.bluetoothAddress,
          "rssi" to rssiValue,
          "name" to (beacon.bluetoothName ?: ""),
          "filtered" to smoothingEnabled
        )
        accumulatedBeacons[key] = beaconMap
      }
    } catch (e: Exception) {
      Log.e("ScanBeaconModule", "Error accumulating beacon detection: ", e)
    }
  }

  // Timer logic for periodic callback
  private fun startPeriodicCallback() {
    timerHandler = Handler(Looper.getMainLooper())
    timerRunnable = object : Runnable {
      override fun run() {
        sendAccumulatedBeacons()
        timerHandler?.postDelayed(this, (callbackInterval * 1000).toLong())
      }
    }
    timerHandler?.postDelayed(timerRunnable!!, (callbackInterval * 1000).toLong())
  }

  private fun stopPeriodicCallback() {
    timerHandler?.removeCallbacksAndMessages(null)
    timerHandler = null
    timerRunnable = null
    accumulatedBeacons.clear()
  }

  // Send all accumulated beacons and clear
  private fun sendAccumulatedBeacons() {
    try {
      val beaconsList = accumulatedBeacons.values.toList()
      val jsonArray = JSONArray()
      beaconsList.forEach { signal ->
        val jsonObject = JSONObject()
        jsonObject.put("id", signal["id"])
        jsonObject.put("rssi", signal["rssi"])
        jsonObject.put("name", signal["name"])
        jsonObject.put("filtered", signal["filtered"])
        jsonArray.put(jsonObject)
      }
      sendEvent("onData", mapOf("beacons" to jsonArray.toString()))
      // Không clear accumulatedBeacons để giữ beacon cuối cùng
      Log.d("ScanBeaconModule", "Sent ${beaconsList.size} accumulated beacons")
    } catch (e: Exception) {
      Log.e("ScanBeaconModule", "Error sending accumulated beacons: ", e)
    }
  }
}