package com.officesignal.helper.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthNr
import android.telephony.PhoneStateListener
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.officesignal.helper.model.SignalLogEntry
import com.officesignal.helper.model.SignalSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NetworkMonitor(private val context: Context) {

    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private var latestDbm: Int? = null
    private var latestLevel: Int = 0
    private var lastLoggedState: String? = null
    private val eventLog = ArrayDeque<SignalLogEntry>(25)

    private var onUpdate: ((SignalSnapshot, List<SignalLogEntry>) -> Unit)? = null
    private var isStarted = false

    private var telephonyCallback: TelephonyCallback? = null

    @Suppress("DEPRECATION")
    private var phoneStateListener: PhoneStateListener? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            emitSnapshot()
        }

        override fun onLost(network: Network) {
            addLog("Network connection lost / changed", true)
            emitSnapshot()
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            emitSnapshot()
        }
    }

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun start(listener: (SignalSnapshot, List<SignalLogEntry>) -> Unit) {
        onUpdate = listener
        if (isStarted) {
            emitSnapshot()
            return
        }
        isStarted = true

        try {
            connectivityManager.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cb = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                    updateFromSignalStrength(signalStrength)
                    emitSnapshot()
                }
            }
            telephonyCallback = cb
            try {
                telephonyManager.registerTelephonyCallback(context.mainExecutor, cb)
            } catch (_: SecurityException) {
            }
        } else {
            @Suppress("DEPRECATION")
            val listenerLegacy = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onSignalStrengthsChanged(signalStrength: SignalStrength?) {
                    if (signalStrength != null) {
                        updateFromSignalStrength(signalStrength)
                        emitSnapshot()
                    }
                }
            }
            phoneStateListener = listenerLegacy
            try {
                @Suppress("DEPRECATION")
                telephonyManager.listen(
                    listenerLegacy,
                    PhoneStateListener.LISTEN_SIGNAL_STRENGTHS
                )
            } catch (_: SecurityException) {
            }
        }

        addLog("Monitor started", false)
        emitSnapshot()
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            telephonyCallback?.let {
                try {
                    telephonyManager.unregisterTelephonyCallback(it)
                } catch (_: Exception) {
                }
            }
            telephonyCallback = null
        } else {
            @Suppress("DEPRECATION")
            phoneStateListener?.let {
                try {
                    telephonyManager.listen(it, PhoneStateListener.LISTEN_NONE)
                } catch (_: Exception) {
                }
            }
            phoneStateListener = null
        }
    }

    fun refreshNow(): SignalSnapshot {
        val snap = readSnapshot()
        onUpdate?.invoke(snap, eventLog.toList())
        return snap
    }

    private fun updateFromSignalStrength(signalStrength: SignalStrength) {
        latestLevel = signalStrength.level
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val strengths = signalStrength.cellSignalStrengths
            if (strengths.isNotEmpty()) {
                val primary = strengths.firstOrNull { it.dbm in -145..-30 }
                if (primary != null) {
                    latestDbm = primary.dbm
                }
            }
        }
    }

    private fun emitSnapshot() {
        val snap = readSnapshot()
        trackStateTransitions(snap)
        onUpdate?.invoke(snap, eventLog.toList())
    }

    private fun trackStateTransitions(snap: SignalSnapshot) {
        val summary = "${snap.activeTransport}|${snap.networkType}"
        if (lastLoggedState != null && lastLoggedState != summary) {
            val isWarn = snap.activeTransport == "Offline" ||
                (snap.cellularDbm != null && snap.cellularDbm < -110)
            addLog("Switched → ${snap.activeTransport} (${snap.networkType})", isWarn)
        }
        if (snap.cellularDbm != null && snap.cellularDbm < -112) {
            val last = eventLog.firstOrNull()
            if (last == null || !last.message.contains("Weak cellular")) {
                addLog("Weak cellular detected (${snap.cellularDbm} dBm)", true)
            }
        }
        lastLoggedState = summary
    }

    private fun addLog(msg: String, isWarning: Boolean) {
        val entry = SignalLogEntry(timeFmt.format(Date()), msg, isWarning)
        eventLog.addFirst(entry)
        while (eventLog.size > 15) {
            eventLog.removeLast()
        }
    }

    fun readSnapshot(): SignalSnapshot {
        var cellDbm = latestDbm
        var cellLevel = latestLevel
        var cellSummary = if (hasLocationPermission()) "Searching tower..." else "Grant Location for Cell ID"

        if (hasLocationPermission()) {
            try {
                val allCells = telephonyManager.allCellInfo
                val registered = allCells?.firstOrNull { it.isRegistered } ?: allCells?.firstOrNull()
                when (registered) {
                    is CellInfoLte -> {
                        val dbm = registered.cellSignalStrength.dbm
                        if (dbm in -145..-30) cellDbm = dbm
                        cellLevel = registered.cellSignalStrength.level
                        val id = registered.cellIdentity
                        cellSummary = "LTE PCI:${id.pci} TAC:${id.tac}"
                    }
                    is CellInfoWcdma -> {
                        val dbm = registered.cellSignalStrength.dbm
                        if (dbm in -145..-30) cellDbm = dbm
                        cellLevel = registered.cellSignalStrength.level
                        cellSummary = "3G PSC:${registered.cellIdentity.psc}"
                    }
                    is CellInfoGsm -> {
                        val dbm = registered.cellSignalStrength.dbm
                        if (dbm in -145..-30) cellDbm = dbm
                        cellLevel = registered.cellSignalStrength.level
                        cellSummary = "2G CID:${registered.cellIdentity.cid}"
                    }
                    else -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && registered is CellInfoNr) {
                            val ss = registered.cellSignalStrength as? CellSignalStrengthNr
                            val dbm = ss?.dbm
                            if (dbm != null && dbm in -145..-30) cellDbm = dbm
                            if (ss != null) cellLevel = ss.level
                            cellSummary = "5G NR Registered"
                        }
                    }
                }
            } catch (_: SecurityException) {
            }
        }

        val operator = try {
            telephonyManager.networkOperatorName?.takeIf { it.isNotBlank() } ?: "Unknown Carrier"
        } catch (_: Exception) {
            "Unknown Carrier"
        }

        val netType = readNetworkTypeName()
        val activeNet = connectivityManager.activeNetwork
        val caps = if (activeNet != null) connectivityManager.getNetworkCapabilities(activeNet) else null

        val activeTransport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        var wifiSsid = "--"
        var wifiRssi: Int? = null
        var wifiFreq: Int? = null
        var wifiSpeed: Int? = null

        if (wifiConnected) {
            val info: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                (caps?.transportInfo as? WifiInfo) ?: @Suppress("DEPRECATION") wifiManager.connectionInfo
            } else {
                @Suppress("DEPRECATION")
                wifiManager.connectionInfo
            }
            if (info != null) {
                val rawSsid = info.ssid?.replace("\"", "") ?: ""
                wifiSsid = if (rawSsid.isBlank() || rawSsid == "<unknown ssid>") {
                    if (hasLocationPermission()) "Office Wi-Fi (Enable GPS for SSID)" else "Grant Location for SSID"
                } else {
                    rawSsid
                }
                if (info.rssi in -120..-10) wifiRssi = info.rssi
                wifiFreq = info.frequency.takeIf { it > 0 }
                wifiSpeed = info.linkSpeed.takeIf { it > 0 }
            }
        }

        val vowifiHint = wifiConnected && (
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_IMS) == true ||
                wifiRssi != null
            )

        return SignalSnapshot(
            cellularDbm = cellDbm,
            cellularLevel = cellLevel.coerceIn(0, 4),
            networkType = netType,
            operatorName = operator,
            cellInfoSummary = cellSummary,
            wifiConnected = wifiConnected,
            wifiSsid = wifiSsid,
            wifiRssi = wifiRssi,
            wifiFreqMhz = wifiFreq,
            wifiLinkSpeedMbps = wifiSpeed,
            activeTransport = activeTransport,
            isVowifiHint = vowifiHint
        )
    }

    private fun readNetworkTypeName(): String {
        return try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                telephonyManager.dataNetworkType
            } else {
                @Suppress("DEPRECATION")
                telephonyManager.networkType
            }
            when (type) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_GPRS,
                TelephonyManager.NETWORK_TYPE_CDMA -> "2G"
                TelephonyManager.NETWORK_TYPE_IWLAN -> "Wi-Fi Calling"
                else -> "No Data"
            }
        } catch (_: SecurityException) {
            "Permission Needed"
        }
    }
}
