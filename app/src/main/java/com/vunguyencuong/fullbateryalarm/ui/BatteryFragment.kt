package com.vunguyencuong.fullbateryalarm.ui

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.vunguyencuong.fullbateryalarm.databinding.FragmentBatteryBinding


class BatteryFragment : Fragment() {

    private lateinit var binding: FragmentBatteryBinding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        binding = FragmentBatteryBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        getBatterInformation()
    }

    private fun getBatterInformation(){
        val batteryStatus = requireContext().registerReceiver(null,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))

        val statusCharging = batteryStatus?.getIntExtra(android.os.BatteryManager.ACTION_CHARGING, -1) ?: -1
        statusCharging(statusCharging)

        val batteryPercent = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) ?: -1
        binding.textBatterPercent.text = "$batteryPercent"

        // Lấy capacity bằng cách đọc từ file system (nếu có)
        try {
            val batteryManager = requireContext().getSystemService(android.content.Context.BATTERY_SERVICE) as android.os.BatteryManager

            // Thử lấy charge counter hiện tại
            val chargeCounter = batteryManager.getLongProperty(android.os.BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)

            if (chargeCounter > 0) {
                // Ước tính capacity dựa trên charge counter và phần trăm pin
                val estimatedCapacity = if (batteryPercent > 0) {
                    (chargeCounter * 100 / batteryPercent) / 1000 // Chuyển sang mAh
                } else {
                    chargeCounter / 1000
                }
                binding.capacity.text = "$estimatedCapacity mAh"
            } else {
                // Fallback: Đọc từ file system
                val capacity = getBatteryCapacityFromFile()
                binding.capacity.text = "$capacity mAh"
            }
        } catch (e: Exception) {
            // Fallback: Đọc từ file system
            val capacity = getBatteryCapacityFromFile()
            binding.capacity.text = "$capacity mAh"
        }
        val batteryHealth = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_HEALTH, -1) ?: -1
        when (batteryHealth) {
            android.os.BatteryManager.BATTERY_HEALTH_GOOD -> binding.health.text = "Good"
            android.os.BatteryManager.BATTERY_HEALTH_OVERHEAT -> binding.health.text = "Overheat"
            android.os.BatteryManager.BATTERY_HEALTH_DEAD -> binding.health.text = "Dead"
            android.os.BatteryManager.BATTERY_HEALTH_UNKNOWN -> binding.health.text = "Unknown"
            else -> binding.health.text = "Unknown"
        }

        val batteryType = batteryStatus?.getStringExtra(android.os.BatteryManager.EXTRA_TECHNOLOGY) ?: "Unknown"
        binding.type.text = batteryType

        val batteryVoltage = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        binding.voltage.text = "$batteryVoltage mV"

        val batteryCycle = batteryStatus?.getIntExtra(android.os.BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
        binding.cycle.text = "$batteryCycle"

    }

    private fun getBatteryCapacityFromFile(): Int {
        return try {
            // Thử đọc từ các file system khác nhau
            val files = listOf(
                "/sys/class/power_supply/battery/charge_full_design",
                "/sys/class/power_supply/battery/charge_full",
                "/sys/class/power_supply/battery/capacity"
            )

            for (filePath in files) {
                try {
                    val file = java.io.File(filePath)
                    if (file.exists()) {
                        val content = file.readText().trim()
                        val capacity = content.toInt()
                        if (capacity > 0) {
                            return capacity
                        }
                    }
                } catch (e: Exception) {
                    continue
                }
            }

            // Nếu không đọc được, trả về giá trị mặc định
            4000 // Giá trị mặc định cho hầu hết smartphone
        } catch (e: Exception) {
            4000 // Giá trị mặc định
        }
    }

    private fun statusCharging(status: Int) {
        when (status) {
            android.os.BatteryManager.BATTERY_STATUS_CHARGING -> {
                binding.icStateCharging.isSelected = true
                binding.stateCharging.text = "Charging"
            }
            android.os.BatteryManager.BATTERY_STATUS_DISCHARGING -> {
                binding.icStateCharging.isSelected = false
                binding.stateCharging.text = "Discharging"
            }
            android.os.BatteryManager.BATTERY_STATUS_FULL -> {

            }
            android.os.BatteryManager.BATTERY_STATUS_NOT_CHARGING -> {

            }
            else -> {

            }
        }
    }

}