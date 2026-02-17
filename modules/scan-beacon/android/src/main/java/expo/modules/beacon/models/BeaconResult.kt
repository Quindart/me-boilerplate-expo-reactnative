package expo.modules.beacon.models

data class BeaconResult(
    val id: String,
    val name: String,
    val rssi: Double,
    val macAddress: String,
    val distance: Double,
    val txPower: Int
) {
    companion object {
        fun fromBeaconData(beaconData: BeaconData, macAddress: String, distance: Double, txPower: Int): BeaconResult {
            return BeaconResult(
                id = beaconData.id,
                name = beaconData.name ?: "Unknown",
                rssi = beaconData.filteredRssi,
                macAddress = macAddress,
                distance = distance,
                txPower = txPower
            )
        }
    }
} 