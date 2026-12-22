package com.officesignal.helper.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.officesignal.helper.MainActivity
import com.officesignal.helper.R
import com.officesignal.helper.databinding.FragmentLiveSignalBinding
import com.officesignal.helper.model.SignalLogEntry
import com.officesignal.helper.model.SignalSnapshot
import com.officesignal.helper.util.LocalizationHelper

class LiveSignalFragment : Fragment() {

    private var _binding: FragmentLiveSignalBinding? = null
    private val binding get() = _binding!!

    private var latestSnapshot: SignalSnapshot? = null
    private var latestLogs: List<SignalLogEntry> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLiveSignalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnGrantPerm.setOnClickListener {
            (activity as? MainActivity)?.requestNeededPermissions()
        }

        binding.btnRefreshNow.setOnClickListener {
            (activity as? MainActivity)?.refreshMonitorNow()
        }

        applyLanguage()
        (activity as? MainActivity)?.let { act ->
            act.currentSnapshot()?.let { snap ->
                updateUi(snap, act.currentLogs())
            }
        }
    }

    fun applyLanguage() {
        if (_binding == null) return
        binding.tvPermInfo.text = LocalizationHelper.permInfo()
        binding.btnGrantPerm.text = LocalizationHelper.grantPermBtn()
        binding.tvCellHeader.text = LocalizationHelper.cellHeader()
        binding.tvChartLabel.text = LocalizationHelper.chartLabel()
        binding.tvWifiHeader.text = LocalizationHelper.wifiHeader()
        binding.tvLogHeader.text = LocalizationHelper.logHeader()
        binding.btnRefreshNow.text = LocalizationHelper.refreshBtn()
        binding.tvHonestNote.text = LocalizationHelper.honestNote()
        latestSnapshot?.let { updateUi(it, latestLogs) }
    }

    fun updateUi(snapshot: SignalSnapshot, logs: List<SignalLogEntry>) {
        latestSnapshot = snapshot
        latestLogs = logs
        if (_binding == null) return

        val monitor = (activity as? MainActivity)?.networkMonitor
        val needsPerm = monitor != null && (!monitor.hasLocationPermission() || !monitor.hasPhonePermission())
        binding.cardPermission.visibility = if (needsPerm) View.VISIBLE else View.GONE

        val dbmText = snapshot.cellularDbm?.let { "$it dBm" } ?: "-- dBm"
        binding.tvCellDbm.text = dbmText
        binding.tvCellBars.text = "${snapshot.cellularLevel}/4 bars  •  ${snapshot.networkType}"
        binding.tvCellBadge.text = LocalizationHelper.qualityLabel(snapshot.cellularDbm)

        val badgeColor = when {
            snapshot.cellularDbm == null -> R.color.text_secondary
            snapshot.cellularDbm >= -90 -> R.color.status_good
            snapshot.cellularDbm >= -105 -> R.color.status_fair
            else -> R.color.status_weak
        }
        binding.tvCellBadge.setTextColor(ContextCompat.getColor(requireContext(), badgeColor))

        binding.tvCellDetails.text = buildString {
            append("${snapshot.operatorName}  •  Active: ${snapshot.activeTransport}\n")
            append(snapshot.cellInfoSummary)
        }

        binding.signalChart.pushSample(snapshot.cellularDbm)

        if (snapshot.wifiConnected) {
            val rssiStr = snapshot.wifiRssi?.let { "$it dBm" } ?: "--"
            binding.tvWifiMain.text = "${snapshot.wifiSsid}  ($rssiStr)"
            val freqLabel = snapshot.wifiFreqMhz?.let {
                if (it > 4900) "5 GHz" else "2.4 GHz"
            } ?: "--"
            val speedLabel = snapshot.wifiLinkSpeedMbps?.let { "$it Mbps" } ?: "--"
            val vowifiStatus = if (snapshot.isVowifiHint) {
                if (LocalizationHelper.isTamil) "Wi-Fi Calling தயாராக உள்ளது" else "Ready for Wi-Fi Calling"
            } else {
                "--"
            }
            binding.tvWifiDetails.text = "Band: $freqLabel  •  Link: $speedLabel\n$vowifiStatus"
        } else {
            binding.tvWifiMain.text = if (LocalizationHelper.isTamil) "Wi-Fi இணைக்கப்படவில்லை" else "Wi-Fi Not Connected"
            binding.tvWifiDetails.text = if (LocalizationHelper.isTamil) {
                "ஆபீஸ் Wi-Fi இணைத்தால் VoWiFi மூலம் தெளிவாக Call பேசலாம்."
            } else {
                "Connect to Office Wi-Fi to enable VoWiFi calls when cellular is weak."
            }
        }

        binding.tvLogContent.text = if (logs.isEmpty()) {
            "--"
        } else {
            logs.take(8).joinToString("\n") { entry ->
                val prefix = if (entry.isWarning) "!" else "•"
                "[${entry.timeText}] $prefix ${entry.message}"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
