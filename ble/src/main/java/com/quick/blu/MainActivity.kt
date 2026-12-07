package com.quick.blu

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.LocationManager

import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.PersistableBundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.quick.blu.BleMessageActivity.Companion.EXTRA_DATA
import com.quick.blu.adapter.LeDeviceListAdapter
import com.quick.blu.databinding.ActivityMainBinding
import com.quick.blu.utils.BluetoothUtil
import com.quick.blu.utils.PermissionUtil
import java.util.UUID

class MainActivity : BaseActivity<ActivityMainBinding>() {


    companion object {
        const val ACTION_GATT_CONNECTED =
            "com.example.bluetooth.le.ACTION_GATT_CONNECTED"
        const val ACTION_GATT_DISCONNECTED =
            "com.example.bluetooth.le.ACTION_GATT_DISCONNECTED"
        const val ACTION_GATT_SERVICES_DISCOVERED =
            "com.example.bluetooth.le.ACTION_GATT_SERVICES_DISCOVERED"

        private const val STATE_DISCONNECTED = 0
        private const val STATE_CONNECTED = 2
    }


    //远程service的实例
    private var bluetoothService: BluetoothLeService?= null
    private val serviceConnection: ServiceConnection = object : ServiceConnection{


        override fun onServiceConnected(
            componentName: ComponentName?,
            service: IBinder?
        ) {
             bluetoothService = (service as BluetoothLeService.LocalBinder).getService()
            bluetoothService?.let { it: BluetoothLeService ->
                //检测连接并连接设备
                if (!it.initialize()) {
                    Log.d("ly", "initial failed: ")
                    return@let
                    finish()
                }


            }
        }

        override fun onServiceDisconnected(p0: ComponentName?) {
            bluetoothService = null
        }

    }
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        val denied = resultMap.filterValues { !it }.keys.toList()
        if (denied.isEmpty()) {
            toastShow(this,"权限已经打开了")
        } else {
            Toast.makeText(this, "权限拒绝：$denied", Toast.LENGTH_SHORT).show()
        }
    }

    //服务UUID
    val SERVICE_UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")
    //透传特征 UUID
    val CHAR_UUID    = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")
    //搜索过滤 UUID
    val CCCD_UUID    = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private fun broadcastUpdate(action: String) {
        val intent = Intent(action)
        sendBroadcast(intent)
    }


