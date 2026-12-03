package com.quick.classicbluetooth.adapter

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.quick.classicbluetooth.databinding.ItemBoundDeviceBinding
import com.quick.classicbluetooth.utils.BlueUtil
import kotlin.collections.mutableListOf

class HeadSetAdapter: RecyclerView.Adapter<HeadSetAdapter.Myholder>() {
    private lateinit var bluetoothDevice: BluetoothDevice


    @JvmField
    var dataList = mutableListOf<HfpInfo>()

    fun setDataList(data: MutableList<HfpInfo>){
        this.dataList = data
        notifyDataSetChanged()
    }
    override fun onCreateViewHolder(
        p0: ViewGroup,
        p1: Int
    ): Myholder {
        val binding = ItemBoundDeviceBinding.inflate(LayoutInflater.from(p0.context), p0, false)
        return Myholder(binding)
    }

    @SuppressLint("MissingPermission")
    override fun onBindViewHolder(
        p0: Myholder,
        p1: Int
    ) {
        val hfpInfo = dataList[p1]
        p0.binding.apply {
            tvName.text = "设备名称：${hfpInfo.name}"
            tvMac.text = "设备mac地址：${hfpInfo.mac}"
        }
        p0.binding.root.setOnClickListener {
            if (BlueUtil.hasBluetoothConnectPermission(it.context)){
                //因为此时我的耳机不支持语言识别
//                BlueUtil.bluetoothHeadset?.startVoiceRecognition(bluetoothDevice)
            }

        }

    }

    override fun getItemCount(): Int {
        return dataList.size
    }

    fun setDevice(device: BluetoothDevice) {
        this.bluetoothDevice = device
    }


    class Myholder(val binding: ItemBoundDeviceBinding): RecyclerView.ViewHolder(binding.root)

    data class HfpInfo(
        val name: String,
        val mac: String
    )
}