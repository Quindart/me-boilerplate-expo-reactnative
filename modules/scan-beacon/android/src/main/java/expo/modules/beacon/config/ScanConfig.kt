package expo.modules.beacon.config
data class ScanConfig(
    val expSmoothing: Double = 0.4,
    val rssiHistorySize: Int = 1,
    val updateInterval: Long = 1000L,
    val defaultTxPower: Int = -59
) {
    companion object {
        fun default() = ScanConfig()
    }
} 