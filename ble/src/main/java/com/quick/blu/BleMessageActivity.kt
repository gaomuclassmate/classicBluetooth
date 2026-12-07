package com.quick.blu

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
import com.quick.blu.databinding.ActivityBleMessageBinding

class BleMessageActivity: BaseActivity<ActivityBleMessageBinding>() {
    var leService: BluetoothLeService? = null
    private var bound = false
    private var receiverRegistered = false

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
        const val SERVICELIST = "SERVICELIST"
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

    override fun initAction() {
        super.initAction()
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
