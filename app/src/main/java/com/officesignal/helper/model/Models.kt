package com.officesignal.helper.model

data class SignalSnapshot(
    val cellularDbm: Int?,
    val cellularLevel: Int,
    val networkType: String,
    val operatorName: String,
    val cellInfoSummary: String,
    val wifiConnected: Boolean,
    val wifiSsid: String,
    val wifiRssi: Int?,
    val wifiFreqMhz: Int?,
    val wifiLinkSpeedMbps: Int?,
    val activeTransport: String,
    val isVowifiHint: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class SignalLogEntry(
    val timeText: String,
    val message: String,
    val isWarning: Boolean
)

data class SpeedTestResult(
    val transportName: String,
    val dnsMs: Long,
    val pingMinMs: Long,
    val pingAvgMs: Long,
    val pingMaxMs: Long,
    val jitterMs: Long,
    val successPct: Int,
    val downloadMbps: Double,
    val errorNote: String? = null
)

data class OfficeSpot(
    val id: String,
    val name: String,
    val cellularDbm: Int?,
    val networkType: String,
    val wifiRssi: Int?,
    val pingMs: Long?,
    val timestampText: String
) {
    fun score(): Int {
        val cellScore = cellularDbm?.let { (it + 130).coerceIn(0, 80) } ?: 0
        val wifiScore = wifiRssi?.let { (it + 110).coerceIn(0, 60) } ?: 0
        return maxOf(cellScore, wifiScore)
    }
}
