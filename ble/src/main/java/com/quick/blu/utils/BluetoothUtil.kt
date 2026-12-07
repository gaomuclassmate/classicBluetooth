package com.quick.blu.utils

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.content.Context
import android.content.Intent
import android.os.Handler
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat.startActivityForResult

object BluetoothUtil {


     var bluetoothAdapter: BluetoothAdapter? = null
    private lateinit var appContext: Context

    var bluetoothGatt: BluetoothGatt? = null

    val REQUEST_ENABLE_BT = 100

    fun init(context: Context){
        appContext = context.applicationContext
        isSupportBlue(appContext)
    }


    fun isSupportBlue(context: Context): Boolean {
        val bluetoothManager: BluetoothManager =
            context.getSystemService(BluetoothManager::class.java)
        bluetoothAdapter = bluetoothManager.adapter
        return bluetoothAdapter != null
    }

    fun isEnabledBlue(): Boolean{
        return bluetoothAdapter?.isEnabled == true
    }




    fun enableBlue(activity: AppCompatActivity){
        if (bluetoothAdapter?.isEnabled == false) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            startActivityForResult(activity, enableBtIntent,REQUEST_ENABLE_BT,null)
        }
    }

    private val bluetoothLeScanner by lazy { bluetoothAdapter?.bluetoothLeScanner }
    private var scanning = false
    private val handler = Handler()

    // Stops scanning after 10 seconds.
    private val SCAN_PERIOD: Long = 20000

    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    fun scanLeDevice(leScanCallback: ScanCallback) {
        if (!scanning) { // Stops scanning after a predefined scan period.
            handler.postDelayed({
                scanning = false
                bluetoothLeScanner?.stopScan(leScanCallback)
            }, SCAN_PERIOD)
            scanning = true
            bluetoothLeScanner?.startScan(leScanCallback)
        } else {
            scanning = false
            bluetoothLeScanner?.stopScan(leScanCallback)
        }
    }






}