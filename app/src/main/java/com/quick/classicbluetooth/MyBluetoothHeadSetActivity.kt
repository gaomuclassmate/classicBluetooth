package com.quick.classicbluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.quick.classicbluetooth.adapter.HeadSetAdapter
import com.quick.classicbluetooth.databinding.ActivityBlueHeadsetBinding
import com.quick.classicbluetooth.utils.BlueUtil

class MyBluetoothHeadSetActivity: AppCompatActivity() {


    private lateinit var adapter: HeadSetAdapter
    private lateinit var binding: ActivityBlueHeadsetBinding

    private var headSetList = mutableListOf<HeadSetAdapter.HfpInfo>()
    private val receiver = object : BroadcastReceiver(){
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
           if (intent?.action == BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED){
               val newState = intent.getIntExtra(BluetoothHeadset.EXTRA_STATE, -1)
               val prevState = intent.getIntExtra(BluetoothHeadset.EXTRA_PREVIOUS_STATE, -1)
               if (!BlueUtil.hasBluetoothConnectPermission(context!!)){
                   Log.d("ly", "onReceive: connect权限不够")
                   return
               }
               val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
               Log.d("ly", "HFP状态变更：prev=$prevState , new=$newState , dev=${device?.name}")
               refreshHfpDeviceList()

           }
        }

    }


    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private fun refreshHfpDeviceList() {
        val bluetoothDevices = BlueUtil.bluetoothHeadset?.connectedDevices ?: emptyList()
        transdataUpdateUi(bluetoothDevices)

    }

    @SuppressLint("MissingPermission")
    private fun transdataUpdateUi(bluetoothDevices: List<BluetoothDevice>) {
        if (!BlueUtil.hasBluetoothConnectPermission(this)){
            Log.d("ly", "updateHfpList:缺少BLUETOOTH_CONNECT权限 ")
            return
        }
        headSetList = bluetoothDevices.map { device: BluetoothDevice ->
            HeadSetAdapter.HfpInfo(
                name = device.name,
                mac = device.address
            )
        }.toMutableList()
        for (dev in headSetList){
            Log.d("ly", "headSetList：${dev.name} ${dev.mac}")
        }
        if (headSetList.isEmpty()){
            binding.tvHfp.visibility = View.VISIBLE
            return
        }
        adapter.setDataList(headSetList)
        binding.tvHfp.visibility = View.GONE
        binding.rvHfp.visibility = View.VISIBLE

    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBlueHeadsetBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initView()
        initAction()
        initListener()

    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.hfp_headset,menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when(item.itemId){
            R.id.bind_proxy ->{
                //绑定hfp服务代理
                val establishHead = BlueUtil.establishHead(this)
                Log.d("ly", "establishHead: ${establishHead}")

            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun initListener() {

    }

    private fun initAction() {
        val filter = IntentFilter(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
        registerReceiver(receiver,filter)
    }

    @SuppressLint("MissingPermission")
    private fun initView() {
        adapter = HeadSetAdapter()
        binding.rvHfp.adapter = adapter
        binding.rvHfp.layoutManager = LinearLayoutManager(this, RecyclerView.VERTICAL,false)
        BlueUtil.setHfpDevicesListener { devices ->
            runOnUiThread {
                transdataUpdateUi(devices)
            }
        }

    }



    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(receiver)
        BlueUtil.closeHead()
    }

}