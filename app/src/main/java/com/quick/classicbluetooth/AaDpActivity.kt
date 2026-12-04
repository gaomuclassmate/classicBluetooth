package com.quick.classicbluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothCodecConfig
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import com.quick.classicbluetooth.databinding.ActivityA2dpBinding
import com.quick.classicbluetooth.utils.BlueUtil

class AaDpActivity : AppCompatActivity() {

    private var a2dpDevice: BluetoothDevice? = null
    private lateinit var binding: ActivityA2dpBinding



    private var bluetoothA2dp: BluetoothA2dp? = null

    private val connectStateReceiver = object : BroadcastReceiver() {

        @SuppressLint("MissingPermission")
        override fun onReceive(p0: Context, intent: Intent) {
            if (intent.action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) {
                Log.d("ly", "ACTION_CONNECTION_STATE_CHANGED: ")
                //连接状态更改，更新当前蓝牙设备
                if (!BlueUtil.hasBluetoothConnectPermission(p0)){
                    return
                }
                val devices = bluetoothA2dp?.connectedDevices.orEmpty()
                a2dpDevice = devices.firstOrNull()
                if (a2dpDevice == null) {
                    binding.currentDevice.text = "当前连接设备名称：无"
                    binding.currentState.text = "当前连接设备状态：未连接"
                    binding.isplay.text = "当前是否在播放音乐：false"
                    return
                }
                val state = bluetoothA2dp?.getConnectionState(a2dpDevice)
                binding.currentDevice.text = "当前连接设备名称：${a2dpDevice?.name}"
                binding.currentState.text = "当前连接设备状态：${if (state == 2)"已连接" else "未连接"} "

            }
        }
    }

    private val playStateReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(p0: Context, intent: Intent) {
            if (intent.action == BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED) {
                //播放状态变化的广播
                if (!BlueUtil.hasBluetoothConnectPermission(p0) || a2dpDevice == null){
                    return
                }
                val playing = bluetoothA2dp?.isA2dpPlaying(a2dpDevice)
                var now = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                var prev = intent.getIntExtra(BluetoothProfile.EXTRA_PREVIOUS_STATE, -1)
                binding.isplay.text = "当前是否在播放音乐：${playing}"
                Log.d("ly", "ACTION_PLAYING_STATE_CHANGED:${playing} ")
                Log.d("ly", "now:${now},prev:${prev} ")   //STATE_NOT_PLAYING:11 没有播放   ，STATE_PLAYING：10  在播放
            }
        }
    }

    private val listener = object : BluetoothProfile.ServiceListener {

        @SuppressLint("MissingPermission")
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.A2DP) {
                bluetoothA2dp = proxy as BluetoothA2dp
//                val status = bluetoothA2dp?.supportedCodecTypes  获取蓝牙编解码器配置需要安卓15及以上




                if (!BlueUtil.hasBluetoothConnectPermission(this@AaDpActivity)){
                    Log.d("ly", "权限不够 ")
                    return
                }
                val devices = bluetoothA2dp?.connectedDevices
                if (devices.isNullOrEmpty()) {
                    Log.d("ly", "连接设备为空或者null ")
                    binding.currentDevice.text = "连接设备为空或者null"
                    return
                }else {
                    a2dpDevice = devices[0]
                    val state = bluetoothA2dp?.getConnectionState(a2dpDevice)
                    binding.currentDevice.text = "当前连接设备名称：${a2dpDevice?.name}"
                    binding.currentState.text = "当前连接设备状态：${if (state == 2)"已连接" else "未连接"} "
                }

                Log.d("ly", "A2dp 代理绑定成功，可以操作耳机流媒体")
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) {
                bluetoothA2dp = null
                Log.d("ly", "A2dp 代理关闭")
            }
        }

    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityA2dpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initAction()
        initView()

        initListener()

    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.aadp, menu)
        return super.onCreateOptionsMenu(menu)
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.remote_device -> {
                //获取远程设备的类
                val btClass = a2dpDevice?.bluetoothClass ?: return true
                val major = btClass.majorDeviceClass
                val fullDeviceClass = btClass.deviceClass
                Log.d("ly", "major=$major device=$fullDeviceClass")
                Log.d("ly", "isAudioService=${btClass.hasService(BluetoothClass.Service.AUDIO)}")
                Log.d("ly", "isTelephony=${btClass.hasService(BluetoothClass.Service.TELEPHONY)}")
                Log.d("ly", "toString: ${btClass}")
                when(major){
                    BluetoothClass.Device.Major.AUDIO_VIDEO -> Log.d("ly", "音频视频大类")
                    BluetoothClass.Device.Major.PHONE -> Log.d("ly", "手机大类")
                    BluetoothClass.Device.Major.COMPUTER -> Log.d("ly", "电脑大类")
                }
            }
            R.id.getCodecConfig ->{



            }

        }
        return super.onOptionsItemSelected(item)
    }

    private fun initListener() {
        val connectFilter = IntentFilter(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
        val playFilter = IntentFilter(BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED)
        registerReceiver(connectStateReceiver, connectFilter)
        registerReceiver(playStateReceiver, playFilter)

    }

    private fun initAction() {
        connectAadp()

    }

    @SuppressLint("MissingPermission")
    private fun initView() {
        a2dpDevice?.let {
            binding.currentDevice.text = "当前设备：${it.name}"
            val state = bluetoothA2dp?.getConnectionState(a2dpDevice)
            binding.currentState.text = "当前连接设备状态：${if (state == 2)"已连接" else "未连接"} "
            val playing = bluetoothA2dp?.isA2dpPlaying(a2dpDevice)
            binding.isplay.text = "当前是否在播放音乐：${playing}"
        }


    }


    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(connectStateReceiver)
        unregisterReceiver(playStateReceiver)
        bluetoothA2dp?.finalize()

    }


    @SuppressLint("MissingPermission")
    fun connectAadp(): Boolean {

        val result =
            BlueUtil.bluetoothAdapter?.getProfileProxy(this, listener, BluetoothProfile.A2DP)
                ?: false
        if (!BlueUtil.hasBluetoothConnectPermission(this)){
            Log.d("ly", "权限不够 ")
            return false
        }

        return result
    }

}