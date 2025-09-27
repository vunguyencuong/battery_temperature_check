package com.vunguyencuong.fullbateryalarm.ui

import android.content.Intent
import android.os.BatteryManager
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import com.vunguyencuong.fullbateryalarm.databinding.FragmentHomeBinding
import com.vunguyencuong.fullbateryalarm.services.ChatHeadService
import com.vunguyencuong.fullbateryalarm.utils.Constant
import com.vunguyencuong.fullbateryalarm.utils.SpManager
import com.vunguyencuong.fullbateryalarm.utils.permission.PermissionHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private lateinit var binding: FragmentHomeBinding
    @Inject lateinit var spManager: SpManager
    private lateinit var permissionHelper: PermissionHelper
    private var isHandlingPermission = false
    private var pendingSwitchKey: String? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissionHelper = PermissionHelper(requireContext())
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        getBatteryTemperature()
        setupButtons()
    }


    private fun setupButtons(){
        binding.layoutInformation.setOnClickListener {
        }

        binding.layoutCharging.setOnClickListener {

        }

        binding.layoutAlerts.setOnClickListener {

        }

        binding.layoutFloatingWidget.setOnClickListener {
            if(isHandlingPermission) return@setOnClickListener
            // Cải thiện: Kiểm tra quyền trước khi toggle
            if (!permissionHelper.hasOverlayPermission()) {
                // Hiển thị dialog giải thích trước khi yêu cầu quyền
                showOverlayPermissionDialog()
                return@setOnClickListener
            }
            it.isSelected = !it.isSelected
            if(it.isSelected){
                binding.icSwitch.isSelected = true
                pendingSwitchKey = Constant.KEY_FLOATING_WIDGET
                spManager.putBoolean(Constant.KEY_FLOATING_WIDGET, it.isSelected)
                startChatHead()
            } else{
                binding.icSwitch.isSelected = false
                spManager.putBoolean(Constant.KEY_FLOATING_WIDGET, it.isSelected)
                stopChatHead()
            }
        }
    }

    // Thêm hàm hiển thị dialog giải thích
    private fun showOverlayPermissionDialog() {
        // Hiển thị dialog giải thích tại sao cần quyền này
        // Sau đó gọi requestOverlayPermission
        permissionHelper.requestOverlayPermission(requireActivity())
    }

    // Thêm hàm dừng service
    private fun stopChatHead() {
        try {
            val intent = Intent(requireContext(), ChatHeadService::class.java)
            requireContext().stopService(intent)
        } catch (e: Exception) {
            // Handle exception
        }
    }

    private fun startChatHead(){
        ContextCompat.startForegroundService(
            requireContext(),
            Intent(requireContext(), ChatHeadService::class.java)
        )
    }

    override fun onResume() {
        super.onResume()
        // Cải thiện: Cập nhật UI dựa trên trạng thái thực tế
        val isFloatingWidgetEnabled = spManager.getBoolean(Constant.KEY_FLOATING_WIDGET, false)
        val hasPermission = permissionHelper.hasOverlayPermission()

        binding.layoutFloatingWidget.isSelected = isFloatingWidgetEnabled && hasPermission
        binding.icSwitch.isSelected = isFloatingWidgetEnabled && hasPermission

        // Kiểm tra nếu có quyền và setting được bật nhưng service chưa chạy
        if (hasPermission && isFloatingWidgetEnabled) {
            startChatHead()
        }
    }

    private fun getBatteryTemperature(){
        val batteryStatus = requireContext().registerReceiver(null,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))

        val temperature = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1

        if (temperature != -1) {
            // Nhiệt độ trả về có đơn vị 0.1°C, chia cho 10 để chuyển sang °C
            val temperatureInCelsius = temperature / 10.0

            binding.temperatureValue.text = "${temperatureInCelsius.toInt()} °C"

            if(temperatureInCelsius > 40){
                binding.imageStatusTemperature.isSelected = false
                binding.textStatusTemperature.text = "High"
            } else{
                binding.imageStatusTemperature.isSelected = true
                binding.textStatusTemperature.text = "Normal"
            }
        } else {
            // Nếu không lấy được nhiệt độ, hiển thị thông báo
            binding.temperatureValue.text = "N/A"
            binding.textStatusTemperature.text = "Unknown"
        }
    }

}