package com.vunguyencuong.fullbateryalarm.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.vunguyencuong.fullbateryalarm.R
import com.vunguyencuong.fullbateryalarm.databinding.FragmentAlertBinding


class AlertFragment : Fragment() {

    private lateinit var binding: FragmentAlertBinding
    private var temperatureThreshold = 40 // Giá trị mặc định 40°C
    private var isTemperatureAlertEnabled = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAlertBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupTemperatureAlert()
        setupSeekBar()
        startTemperatureMonitoring()
    }

    private fun setupTemperatureAlert() {
        binding.btnSwitchTemperatureAlert.setOnClickListener {
            isTemperatureAlertEnabled = !isTemperatureAlertEnabled
            updateSwitchUI()

            if (isTemperatureAlertEnabled) {
                Toast.makeText(context, "Cảnh báo nhiệt độ đã được bật", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Cảnh báo nhiệt độ đã được tắt", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSeekBar() {
        binding.seekbarTemperatureAlert.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                // Chuyển đổi progress (0-100) thành nhiệt độ (30-60°C)
                temperatureThreshold = 30 + (progress * 30 / 100)
                binding.ringAlarmAt.text = "$temperatureThreshold°C"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                Toast.makeText(context, "Ngưỡng nhiệt độ: $temperatureThreshold°C", Toast.LENGTH_SHORT).show()
            }
        })

        // Thiết lập giá trị mặc định (40°C = progress 33)
        binding.seekbarTemperatureAlert.progress = 33
        binding.ringAlarmAt.text = "$temperatureThreshold°C"
    }

    private fun updateSwitchUI() {
        if (isTemperatureAlertEnabled) {
            binding.btnSwitchTemperatureAlert.setImageResource(R.drawable.ic_switch_true)
        } else {
            binding.btnSwitchTemperatureAlert.setImageResource(R.drawable.ic_switch_false)
        }
    }

    private fun startTemperatureMonitoring() {
        // Tạo một thread để theo dõi nhiệt độ liên tục
        Thread {
            while (true) {
                if (isTemperatureAlertEnabled) {
                    val currentTemperature = getCurrentBatteryTemperature()
                    if (currentTemperature >= temperatureThreshold) {
                        showTemperatureAlert(currentTemperature)
                    }
                }
                Thread.sleep(5000) // Kiểm tra mỗi 5 giây
            }
        }.start()
    }


    private fun getCurrentBatteryTemperature(): Double {
        val batteryStatus = requireContext().registerReceiver(null,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))

        val temperature = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1

        return if (temperature != -1) {
            temperature / 10.0
        } else {
            0.0
        }
    }

    private fun  showTemperatureAlert(currentTemperature: Double) {
        requireActivity().runOnUiThread {
            // Hiển thị notification
            showNotification(currentTemperature)

            // Hiển thị Toast
            Toast.makeText(
                context,
                "⚠️ Cảnh báo: Nhiệt độ pin đã đạt ${currentTemperature.toInt()}°C (Ngưỡng: ${temperatureThreshold}°C)",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun showNotification(currentTemperature: Double) {
        val notificationManager = requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Tạo notification channel cho Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "temperature_alert",
                "Cảnh báo nhiệt độ pin",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(requireContext(), "temperature_alert")
            .setContentTitle("⚠️ Cảnh báo nhiệt độ pin")
            .setContentText("Nhiệt độ pin: ${currentTemperature.toInt()}°C (Ngưỡng: ${temperatureThreshold}°C)")
            .setSmallIcon(R.drawable.ic_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1, notification)
    }




}