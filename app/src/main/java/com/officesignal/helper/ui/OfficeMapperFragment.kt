package com.officesignal.helper.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.officesignal.helper.MainActivity
import com.officesignal.helper.R
import com.officesignal.helper.databinding.FragmentOfficeMapperBinding
import com.officesignal.helper.databinding.ItemOfficeSpotBinding
import com.officesignal.helper.model.OfficeSpot
import com.officesignal.helper.util.LocalizationHelper
import com.officesignal.helper.util.SpeedDiagnostics
import com.officesignal.helper.util.SpotStorage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class OfficeMapperFragment : Fragment() {

    private var _binding: FragmentOfficeMapperBinding? = null
    private val binding get() = _binding!!

    private lateinit var storage: SpotStorage
    private lateinit var adapter: SpotAdapter
    private val timeFmt = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOfficeMapperBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        storage = SpotStorage(requireContext())

        adapter = SpotAdapter { spotId ->
            val updated = storage.deleteSpot(spotId)
            renderList(updated)
        }
        binding.rvSpots.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSpots.adapter = adapter

        binding.btnCaptureSpot.setOnClickListener { captureCurrentSpot() }
        binding.btnShareReport.setOnClickListener { shareReport() }
        binding.btnClearSpots.setOnClickListener {
            storage.clearAll()
            renderList(emptyList())
        }

        applyLanguage()
        renderList(storage.loadSpots())
    }

    fun applyLanguage() {
        if (_binding == null) return
        binding.tvMapperTitle.text = LocalizationHelper.mapperTitle()
        binding.tvMapperSubtitle.text = LocalizationHelper.mapperSubtitle()
        binding.tilSpotName.hint = LocalizationHelper.spotHint()
        binding.btnCaptureSpot.text = LocalizationHelper.captureSpotBtn()
        binding.btnShareReport.text = LocalizationHelper.shareReportBtn()
        binding.tvSpotsHeader.text = LocalizationHelper.spotsHeader()
        binding.btnClearSpots.text = LocalizationHelper.clearSpotsBtn()
        binding.tvEmptySpots.text = LocalizationHelper.emptySpots()

        binding.chipGroupPresets.removeAllViews()
        LocalizationHelper.presetSpots().forEach { label ->
            val chip = Chip(requireContext()).apply {
                text = label
                isClickable = true
                setOnClickListener {
                    binding.etSpotName.setText(label)
                }
            }
            binding.chipGroupPresets.addView(chip)
        }
        renderList(storage.loadSpots())
    }

    private fun captureCurrentSpot() {
        val rawName = binding.etSpotName.text?.toString()?.trim().orEmpty()
        val spotName = rawName.ifEmpty {
            LocalizationHelper.presetSpots().first()
        }

        binding.btnCaptureSpot.isEnabled = false
        val snap = (activity as? MainActivity)?.refreshMonitorNow()

        viewLifecycleOwner.lifecycleScope.launch {
            val ping = SpeedDiagnostics.quickPingMs()
            val spot = OfficeSpot(
                id = UUID.randomUUID().toString(),
                name = spotName,
                cellularDbm = snap?.cellularDbm,
                networkType = snap?.networkType ?: "Unknown",
                wifiRssi = snap?.wifiRssi,
                pingMs = ping,
                timestampText = timeFmt.format(Date())
            )
            val updated = storage.addSpot(spot)
            if (_binding != null) {
                binding.btnCaptureSpot.isEnabled = true
                binding.etSpotName.text?.clear()
                renderList(updated)
                Toast.makeText(
                    requireContext(),
                    if (LocalizationHelper.isTamil) "இடம் சேமிக்கப்பட்டது: $spotName" else "Saved: $spotName",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun shareReport() {
        val spots = storage.loadSpots()
        if (spots.isEmpty()) {
            Toast.makeText(
                requireContext(),
                if (LocalizationHelper.isTamil) "முதலில் குறைந்தது 1 இடத்தை சேமிக்கவும்" else "Capture at least 1 spot first",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val report = storage.buildItReport(spots)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Office Signal & Dead-Zone Report")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(intent, LocalizationHelper.shareReportBtn()))
    }

    private fun renderList(spots: List<OfficeSpot>) {
        if (_binding == null) return
        binding.tvEmptySpots.visibility = if (spots.isEmpty()) View.VISIBLE else View.GONE
        binding.rvSpots.visibility = if (spots.isEmpty()) View.GONE else View.VISIBLE
        adapter.submit(spots)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class SpotAdapter(
        private val onDelete: (String) -> Unit
    ) : RecyclerView.Adapter<SpotAdapter.SpotVH>() {

        private val items = mutableListOf<OfficeSpot>()

        fun submit(newItems: List<OfficeSpot>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SpotVH {
            val binding = ItemOfficeSpotBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return SpotVH(binding)
        }

        override fun onBindViewHolder(holder: SpotVH, position: Int) {
            val spot = items[position]
            val ctx = holder.itemView.context
            holder.binding.tvSpotName.text = "#${position + 1}  ${spot.name}"
            val cellStr = spot.cellularDbm?.let { "$it dBm" } ?: "No Cell"
            val wifiStr = spot.wifiRssi?.let { "$it dBm" } ?: "No Wi-Fi"
            val pingStr = spot.pingMs?.let { "$it ms" } ?: "Timeout"
            holder.binding.tvSpotMetrics.text =
                "Cell: $cellStr (${spot.networkType})  •  Wi-Fi: $wifiStr  •  Ping: $pingStr"
            holder.binding.tvSpotTime.text = spot.timestampText

            val qualityDbm = spot.cellularDbm ?: spot.wifiRssi
            holder.binding.tvSpotBadge.text = LocalizationHelper.qualityLabel(qualityDbm)

            val colorRes = when {
                qualityDbm == null -> R.color.text_secondary
                qualityDbm >= -90 -> R.color.status_good
                qualityDbm >= -105 -> R.color.status_fair
                else -> R.color.status_weak
            }
            val color = ContextCompat.getColor(ctx, colorRes)
            holder.binding.tvSpotBadge.setTextColor(color)
            holder.binding.viewStatusBar.setBackgroundColor(color)

            holder.binding.btnDeleteSpot.setOnClickListener {
                onDelete(spot.id)
            }
        }

        override fun getItemCount(): Int = items.size

        class SpotVH(val binding: ItemOfficeSpotBinding) : RecyclerView.ViewHolder(binding.root)
    }
}
