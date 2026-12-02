package com.quick.classicbluetooth

import android.Manifest
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.quick.classicbluetooth.utils.BlueUtil.bluetoothAdapter
import com.quick.classicbluetooth.utils.BlueUtil.toastShow
import java.io.IOException
import java.util.UUID

/**
 * 服务端使用的线程
 * 供客户端来连接使用
 */
class AcceptThread : Thread() {
    val MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private var mmServerSocket: BluetoothServerSocket? = null

    // 单独一个函数，在【权限+蓝牙都就绪之后】再调用
    @RequiresApi(Build.VERSION_CODES.S)
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun startRfcommServer(context: Context) {
        if (mmServerSocket != null) return
        if (bluetoothAdapter?.isEnabled != true) return
        try {
            mmServerSocket =
                bluetoothAdapter?.listenUsingInsecureRfcommWithServiceRecord("SDP服务", MY_UUID)
        } catch (e: IOException) {
            e.printStackTrace()
            toastShow(context, "创建服务端Socket失败")
        }
    }

    override fun run() {
        // Keep listening until exception occurs or a socket is returned.
        var shouldLoop = true
        while (shouldLoop) {
            val socket: BluetoothSocket? = try {
                mmServerSocket?.accept()
            } catch (e: IOException) {
                Log.e("ly", "Socket's accept() method failed", e)
                shouldLoop = false
                null
            }
            socket?.also {
                manageMyConnectedSocket(it)
                mmServerSocket?.close()
                shouldLoop = false
            }
        }
    }


    //启动用于传输数据的线程
    private fun manageMyConnectedSocket(bluetoothsocket: BluetoothSocket) {
        val outputStream = bluetoothsocket.outputStream
        val inputStream = bluetoothsocket.inputStream


    }

    // Closes the connect socket and causes the thread to finish.
    fun cancel() {
        try {
            mmServerSocket?.close()
        } catch (e: IOException) {
            Log.e("ly", "Could not close the connect socket", e)
        }
    }

}