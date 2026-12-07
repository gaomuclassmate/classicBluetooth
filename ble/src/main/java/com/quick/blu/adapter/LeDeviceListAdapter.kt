package com.quick.blu.adapter

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.quick.blu.databinding.ItemMainActivityBinding

class LeDeviceListAdapter: RecyclerView.Adapter<LeDeviceListAdapter.MyHolder>() {

    var dataList = mutableListOf<BluetoothDevice>()
    var bluetoothGattCallback:((BluetoothDevice) -> Unit)? = null

    fun setGattCallback(gattCallback:(BluetoothDevice) -> Unit){
        this.bluetoothGattCallback = gattCallback
    }

    fun addDevice(newData:BluetoothDevice){

        this.dataList.add(newData)
        notifyDataSetChanged()
    }

    fun clearDevice(){
        this.dataList.clear()
        notifyDataSetChanged()
    }



    override fun onCreateViewHolder(
        p0: ViewGroup,
        p1: Int
    ): MyHolder {
        val binding = ItemMainActivityBinding.inflate(LayoutInflater.from(p0.context),p0,false)
        return MyHolder(binding)
    }

    @SuppressLint("MissingPermission")
    override fun onBindViewHolder(
        p0: MyHolder,
        p1: Int
    ) {
        val item = dataList[p1]
        p0.binding.device.text = buildString {
            append("设备名称：")
            append(item.name ?: "未知设备")
            append("\n设备地址：")
            append(item.address)
        }
        p0.binding.root.setOnClickListener {
            //进行连接gatt
            bluetoothGattCallback?.invoke(item)
        }

    }



    override fun getItemCount(): Int {
        return dataList.size
    }


    class MyHolder(val binding: ItemMainActivityBinding): RecyclerView.ViewHolder(binding.root){


    }

}
