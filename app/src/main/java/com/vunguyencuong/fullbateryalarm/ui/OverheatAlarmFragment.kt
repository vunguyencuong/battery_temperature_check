package com.vunguyencuong.fullbateryalarm.ui

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.vunguyencuong.fullbateryalarm.databinding.FragmentOverheatAlarmBinding


class OverheatAlarmFragment : Fragment() {

    private lateinit var binding: FragmentOverheatAlarmBinding

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        binding = FragmentOverheatAlarmBinding.inflate(inflater, container, false)
        return binding.root
    }


}