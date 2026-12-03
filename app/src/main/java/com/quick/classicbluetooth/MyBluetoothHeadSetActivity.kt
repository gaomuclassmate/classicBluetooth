package com.quick.classicbluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.quick.classicbluetooth.adapter.HeadSetAdapter
import com.quick.classicbluetooth.databinding.ActivityBlueHeadsetBinding
import com.quick.classicbluetooth.utils.BlueUtil

class MyBluetoothHeadSetActivity: AppCompatActivity() {

    //这里好像设定了只有一个
    private lateinit var bluetoothDevice: List<BluetoothDevice>
    private lateinit var adapter: HeadSetAdapter
    private lateinit var binding: ActivityBlueHeadsetBinding

    private var headSetList = mutableListOf<HeadSetAdapter.HfpInfo>()
    private val connectReceiver = object : BroadcastReceiver(){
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

    private val audioReceiver = object : BroadcastReceiver(){
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED){
                val newState = intent.getIntExtra(BluetoothHeadset.EXTRA_STATE,-1)
                val prevState = intent.getIntExtra(BluetoothHeadset.EXTRA_PREVIOUS_STATE,-1)
                if (!BlueUtil.hasBluetoothConnectPermission(context!!)){
                    Log.d("ly", "onReceive: connect权限不够")
                    return
                }
                val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                Log.d("ly", "HFP配置文件音频连接状态变化：prev=$prevState , new=$newState , dev=${device?.name}")
            }
        }

    }

    private val eventReceiver = object : BroadcastReceiver(){
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT){
                val eventCmd = intent.getStringExtra(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD)
                val cmdType = intent.getIntExtra(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD_TYPE,-1)
                val eventArgs = intent.getStringArrayExtra(BluetoothHeadset.EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_ARGS)
                val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                Log.d("ly", "发布供应商特定事件的意图：eventCmd=$eventCmd , new=$cmdType ,eventArgs=${eventArgs}, dev=${device?.name}")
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
            //打电话状态
            Log.d("ly", "SCO音频是否连接：${BlueUtil.bluetoothHeadset?.isAudioConnected(bluetoothDevices[0])}")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
                Log.d("ly", "是否支持某种形式的降噪功能。：${BlueUtil.bluetoothHeadset?.isNoiseReductionSupported(bluetoothDevices[0])}")
            }
            Log.d("ly", "是否支持语音识别。：${BlueUtil.bluetoothHeadset?.isAudioConnected(bluetoothDevices[0])}")
        }
        if (headSetList.isEmpty()){
            binding.tvHfp.visibility = View.VISIBLE
            return
        }
        adapter.setDataList(headSetList)
        adapter.setDevice(bluetoothDevices[0])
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
        val audioReceiverFilter = IntentFilter(BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED)
        val eventReceiverFilter = IntentFilter(BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT)
        registerReceiver(connectReceiver,filter)
        registerReceiver(audioReceiver,audioReceiverFilter)
        registerReceiver(eventReceiver,eventReceiverFilter)

    }

    @SuppressLint("MissingPermission")
    private fun initView() {
        adapter = HeadSetAdapter()
        binding.rvHfp.adapter = adapter
        binding.rvHfp.layoutManager = LinearLayoutManager(this, RecyclerView.VERTICAL,false)
        BlueUtil.setHfpDevicesListener { devices ->
            this.bluetoothDevice = devices
            runOnUiThread {
                transdataUpdateUi(devices)
            }
        }

    }



    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(connectReceiver)
        unregisterReceiver(audioReceiver)
        unregisterReceiver(eventReceiver)
        BlueUtil.closeHead()
    }

}