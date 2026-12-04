package com.quick.classicbluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.Window
import androidx.annotation.RequiresPermission
import com.quick.classicbluetooth.utils.BlueUtil
import com.quick.classicbluetooth.utils.BlueUtil.bluetoothAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.charset.Charset
import java.util.UUID

class ConnectThread(val device: BluetoothDevice, var context: Context, val view: View): Thread() {

    companion object {
        // 电脑串口工具默认通常使用 GBK；接收端若设置为 UTF-8，这里同步改成 Charsets.UTF_8。
        private val MESSAGE_CHARSET: Charset = Charset.forName("GBK")

        @Volatile
         var connectedThread: ConnectThread? = null

        @Volatile
        private var messageListener: ((String) -> Unit)? = null

        /**
         * 收到的远端消息会通过该回调交给 MessageTransActivity。
         * 回调运行在主线程，可以直接更新界面。
         */
        fun setMessageListener(listener: ((String) -> Unit)?) {
            messageListener = listener
        }

        /**
         * 从 MessageTransActivity 调用，向当前已连接的设备发送消息。
         * 返回 false 表示连接已经断开，或者写入过程发生了异常。
         */
        fun sendMessage(text: String): Boolean {
            return connectedThread?.sendMsg(text) == true
        }
    }

    private var mySocket: BluetoothSocket? = null

    //电脑端/HC05标准SPP串口的uuid
    val MY_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var mmSocket: BluetoothSocket? = null
    @Volatile
    private var outputStream: OutputStream? = null
    private val writeLock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())

    init {
        try {
            @Suppress("DEPRECATION")
            mmSocket = device.createRfcommSocketToServiceRecord(MY_UUID)
        } catch (e: IOException) {
            Log.e("ly", "创建socket失败", e)
            mmSocket = null
        }
    }

    @SuppressLint("MissingPermission")
    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    override fun run() {
        // Cancel discovery because it otherwise slows down the connection.
        bluetoothAdapter?.cancelDiscovery()
        try {
            mmSocket?.let { socket ->
                // Connect to the remote device through the socket. This call blocks
                // until it succeeds or throws an exception.
                view.post {
                    startBond(device)
                }
                connectAndActivity(socket)


            }
        }catch (e: IOException){
            Log.d("ly", "connect失败，大概率UUID不对/没配对/电脑没开SPP串口", e)
        }

    }

    @SuppressLint("MissingPermission")
    fun connectAndActivity(socket: BluetoothSocket) {
        mySocket =  socket
        val intent = Intent(context, MessageTransActivity::class.java).apply {
            if (!BlueUtil.hasBluetoothConnectPermission(context))
            {
                return
            }
            putExtra(MessageTransActivity.DEVICEMAC, device.address)
            putExtra(MessageTransActivity.DEVICETYPE, device.type)

        }
        context.startActivity(intent)
        Log.d("ly", "连接电脑蓝牙成功")

    }


    private fun manageMyConnectedSocket(socket: BluetoothSocket) {
        try {
            outputStream = socket.outputStream
            connectedThread = this
            Log.d("ly", "蓝牙连接已准备好，可以收发消息")

            InputStreamReader(socket.inputStream, MESSAGE_CHARSET).use { reader ->
                val buffer = CharArray(1024)
                while (!isInterrupted) {
                    val count = reader.read(buffer)
                    if (count == -1) {
                        Log.d("ly", "远端已关闭蓝牙连接")
                        break
                    }
                    if (count > 0) {
                        val message = String(buffer, 0, count)
                        //主线程执行函数，获取到信息
                        mainHandler.post {
                            messageListener?.invoke(message)
                        }
                    }
                }
            }
        } catch (e: IOException) {
            Log.e("ly", "蓝牙数据读取失败", e)
        } finally {
            closeConnection(socket)
        }
    }

    private fun sendMsg(text: String): Boolean {
        val stream = outputStream ?: return false
        try {
            val bytes = text.toByteArray(MESSAGE_CHARSET)
            synchronized(writeLock) {
                stream.write(bytes)
                stream.flush() // 刷新缓冲区，保证立刻发出去
            }
            Log.d("ly", "消息发送完成，字符集=${MESSAGE_CHARSET.name()}，字节数=${bytes.size}")
            return true
        } catch (e: IOException) {
            Log.e("ly", "发送失败", e)
            connectedThread = null
            outputStream = null
            try {
                mmSocket?.close()
            } catch (closeException: IOException) {
                Log.e("ly", "发送失败后关闭连接失败", closeException)
            }
            return false
        }
    }

    // Closes the client socket and causes the thread to finish.
    fun cancel() {
        mmSocket?.let { closeConnection(it) }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun startBond(device: BluetoothDevice) {
        val state = device.bondState
        when (state) {
            BluetoothDevice.BOND_BONDED -> {

                BlueUtil.toastShow(context,"已经配对过了")
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        mySocket?.let {
                            it.connect()
                            // The connection attempt succeeded. Perform work associated with
                            // the connection in a separate thread.
                            manageMyConnectedSocket(it)
                        }
                    } catch (e: IOException) {
                        e.printStackTrace()
                    }
                }
                return
            }
            BluetoothDevice.BOND_BONDING -> {

                BlueUtil.toastShow(context,"正在配对中，不要重复发起")
                return
            }
            BluetoothDevice.BOND_NONE -> {
                // 发起配对
                val ok = device.createBond()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        mySocket?.connect()
                        mySocket?.let {
                            it.connect()
                            // The connection attempt succeeded. Perform work associated with
                            // the connection in a separate thread.
                            manageMyConnectedSocket(it)
                        }

                    } catch (e: IOException) {
                        e.printStackTrace()
                    }
                }
                BlueUtil.toastShow(context,"createBond 返回：$ok")
            }
        }
    }

    private fun closeConnection(socket: BluetoothSocket) {
        if (connectedThread === this) {
            connectedThread = null
            outputStream = null
        }
        try {
            socket.close()
        } catch (e: IOException) {
            Log.e("ly", "Could not close the client socket", e)
        }
    }
}
