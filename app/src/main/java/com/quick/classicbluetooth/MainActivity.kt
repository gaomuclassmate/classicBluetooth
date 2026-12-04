package com.quick.classicbluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.quick.classicbluetooth.adapter.BoundDeviceAdapter
import com.quick.classicbluetooth.databinding.ActivityMainBinding
import com.quick.classicbluetooth.utils.BlueUtil
import com.quick.classicbluetooth.utils.BlueUtil.enableBlue
import com.quick.classicbluetooth.utils.BlueUtil.toastShow
import com.quick.classicbluetooth.utils.LocationUtil

class MainActivity : AppCompatActivity() {


    private lateinit var adapter: BoundDeviceAdapter

    private lateinit var binding: ActivityMainBinding
    lateinit var bluetoothEnableLauncher: ActivityResultLauncher<Intent>
    private var foundList: MutableSet<String> = mutableSetOf()

    private val btMultiPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
                val CONNECTOK = map[Manifest.permission.BLUETOOTH_CONNECT] == true
                val SCANOK = map[Manifest.permission.BLUETOOTH_SCAN] == true
                if (CONNECTOK && SCANOK) {
                    toastShow(this, "蓝牙权限全部授予")
                    enableBlue(this,bluetoothEnableLauncher)
                } else {
                    toastShow(this, "权限缺失，扫描/连接失败")
                }
            }else{
                val locationOk = map[Manifest.permission.ACCESS_FINE_LOCATION] == true
                if (locationOk) {
                    toastShow(this, "位置权限授予")
                    enableBlue(this,bluetoothEnableLauncher)
                } else {
                    toastShow(this, "权限缺失，扫描/连接失败")
                }
            }
        }

    private val receiver = object : BroadcastReceiver() {


        override fun onReceive(context: Context, intent: Intent) {
            val action: String = intent.action?:""
            when(action) {
                BluetoothDevice.ACTION_FOUND -> {

                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val deviceName =  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        // Android12+，读设备名需要 BLUETOOTH_CONNECT
                        @Suppress("DEPRECATION")
                        if (ActivityCompat.checkSelfPermission(this@MainActivity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                            device?.name
                        } else {
                             ""
                        }
                    } else {
                        // Android11及以下：扫描发现的设备，依赖精确定位权限
                        if (ActivityCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            device?.name
                        } else {
                            ""
                        }
                    }
                    val macAddress = device?.address ?: "" // MAC address
                    Log.d("ly", "onReceive2:${deviceName} ,****${macAddress} ")
                }
            }
        }
    }

    private val boundStateReceiver = object : BroadcastReceiver(){

        @SuppressLint("MissingPermission")
        override fun onReceive(p0: Context, intent: Intent) {
            if (intent.action == BluetoothDevice.ACTION_BOND_STATE_CHANGED){
                val dev = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
                val newState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1)
                val prevState = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, -1)
                when (newState) {
                    BluetoothDevice.BOND_BONDED -> {
                        if (!BlueUtil.hasBluetoothConnectPermission(p0)){
                            return
                        }
                        Log.d("ly", "配对成功：${dev.name}")
                        toastShow(p0,"配对成功：${dev.name}")
                    }
                    BluetoothDevice.BOND_NONE -> {
                        Log.d("ly", "配对失败 / 被取消")
                        toastShow(p0,"配对失败 / 被取消")
                    }
                    BluetoothDevice.BOND_BONDING -> {
                        Log.d("ly", "正在配对")
                        toastShow(p0,"正在配对")
                    }
                }
            }
        }

    }

    @RequiresApi(Build.VERSION_CODES.S)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initView()
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        BlueUtil.init(this)

        bluetoothEnableLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->

                Handler(Looper.getMainLooper()).postDelayed(
                    {
                        if (BlueUtil.bluetoothAdapter?.isEnabled == true){
                            toastShow(this,"打开成功")
                        }else{
                            toastShow(this,"打开失败")
                        }
                    }
                ,200)

            }

        val filter = IntentFilter(BluetoothDevice.ACTION_FOUND)
        val boundStatefilter = IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        registerReceiver(receiver, filter)
        registerReceiver(boundStateReceiver, boundStatefilter)



    }

    private fun initView() {
        binding = ActivityMainBinding.inflate(layoutInflater)
        adapter = BoundDeviceAdapter()
        binding.listBoundDevice.adapter = adapter
        binding.listBoundDevice.layoutManager = LinearLayoutManager(this, RecyclerView.VERTICAL,false)
        adapter.setItemCLickListener(object : BoundDeviceAdapter.ItemClickListener{

            @SuppressLint("MissingPermission")
            override fun itemCLick(device: BluetoothDevice) {
                //开启一个子线程，进行连接蓝牙
                ConnectThread(device,this@MainActivity,this@MainActivity.window.decorView).start()

//                device.getIdentityAddressWithType()  //需要api 36




                if (!BlueUtil.hasBluetoothConnectPermission(this@MainActivity)){
                    return
                }
                Log.d("ly", "itemCLick: ")
                val btClass = device.bluetoothClass
                val major = btClass.majorDeviceClass
                val fullDeviceClass = btClass.deviceClass
                Log.d("ly", "major=$major full=$fullDeviceClass")
                Log.d("ly", "isAudioService=${btClass.hasService(BluetoothClass.Service.AUDIO)}")
                Log.d("ly", "isTelephony=${btClass.hasService(BluetoothClass.Service.TELEPHONY)}")
                Log.d("ly", "toString: ${btClass}")
                when(major){
                    BluetoothClass.Device.Major.AUDIO_VIDEO -> Log.d("ly", "音频视频大类")
                    BluetoothClass.Device.Major.PHONE -> Log.d("ly", "手机大类")
                    BluetoothClass.Device.Major.COMPUTER -> Log.d("ly", "电脑大类")
                    BluetoothClass.Device.Major.HEALTH -> Log.d("ly", "健康设备大类")
                }
            }

        })

    }


    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.blueconfig,menu)
        return super.onCreateOptionsMenu(menu)
    }


    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when(item.itemId){
            R.id.scan ->{
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
                    if (ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.BLUETOOTH_SCAN
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        toastShow(this,"先打开蓝牙权限")
                        return true
                    }
                }else {
                    if (ActivityCompat.checkSelfPermission(
                            this,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) != PackageManager.PERMISSION_GRANTED){
                        toastShow(this,"先打开位置权限")
                        return true
                    }
                }
                //必须先开启蓝牙
                if (BlueUtil.isSupportBlue(this) && BlueUtil.bluetoothAdapter?.isEnabled == false){
                    toastShow(this,"先打开蓝牙")
                    return true
                }

                val devices = BlueUtil.getBoundedDevices()
                Log.d("ly", "devices:${devices} ")
                devices?.let {
                    adapter.setDataList(it)
                }


            }
            R.id.enable ->{
                var permissionList: ArrayList<String>
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S){
                    permissionList = arrayListOf<String>(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.BLUETOOTH_ADVERTISE
                    )
                }else{
                    permissionList = arrayListOf<String>(
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                }
                permissionList.forEach { it: String ->
                    if (ActivityCompat.checkSelfPermission(this,it) != PackageManager.PERMISSION_GRANTED){
                        Log.d("ly", "enable:${it}没有打开 ")
                        btMultiPermissionLauncher.launch(arrayOf(it))
                    }else {
                        enableBlue(this,bluetoothEnableLauncher)
                    }
                }
            }
            R.id.close ->{
                BlueUtil.close(this)


            }
            R.id.isSupport ->{
                val isSupport = BlueUtil.isSupportBlue(this)
                if (isSupport){
                    toastShow(this,"支持蓝牙")
                }else {
                    toastShow(this,"不支持蓝牙")
                }

            }
            R.id.connect ->{

            }
            R.id.discover ->{
                val hasScanPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Android12+
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                } else {
                    // Android11及以下
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val locationSwitchOpen = LocationUtil.isLocationSwitchOpen(this)
                        if (!locationSwitchOpen){
                            toastShow(this,"请打开位置开关")
                            return false
                        }
                        ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    } else {
                        false
                    }

                }

                if (hasScanPermission) {
                    val bool = BlueUtil.startDiscovery(this)
                    Log.d("ly", "bool:${bool} ")
                } else {
                    toastShow(this, "缺少扫描所需权限，请先授权")
                }

            }
            R.id.hfp ->{
                startActivity(Intent(this, MyBluetoothHeadSetActivity::class.java))
            }
            R.id.a2dp ->{
                startActivity(Intent(this, AaDpActivity::class.java))
            }
            R.id.dev_filter ->{
                startActivity(Intent(this, DeviceFilterActivity::class.java))

            }


        }



        return super.onOptionsItemSelected(item)
    }




    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(receiver)
        unregisterReceiver(boundStateReceiver)
    }


}