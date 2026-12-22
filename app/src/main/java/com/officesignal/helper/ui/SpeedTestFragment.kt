package com.officesignal.helper.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.officesignal.helper.MainActivity
import com.officesignal.helper.databinding.FragmentSpeedTestBinding
import com.officesignal.helper.model.SpeedTestResult
import com.officesignal.helper.util.LocalizationHelper
import com.officesignal.helper.util.SpeedDiagnostics
import kotlinx.coroutines.launch
import java.util.Locale

class SpeedTestFragment : Fragment() {

    private var _binding: FragmentSpeedTestBinding? = null
    private val binding get() = _binding!!

    private var isRunning = false
    private var lastResult: SpeedTestResult? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSpeedTestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnRunSpeedTest.setOnClickListener {
            if (!isRunning) startTest()
        }

        applyLanguage()
        lastResult?.let { renderResult(it) }
    }

    fun applyLanguage() {
        if (_binding == null) return
        binding.tvSpeedTitle.text = LocalizationHelper.speedTitle()
        binding.tvSpeedSubtitle.text = LocalizationHelper.speedSubtitle()
        binding.btnRunSpeedTest.text = LocalizationHelper.runSpeedBtn(isRunning)
        binding.tvResultHeader.text = LocalizationHelper.resultHeader()
        if (lastResult == null) {
            binding.tvMetricsBreakdown.text = if (LocalizationHelper.isTamil) {
                "DNS: --\nPing (Min / Avg / Max): --\nJitter: --\nSuccess Rate: --"
            } else {
                "DNS Lookup: --\nPing (Min / Avg / Max): --\nJitter: --\nSuccess Rate: --"
            }
            binding.tvSpeedVerdict.text = if (LocalizationHelper.isTamil) {
                "சோதனை தொடங்க மேலே உள்ள பட்டனை அழுத்தவும்."
            } else {
                "Tap 'Run Diagnostics Test' to measure real latency, jitter, and download speed."
            }
        } else {
            lastResult?.let { renderResult(it) }
        }
    }

    private fun startTest() {
        isRunning = true
        binding.btnRunSpeedTest.isEnabled = false
        binding.btnRunSpeedTest.text = LocalizationHelper.runSpeedBtn(true)
        binding.progressSpeed.visibility = View.VISIBLE
        binding.progressSpeed.progress = 5

        val transport = (activity as? MainActivity)?.currentSnapshot()?.activeTransport ?: "Active Network"

        viewLifecycleOwner.lifecycleScope.launch {
            val result = SpeedDiagnostics.runFullDiagnostics(transport) { pct, status ->
                if (_binding != null) {
                    binding.progressSpeed.progress = pct
                    binding.tvSpeedStatus.text = status
                }
            }
            lastResult = result
            isRunning = false
            if (_binding != null) {
                binding.btnRunSpeedTest.isEnabled = true
                binding.btnRunSpeedTest.text = LocalizationHelper.runSpeedBtn(false)
                binding.progressSpeed.visibility = View.GONE
                binding.tvSpeedStatus.text = ""
                renderResult(result)
            }
        }
    }

    private fun renderResult(r: SpeedTestResult) {
        if (_binding == null) return
        binding.tvDownloadValue.text = String.format(Locale.US, "%.2f Mbps", r.downloadMbps)

        val dnsStr = if (r.dnsMs >= 0) "${r.dnsMs} ms" else "Failed"
        val pingStr = if (r.pingAvgMs >= 0) "${r.pingMinMs} / ${r.pingAvgMs} / ${r.pingMaxMs} ms" else "Timeout"

        binding.tvMetricsBreakdown.text = buildString {
            append("Transport: ${r.transportName}\n")
            append("DNS Lookup: $dnsStr\n")
            append("Ping (Min / Avg / Max): $pingStr\n")
            append("Jitter: ${r.jitterMs} ms\n")
            append("Reachability: ${r.successPct}%")
            if (r.errorNote != null) append("\nNote: ${r.errorNote}")
        }

        binding.tvSpeedVerdict.text = when {
            r.successPct == 0 || r.pingAvgMs < 0 -> if (LocalizationHelper.isTamil) {
                "இணைய இணைப்பு கிடைக்கவில்லை. Wi-Fi அல்லது 4G-க்கு மாற்றி மீண்டும் சோதிக்கவும்."
            } else {
                "No reachable internet response. Switch to Office Wi-Fi or toggle Airplane Mode."
            }
            r.pingAvgMs <= 60 && r.jitterMs <= 20 && r.downloadMbps >= 5.0 -> if (LocalizationHelper.isTamil) {
                "சிறப்பான இணைப்பு: HD Voice / Video Calls மற்றும் Wi-Fi Calling-க்கு ஏற்றது."
            } else {
                "Healthy connection: Suitable for crisp voice/video calls and Wi-Fi Calling."
            }
            r.pingAvgMs <= 120 && r.downloadMbps >= 1.5 -> if (LocalizationHelper.isTamil) {
                "மிதமான இணைப்பு: சாதாரண Call வேலை செய்யும், ஆனால் பெரிய கோப்புகளுக்கு வேகம் குறையலாம்."
            } else {
                "Moderate connection: Voice calls usable, but jitter or speed may dip on video calls."
            }
            else -> if (LocalizationHelper.isTamil) {
                "பலவீனமான இணைப்பு: அதிக Ping/Jitter உள்ளதால் Call Cut ஆகலாம். ஜன்னல் பக்கம் அல்லது Wi-Fi பயன்படுத்தவும்."
            } else {
                "Weak / unstable link: High latency or low throughput may drop calls. Move near a window or use Office Wi-Fi."
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
