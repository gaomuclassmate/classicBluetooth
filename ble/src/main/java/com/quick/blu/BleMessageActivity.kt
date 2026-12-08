package com.quick.blu

import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import androidx.annotation.RequiresPermission
import com.quick.blu.databinding.ActivityBleMessageBinding
import java.nio.charset.Charset
import java.util.UUID

class BleMessageActivity: BaseActivity<ActivityBleMessageBinding>() {
    private var devCharacteristic: BluetoothGattCharacteristic? = null
    var leService: BluetoothLeService? = null
    private var bound = false
    private var receiverRegistered = false

    //通用访问服务
    private val gapServiceUuid =
        UUID.fromString("00001800-0000-1000-8000-00805f9b34fb")

    //设备信息服务
    private val devInfoServiceUuid =
        UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")

    private val devBatteryServiceUuid =
        UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")




    //设备名称特征
    private val deviceNameCharUuid =
        UUID.fromString("00002a00-0000-1000-8000-00805f9b34fb")

    //设备型号特征
    private val deviceModelCharUuid =
        UUID.fromString("00002a24-0000-1000-8000-00805f9b34fb")

    //设备外观特征
    private val deviceAppearanceCharUuid =
        UUID.fromString("00002a01-0000-1000-8000-00805f9b34fb")

    //设备电量特征
    private val deviceBatteryCharUuid =
        UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    private val uartServiceUuid =
        UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")

    private val uartWriteCharUuid =
        UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")

    // If the Bluetooth module uses GBK, replace this with Charset.forName("GB18030").
    private val sendCharset: Charset = Charsets.UTF_8
//    private val sendCharset: Charset =Charset.forName("GB18030")

    private val conn: ServiceConnection = object : ServiceConnection{
        override fun onServiceConnected(
            p0: ComponentName?,
            service: IBinder?
        ) {

            leService = (service as BluetoothLeService.LocalBinder).getService()
            val services = leService?.getSupportedGattServices().orEmpty()
            if (services.isNotEmpty()) {
                displayGattServices(services)
            }

        }

        override fun onServiceDisconnected(p0: ComponentName?) {
            leService = null
        }

    }
    private var connected: Boolean = false
    companion object {
        const val DEVICENAME = "DEVICENAME"
        const val DEVICEMAC = "DEVICEMAC"
        const val DEVICETYPE = "DEVICETYPE"
        const val LIST_NAME = "LIST_NAME"
        const val LIST_UUID = "LIST_UUID"
        const val EXTRA_DATA = "EXTRA_DATA"
    }
    val receiver = object : BroadcastReceiver(){




        override fun onReceive(p0: Context, intent: Intent) {
            when (intent.action) {
                MainActivity.ACTION_GATT_CONNECTED -> {
                    connected = true
                    updateConnectionState("已连接gatt")
                }
                MainActivity.ACTION_GATT_DISCONNECTED -> {
                    connected = false
                    updateConnectionState("已断开连接gatt")
                }
                MainActivity.ACTION_GATT_SERVICES_DISCOVERED -> {
                    val services = leService?.getSupportedGattServices().orEmpty()
                    displayGattServices(services)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = Intent(this, BluetoothLeService::class.java)
        bound = bindService(intent, conn, BIND_AUTO_CREATE)
        val filter = IntentFilter().apply {
            addAction(MainActivity.ACTION_GATT_DISCONNECTED)
            addAction(MainActivity.ACTION_GATT_CONNECTED)
            addAction(MainActivity.ACTION_GATT_SERVICES_DISCOVERED)
        }
        registerReceiver(receiver,filter,RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    private fun displayGattServices(gattServices: List<BluetoothGattService>) {
        val unknownService = getString(R.string.unknown_service).trim()
        val unknownCharacteristic = getString(R.string.unknown_characteristic).trim()

        if (gattServices.isEmpty()) {
            binding.tvGattServices.text = "尚未发现 GATT 服务"
            return
        }

        binding.tvGattServices.text = buildString {
            gattServices.forEachIndexed { serviceIndex, service ->
                append("服务 ${serviceIndex + 1}：")
                append(SampleGattAttributes.lookup(service.uuid, unknownService))
                append("\nUUID：")
                append(service.uuid)
                append("\n")

                service.characteristics.forEach { characteristic ->

                    append("  特征：")
                    if (SampleGattAttributes.lookup(
                            characteristic.uuid,
                            unknownCharacteristic
                        ) == "设备名称"
                    ){
                        devCharacteristic = characteristic
                    }
                    append(
                        SampleGattAttributes.lookup(
                            characteristic.uuid,
                            unknownCharacteristic
                        )

                    )
                    append("\n  UUID：")
                    append(characteristic.uuid)
                    append("\n")
                }
                append("\n")
            }
        }.trim()

        Log.d("ly", "GATT 服务数量：${gattServices.size}")
    }

    private fun updateConnectionState(state: String) {
        binding.tvIsConnect.text = "当前gatt连接状态:$state"
    }

    override fun inflateBinding(inflater: LayoutInflater): ActivityBleMessageBinding {
        return ActivityBleMessageBinding.inflate(inflater)
    }

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_CONNECT)
    override fun initAction() {
        super.initAction()
        binding.mbSendCharacter.setOnClickListener {
            var gatt = leService?.bluetoothGatt
            val gattService = gatt?.getService(gapServiceUuid)  //得到通用gatt服务
            Log.d("ly", "batteryService=$gattService")
            val nameCharacter = gattService?.getCharacteristic(deviceAppearanceCharUuid)  //得到设备名称特征
            val canRead = nameCharacter
                ?.properties
                ?.and(BluetoothGattCharacteristic.PROPERTY_READ) != 0
            Log.d("ly", "canRead:$canRead,nameChara:$nameCharacter ")
            if (nameCharacter != null && canRead) {
                leService?.readCharacteristic(nameCharacter)
            }
        }
        binding.mbSend.setOnClickListener {
            val text = binding.etMessage.text?.toString().orEmpty()
            if (text.isEmpty()) {
                toastShow(this, "请输入要发送的数据")
                return@setOnClickListener
            }

            val gatt = leService?.bluetoothGatt
            if (gatt == null) {
                toastShow(this, "BluetoothGatt 尚未连接")
                return@setOnClickListener
            }

            val characteristic = gatt
                .getService(uartServiceUuid)
                ?.getCharacteristic(uartWriteCharUuid)

            if (characteristic == null) {
                toastShow(this, "没有找到 FFE0/FFE1 串口特征")
                return@setOnClickListener
            }

            val bytes = text.toByteArray(sendCharset)
            val started =
                leService?.writeCharacteristic(characteristic, bytes) == true

            Log.d(
                "ly",
                "send text=$text, bytes=${bytes.size}, started=$started"
            )
            toastShow(
                this,
                if (started) "发送请求已提交" else "发送失败，请检查连接或特征写权限"
            )
        }
    }

    override fun initView() {
        super.initView()

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        val name = intent.getStringExtra(DEVICENAME)?:""
        val mac = intent.getStringExtra(DEVICEMAC)
        val type = intent.getIntExtra(DEVICETYPE,-1)
        binding.tvDevice.text = "设备mac:${mac}"
        binding.tvType.text = "设备类型:${type}"
    }

    override fun initListener() {
        super.initListener()


    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when(item.itemId){
            android.R.id.home->{
                finish()
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            unregisterReceiver(receiver)
            receiverRegistered = false
        }
        if (bound) {
            unbindService(conn)
            bound = false
        }
        super.onDestroy()
    }


}
