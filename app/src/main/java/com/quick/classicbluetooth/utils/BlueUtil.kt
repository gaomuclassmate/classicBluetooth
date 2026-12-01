package com.quick.classicbluetooth.utils

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission

object BlueUtil {

    private var toast: Toast? = null

    var bluetoothAdapter: BluetoothAdapter? = null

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



    fun toastShow(context: Context, text: String) {
        if (toast == null) {
            toast = Toast.makeText(context, text, Toast.LENGTH_SHORT)
        }
        toast?.setText(text)
        toast?.show()
    }




}