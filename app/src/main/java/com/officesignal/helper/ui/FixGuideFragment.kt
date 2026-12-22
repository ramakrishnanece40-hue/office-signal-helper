package com.officesignal.helper.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.officesignal.helper.databinding.FragmentFixGuideBinding
import com.officesignal.helper.util.LocalizationHelper

class FixGuideFragment : Fragment() {

    private var _binding: FragmentFixGuideBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFixGuideBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnWifiCalling.setOnClickListener {
            openSettingsWithFallback(
                "android.settings.WIFI_CALLING_SETTINGS",
                Settings.ACTION_WIRELESS_SETTINGS,
                Settings.ACTION_SETTINGS
            )
        }

        binding.btnNetworkMode.setOnClickListener {
            openSettingsWithFallback(
                Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
                Settings.ACTION_DATA_ROAMING_SETTINGS,
                Settings.ACTION_WIRELESS_SETTINGS
            )
        }

        binding.btnAirplaneMode.setOnClickListener {
            openSettingsWithFallback(
                Settings.ACTION_AIRPLANE_MODE_SETTINGS,
                Settings.ACTION_WIRELESS_SETTINGS,
                Settings.ACTION_SETTINGS
            )
        }

        binding.btnWifiSettings.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                openSettingsWithFallback(
                    Settings.Panel.ACTION_WIFI,
                    Settings.ACTION_WIFI_SETTINGS,
                    Settings.ACTION_SETTINGS
                )
            } else {
                openSettingsWithFallback(
                    Settings.ACTION_WIFI_SETTINGS,
                    Settings.ACTION_SETTINGS
                )
            }
        }

        applyLanguage()
    }

    fun applyLanguage() {
        if (_binding == null) return
        binding.tvShortcutsHeader.text = LocalizationHelper.shortcutsHeader()
        binding.tvShortcutsSub.text = LocalizationHelper.shortcutsSub()
        binding.btnWifiCalling.text = LocalizationHelper.btnWifiCalling()
        binding.btnNetworkMode.text = LocalizationHelper.btnNetworkMode()
        binding.btnAirplaneMode.text = LocalizationHelper.btnAirplaneMode()
        binding.btnWifiSettings.text = LocalizationHelper.btnWifiSettings()
        binding.tvGuideHeader.text = LocalizationHelper.guideHeader()
        binding.tvGuideBody.text = LocalizationHelper.guideBody()
    }

    private fun openSettingsWithFallback(vararg actions: String) {
        for (action in actions) {
            try {
                val intent = Intent(action)
                startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        Toast.makeText(requireContext(), "Unable to open system settings", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
