package com.officesignal.helper

import android.Manifest
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.officesignal.helper.databinding.ActivityMainBinding
import com.officesignal.helper.model.SignalLogEntry
import com.officesignal.helper.model.SignalSnapshot
import com.officesignal.helper.ui.FixGuideFragment
import com.officesignal.helper.ui.LiveSignalFragment
import com.officesignal.helper.ui.OfficeMapperFragment
import com.officesignal.helper.ui.SpeedTestFragment
import com.officesignal.helper.util.LocalizationHelper
import com.officesignal.helper.util.NetworkMonitor

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    lateinit var networkMonitor: NetworkMonitor
        private set

    private var latestSnapshot: SignalSnapshot? = null
    private var latestLogs: List<SignalLogEntry> = emptyList()

    private val signalFragment = LiveSignalFragment()
    private val speedFragment = SpeedTestFragment()
    private val mapperFragment = OfficeMapperFragment()
    private val fixFragment = FixGuideFragment()
    private var activeFragment: Fragment = signalFragment

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshMonitorNow()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        networkMonitor = NetworkMonitor(this)

        supportFragmentManager.beginTransaction()
            .add(R.id.fragmentContainer, fixFragment, "fix").hide(fixFragment)
            .add(R.id.fragmentContainer, mapperFragment, "mapper").hide(mapperFragment)
            .add(R.id.fragmentContainer, speedFragment, "speed").hide(speedFragment)
            .add(R.id.fragmentContainer, signalFragment, "signal")
            .commit()

        binding.bottomNav.setOnItemSelectedListener { item ->
            val target = when (item.itemId) {
                R.id.nav_signal -> signalFragment
                R.id.nav_speed -> speedFragment
                R.id.nav_mapper -> mapperFragment
                R.id.nav_fix -> fixFragment
                else -> signalFragment
            }
            if (target != activeFragment) {
                supportFragmentManager.beginTransaction()
                    .hide(activeFragment)
                    .show(target)
                    .commit()
                activeFragment = target
            }
            true
        }

        binding.btnLangToggle.setOnClickListener {
            LocalizationHelper.isTamil = !LocalizationHelper.isTamil
            applyLanguageEverywhere()
        }

        applyLanguageEverywhere()
        if (!networkMonitor.hasLocationPermission() || !networkMonitor.hasPhonePermission()) {
            requestNeededPermissions()
        }
    }

    override fun onStart() {
        super.onStart()
        networkMonitor.start { snapshot, logs ->
            latestSnapshot = snapshot
            latestLogs = logs
            runOnUiThread {
                signalFragment.updateUi(snapshot, logs)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        networkMonitor.stop()
    }

    fun requestNeededPermissions() {
        permLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.READ_PHONE_STATE
            )
        )
    }

    fun refreshMonitorNow(): SignalSnapshot {
        val snap = networkMonitor.refreshNow()
        latestSnapshot = snap
        return snap
    }

    fun currentSnapshot(): SignalSnapshot? = latestSnapshot
    fun currentLogs(): List<SignalLogEntry> = latestLogs

    private fun applyLanguageEverywhere() {
        binding.tvAppTitle.text = LocalizationHelper.appTitle()
        binding.tvAppSubtitle.text = LocalizationHelper.appSubtitle()
        binding.btnLangToggle.text = LocalizationHelper.toggleLabel()

        val menu = binding.bottomNav.menu
        menu.findItem(R.id.nav_signal).title = LocalizationHelper.navSignal()
        menu.findItem(R.id.nav_speed).title = LocalizationHelper.navSpeed()
        menu.findItem(R.id.nav_mapper).title = LocalizationHelper.navMapper()
        menu.findItem(R.id.nav_fix).title = LocalizationHelper.navFix()

        signalFragment.applyLanguage()
        speedFragment.applyLanguage()
        mapperFragment.applyLanguage()
        fixFragment.applyLanguage()
    }
}
