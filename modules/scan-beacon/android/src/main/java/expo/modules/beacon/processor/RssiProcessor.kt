package expo.modules.beacon.processor

import expo.modules.beacon.config.ScanConfig
import expo.modules.beacon.models.BeaconData

class RssiProcessor(private val config: ScanConfig) {
    private val beacons = mutableMapOf<String, BeaconData>()
    /**
     * Process RSSI with exponential smoothing and median filtering
     * Simplified version - only smoothing, no confidence scoring
     */
    fun processRssi(beaconId: String, rawRssi: Int, beaconName: String? = null): Double {
        // Get or create beacon data
        val beaconData = beacons.getOrPut(beaconId) {
            BeaconData(
                id = beaconId,
                name = beaconName,
                filteredRssi = rawRssi.toDouble()
            )
        }
        // Update name if provided
        if (beaconName != null && beaconData.name != beaconName) {
            beacons[beaconId] = beaconData.copy(name = beaconName)
        }
        // Exponential smoothing
        val smoothedRssi = config.expSmoothing * rawRssi.toDouble() + 
                          (1 - config.expSmoothing) * beaconData.filteredRssi
        // Update RSSI history
        beaconData.updateRssi(smoothedRssi, config.rssiHistorySize)
        
        // Calculate median RSSI for stabilizing
        val medianRssi = beaconData.getMedianRssi()
        // Update filtered RSSI
        beaconData.filteredRssi = medianRssi
        
        return medianRssi
    }
    fun getAllBeacons(): List<BeaconData> {
        return beacons.values.toList()
    }
    fun getBeacon(beaconId: String): BeaconData? = beacons[beaconId]
    fun clearAll() {
        beacons.clear()
    }
} 