package com.quick.classicbluetooth.adapter

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.quick.classicbluetooth.databinding.ItemBoundDeviceBinding

class BoundDeviceAdapter: RecyclerView.Adapter<BoundDeviceAdapter.Myholder>() {

    var list = mutableListOf<BluetoothDevice>()

    fun setDataList(list: Set<BluetoothDevice>){
        this.list = list.toMutableList()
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
        holder: Myholder,
        position: Int
    ) {
        val item = list[position]
        holder.item.apply {
            tvName.text = "设备名称：${item.name}"
            tvMac.text = "设备mac地址：${item.address}"
        }
        holder.item.root.setOnClickListener {
            itemClickListener?.itemCLick(item)
        }
    }

    override fun getItemCount(): Int {
        return list.size
    }

    class Myholder(var item: ItemBoundDeviceBinding): RecyclerView.ViewHolder(item.root) {

    }

    interface ItemClickListener{
        fun itemCLick(device: BluetoothDevice)
    }
     var itemClickListener: ItemClickListener? = null

    fun setItemCLickListener(itemClickListener: ItemClickListener){
        this.itemClickListener = itemClickListener
    }
}