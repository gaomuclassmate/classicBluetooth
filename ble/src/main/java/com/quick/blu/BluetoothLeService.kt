package com.quick.blu

import android.Manifest
import android.annotation.SuppressLint
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothStatusCodes
import android.content.Intent
import android.os.Build
import android.os.Binder
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.annotation.RequiresPermission
import com.quick.blu.utils.BluetoothUtil

class BluetoothLeService: Service() {
    var bluetoothGatt: BluetoothGatt? = null
    private val binder = LocalBinder()

    private var bluetoothAdapter: BluetoothAdapter? = null

    override fun onBind(p0: Intent?): IBinder {
        //外部获得此service，然后可以和此service进行通信
        return binder
    }

    inner class LocalBinder: Binder() {
        fun getService(): BluetoothLeService {
            Log.d("ly", "getService: ")
            return this@BluetoothLeService
        }
    }


    fun initialize(): Boolean {
        bluetoothAdapter = BluetoothUtil.bluetoothAdapter
        if (bluetoothAdapter == null) {
            Log.e("ly", "Unable to obtain a BluetoothAdapter.")
            Toast.makeText(this,"Unable to obtain a BluetoothAdapter", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }


    @SuppressLint("MissingPermission")
    fun connect(address: String,bluetoothGattCallback: BluetoothGattCallback): Boolean {
        bluetoothAdapter?.let { adapter ->
            try {
                val device = adapter.getRemoteDevice(address)
                // connect to the GATT server on the device
                bluetoothGatt = device.connectGatt(this, false, bluetoothGattCallback)
                return true


            } catch (exception: IllegalArgumentException) {
                Log.w("ly", "Device not found with provided address.")
                return false
            }



        } ?: run {
            Log.w("ly", "BluetoothAdapter not initialized")
            return false
        }
    }


    fun getSupportedGattServices(): List<BluetoothGattService> {
        return bluetoothGatt?.services.orEmpty()
    }



    //这里是主动去读取设备的特征值，然后设备返回数据,比如连接时候先读一次
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun readCharacteristic(characteristic: BluetoothGattCharacteristic) : Boolean{
        return bluetoothGatt?.let { gatt ->
           return gatt.readCharacteristic(characteristic)
        } ?: run {
            Log.w("ly", "BluetoothGatt not initialized")
            false
        }

    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    @Suppress("DEPRECATION")
    fun writeCharacteristic(
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray
    ): Boolean {
        val gatt = bluetoothGatt ?: run {
            Log.w("ly", "BluetoothGatt not initialized")
            return false
        }

        val writeType = when {
            characteristic.properties and
                    BluetoothGattCharacteristic.PROPERTY_WRITE != 0 -> {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }

            characteristic.properties and
                    BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0 -> {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            }

            else -> {
                Log.w(
                    "ly",
                    "Characteristic does not support write: " +
                            "properties=${characteristic.properties}"
                )
                return false
            }
        }

        val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, value, writeType) ==
                    BluetoothStatusCodes.SUCCESS
        } else {
            characteristic.writeType = writeType
            characteristic.value = value
            gatt.writeCharacteristic(characteristic)
        }

        Log.d(
            "ly",
            "writeCharacteristic uuid=${characteristic.uuid}, " +
                    "size=${value.size}, writeType=$writeType, started=$started"
        )
        return started
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private fun close() {
        bluetoothGatt?.let { gatt ->
            gatt.close()
            bluetoothGatt = null
        }
    }
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override fun onUnbind(intent: Intent?): Boolean {
        close()
        return super.onUnbind(intent)
    }

    companion object {
        val ACTION_DATA_AVAILABLE: String = "ACTION_DATA_AVAILABLE"
    }

}
