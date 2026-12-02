package com.quick.classicbluetooth.utils

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import com.quick.classicbluetooth.adapter.HeadSetAdapter
import com.quick.classicbluetooth.databinding.ActivityBlueHeadsetBinding

object BlueUtil {


    private lateinit var appContext: Context


    fun init(context: Context){
        appContext = context.applicationContext
        isSupportBlue(appContext)
    }


    private var toast: Toast? = null

    var bluetoothAdapter: BluetoothAdapter? = null
    //蓝牙耳机,这个代理对象可以操作耳机的通话能力
    var bluetoothHeadset: BluetoothHeadset? = null

    //此监听器会在 BluetoothProfile 客户端连接到服务或与服务断开连接时通知客户端。
    private val profileListener = object : BluetoothProfile.ServiceListener {

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile == BluetoothProfile.HEADSET) {
                bluetoothHeadset = proxy as BluetoothHeadset
                val bluetoothDevices = bluetoothHeadset?.connectedDevices ?: emptyList()
                for (dev in bluetoothDevices){
                    Log.d("ly", "HFP已连接耳机：${dev.name} ${dev.address}")
                }
                hfpDevicesListener?.invoke(bluetoothDevices)

                Log.d("ly", "HEADSET 代理绑定成功，可以操作耳机通话功能")
            }
        }



        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HEADSET) {
                bluetoothHeadset = null
                Log.d("ly", "HEADSET 代理断开")
            }
        }
    }

    private var hfpDevicesListener: ((List<BluetoothDevice>) -> Unit)? = null

    fun setHfpDevicesListener(listener: ((List<BluetoothDevice>) -> Unit)?) {
        hfpDevicesListener = listener
    }

    fun isSupportBlue(context: Context): Boolean {
        val bluetoothManager: BluetoothManager =
            context.getSystemService(BluetoothManager::class.java)
        bluetoothAdapter = bluetoothManager.adapter
        return bluetoothAdapter != null
    }


    fun isEnable(): Boolean{
        return bluetoothAdapter?.isEnabled == true
    }


    fun enableBlue(context: Context, launcher: ActivityResultLauncher<Intent>) {
        val supportBlue = isSupportBlue(context)
        if (!supportBlue) {
            toastShow(context, "设备不支持")
            return
        }
        if (bluetoothAdapter?.isEnabled == true) {
            toastShow(context, "设备已经打开了")
            return
        }
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
        launcher.launch(intent)

    }


    fun close(context: Context) {
        val supportBlue = isSupportBlue(context)
        if (supportBlue && bluetoothAdapter?.isEnabled == true) {
            val intent = Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
            context.startActivity(intent)
            return
        }else {
            toastShow(context,"已经关闭了")
        }

    }


    //查询已经配对过的设备
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun getBoundedDevices(): Set<BluetoothDevice>? {
        val pairedDevices: Set<BluetoothDevice>? = bluetoothAdapter?.bondedDevices
        pairedDevices?.forEach { device ->
            val deviceName = device.name
            val deviceHardwareAddress = device.address // MAC address
        }
        return pairedDevices
    }

    //查找蓝牙不常用设备的数据
    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    fun startDiscovery(context: Context) : Boolean{
        isSupportBlue(context)
        return bluetoothAdapter?.startDiscovery() == true
    }


    //与远端代理对象进行连接,这里返回true至少系统同意代理的回调了
    fun establishHead(context: Context): Boolean{
        if (!hasBluetoothConnectPermission(context)){
            Log.e("ly", "没有 BLUETOOTH_CONNECT 权限，不能获取HEADSET代理")
            return false
        }
        return bluetoothAdapter?.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET)?:false
    }

    fun closeHead(){
        bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HEADSET, bluetoothHeadset)

    }







    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // 31以下不需要这个权限，直接返回true
            true
        }
    }

    fun toastShow(context: Context, text: String) {
        if (toast == null) {
            toast = Toast.makeText(context, text, Toast.LENGTH_SHORT)
        }
        toast?.setText(text)
        toast?.show()
    }




}