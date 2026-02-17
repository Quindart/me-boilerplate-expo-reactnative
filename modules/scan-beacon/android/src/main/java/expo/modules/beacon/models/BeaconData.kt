package expo.modules.beacon.models

data class BeaconData(
    val id: String,
    val name: String?,
    val rssiHistory: MutableList<Double> = mutableListOf(),
    var filteredRssi: Double = 0.0,
    var lastUpdated: Long = System.currentTimeMillis()
) {
    fun updateRssi(newRssi: Double, historySize: Int) {
        rssiHistory.add(newRssi)
        if (rssiHistory.size > historySize) {
            rssiHistory.removeAt(0)
        }
        lastUpdated = System.currentTimeMillis()
    }
    fun getMedianRssi(): Double {
        if (rssiHistory.isEmpty()) return filteredRssi
        val sorted = rssiHistory.sorted()
        return sorted[sorted.size / 2]
    }
    
    fun isExpired(timeoutMs: Long): Boolean {
        return System.currentTimeMillis() - lastUpdated > timeoutMs
    }
} 