//    private fun broadcastUpdate(action: String, characteristic: BluetoothGattCharacteristic) {
//        val intent = Intent(action)
//
//
//        when (characteristic.uuid) {
//            UUID_HEART_RATE_MEASUREMENT -> {
//                val flag = characteristic.properties
//                val format = when (flag and 0x01) {
//                    0x01 -> {
//                        Log.d("ly", "Heart rate format UINT16.")
//                        BluetoothGattCharacteristic.FORMAT_UINT16
//                    }
//                    else -> {
//                        Log.d("ly", "Heart rate format UINT8.")
//                        BluetoothGattCharacteristic.FORMAT_UINT8
//                    }
//                }
//                val heartRate = characteristic.getIntValue(format, 1)
//                Log.d("ly", String.format("Received heart rate: %d", heartRate))
//                intent.putExtra(EXTRA_DATA, (heartRate).toString())
//            }
//            else -> {
//                // For all other profiles, writes the data formatted in HEX.
//                val data: ByteArray? = characteristic.value
//                if (data?.isNotEmpty() == true) {
//                    val hexString: String = data.joinToString(separator = " ") {
//                        String.format("%02X", it)
//                    }
//                    intent.putExtra(EXTRA_DATA, "$data\n$hexString")
//                }
//            }
//        }
//        sendBroadcast(intent)
//    }





    private val bluetoothGattCallback = object : BluetoothGattCallback(){

        //连接 / 断开、连接失败，连接成功后一般在这里调用 `discoverServices`
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            super.onConnectionStateChange(gatt, status, newState)
            Log.d("ly", "onConnectionStateChange: ")
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED){
                // 连接成功，开始发现服务
                gatt?.discoverServices()
                broadcastUpdate(ACTION_GATT_CONNECTED)
            }else if (newState == BluetoothProfile.STATE_DISCONNECTED){
                gatt?.close()
                broadcastUpdate(ACTION_GATT_DISCONNECTED)
            }
        }


        //// 找到收发特征，准备开启通知
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            super.onServicesDiscovered(gatt, status)
            Log.d("ly", "onServicesDiscovered: ")
            if (status != BluetoothGatt.GATT_SUCCESS) {
                // 服务发现失败，不要继续读写/开通知
                return
            }

            //通知界面所有 GATT 服务已经发现完成
            broadcastUpdate(ACTION_GATT_SERVICES_DISCOVERED)

            for (service in gatt.services) {
                // 匹配你的目标服务 UUID，例如 BLE 串口服务
                if (service.uuid == SERVICE_UUID) {
                    // 在这里拿发送、接收特征
                    val writeChar = service.getCharacteristic(CHAR_UUID)
                    val notifyChar = service.getCharacteristic(CHAR_UUID)
                    // 如果要开启通知，在这里处理 CCCD
                    //`NOTIFY`：设备主动发数据给 App，**不需要 App 先读**；不需要 App 回复确认（最常用）
                    notifyChar?.let {
                        gatt.setCharacteristicNotification(it, true)
                        val descriptor = it.getDescriptor(CCCD_UUID)
                        descriptor?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(descriptor)
                    }
                }
            }


        }


        //调用 `gatt.writeCharacteristic(...)`才会回调
        override fun onCharacteristicWrite(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            super.onCharacteristicWrite(gatt, characteristic, status)
            Log.d("ly", "onCharacteristicWrite: ")
        }


        //调用 `gatt.readCharacteristic(xxx)`才会回调
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            super.onCharacteristicRead(gatt, characteristic, value, status)
            if (status == BluetoothGatt.GATT_SUCCESS) {
//                broadcastUpdate(BluetoothLeService.ACTION_DATA_AVAILABLE, characteristic)
            }

        }


        //就是收到这个推送的地方
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            super.onCharacteristicChanged(gatt, characteristic, value)
            val text = String(value, Charsets.UTF_8)
            Log.d("ly", "onCharacteristicChanged:${text} ")
        }


        //调用 `gatt.writeDescriptor(xxx)`才会回调
        override fun onDescriptorWrite(
            gatt: BluetoothGatt?,
            descriptor: BluetoothGattDescriptor?,
            status: Int
        ) {
            super.onDescriptorWrite(gatt, descriptor, status)
            Log.d("ly", "onDescriptorWrite: ")
        }



    }

    override fun onCreateDescription(): CharSequence? {
        return super.onCreateDescription()

    }

    override fun inflateBinding(inflater: LayoutInflater): ActivityMainBinding {
        return ActivityMainBinding.inflate(inflater)
    }

    private val leDeviceListAdapter = LeDeviceListAdapter()

    // Device scan callback.
    private val leScanCallback: ScanCallback = object : ScanCallback() {


        override fun onScanResult(callbackType: Int, result: ScanResult) {
            super.onScanResult(callbackType, result)

            if (!leDeviceListAdapter.dataList.contains(result.device)){
                Log.d("ly", "onScanResult:${result.device} ")
                leDeviceListAdapter.addDevice(result.device)
            }

        }

        override fun onScanFailed(errorCode: Int) {
            super.onScanFailed(errorCode)
            Log.d("ly", "onScanFailed:${errorCode} ")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //绑定服务
        val gattServiceIntent = Intent(this, BluetoothLeService::class.java)
        bindService(gattServiceIntent, serviceConnection, BIND_AUTO_CREATE)
        registerReceiver(locationProvider, IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION))

    }
    private var LocationEnable: Boolean? = null
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (newConfig.layoutDirection == Configuration.ORIENTATION_LANDSCAPE){
            Log.d("ly", "ORIENTATION_LANDSCAPE: ")
        }else if (newConfig.layoutDirection == Configuration.ORIENTATION_PORTRAIT){
            Log.d("ly", "ORIENTATION_PORTRAIT: ")
        }
    }
    val locationProvider = object : BroadcastReceiver(){

        @RequiresApi(Build.VERSION_CODES.P)
        override fun onReceive(p0: Context, intent: Intent) {
            if (intent.action == LocationManager.PROVIDERS_CHANGED_ACTION){
                val lm = p0.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                 LocationEnable = lm.isLocationEnabled
                if (LocationEnable == false) {
                    Log.d("ly", "位置开关已经关闭")
                } else {
                    Log.d("ly", "位置开关已经打开")
                }

            }
        }

    }

    override fun onResume() {
        super.onResume()
        //checkPermiss
        val util = PermissionUtil()
        val permissions = util.getRequiredPermissions()
        if (util.isAllGranted(this)) {
            val lm = getSystemService(LOCATION_SERVICE) as LocationManager

            val res =  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // API31+ 推荐：FUSED_PROVIDER
                lm.isProviderEnabled(LocationManager.FUSED_PROVIDER)
            } else {
                // 旧版：GPS 或者网络定位任一开启
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                        || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
            if (!res){
                toastShow(this,"请打开位置开关")
            }


        } else {
            permissionLauncher.launch(permissions)
        }
    }



    override fun initAction() {
        if (!BluetoothUtil.isEnabledBlue()){
            BluetoothUtil.enableBlue(this)
        }


    }

    override fun initView() {
        super.initView()
        val adapter = leDeviceListAdapter

        binding.rvDevice.adapter = adapter
        binding.rvDevice.layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        adapter.setGattCallback { it: BluetoothDevice ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                toastShow(this,"BLUETOOTH_CONNECT权限没同意")
                return@setGattCallback
            }
            val is_connect = bluetoothService?.connect(it.address, bluetoothGattCallback)?:false
            if (is_connect){
                //跳转界面传输界面
                toastShow(this,"连接成功")
                var it = Intent(this, BleMessageActivity::class.java).apply {
                    putExtra(BleMessageActivity.DEVICEMAC, it.address)
                    putExtra(BleMessageActivity.DEVICETYPE, it.type)
                }
                startActivity(it)
            }else {
                toastShow(this,"未连接成功")
            }
        }
    }





    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu,menu)
        return super.onCreateOptionsMenu(menu)
    }


    @RequiresPermission(Manifest.permission.BLUETOOTH_SCAN)
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when(item.itemId){
            R.id.is_support ->{
                val supportBlue = BluetoothUtil.isSupportBlue(this)
                val result = if (supportBlue){
                    "支持蓝牙"
                }else {
                    "不支持蓝牙"
                }
                toastShow(this,result)
            }

            R.id.start_scan ->{
                BluetoothUtil.scanLeDevice(leScanCallback)

            }
            R.id.clear ->{
                leDeviceListAdapter.clearDevice()
            }
        }

        return super.onOptionsItemSelected(item)
    }



    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == BluetoothUtil.REQUEST_ENABLE_BT){
            if (resultCode == RESULT_OK){
                Log.d("ly", "打开蓝牙成功: ")
            }else {
                Log.d("ly", "打开蓝牙失败: ")
            }



        }
    }


    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(locationProvider)

    }


}
