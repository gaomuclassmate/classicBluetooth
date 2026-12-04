package com.quick.classicbluetooth

import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothDevice
import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.ParcelUuid
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import com.quick.classicbluetooth.databinding.ActivityDeviceFilterBinding
import com.quick.classicbluetooth.utils.BlueUtil
import java.util.concurrent.Executor

class DeviceFilterActivity: AppCompatActivity() {
    private lateinit var deviceManager: CompanionDeviceManager
    val hfpUuid = ParcelUuid.fromString("0000110b-0000-1000-8000-00805f9b34fb")
    private lateinit var binding: ActivityDeviceFilterBinding
    val SELECT_DEVICE_REQUEST_CODE = 100


    val deviceFilter: BluetoothDeviceFilter = BluetoothDeviceFilter.Builder()
        // Match only Bluetooth devices whose name matches the pattern.
        // Match only Bluetooth devices whose service UUID matches this pattern.

        .build()

    val pairingRequest: AssociationRequest by lazy {
        AssociationRequest.Builder()
            // Find only devices that match this request filter.
            .addDeviceFilter(deviceFilter)
            // Stop scanning as soon as one device matching the filter is found.
            .setSingleDevice(true)
            .build()
    }

    @RequiresApi(Build.VERSION_CODES.P)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeviceFilterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        deviceManager = getSystemService(COMPANION_DEVICE_SERVICE) as CompanionDeviceManager
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!lm.isLocationEnabled){
            BlueUtil.toastShow(this,"请打开位置定位")
            return
        }
        initAction()
        initView()
        initListener()
    }

    private fun initListener() {

    }

    private fun initAction() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            //安卓13及以上
            val executor: Executor =  Executor { it.run() }
            deviceManager.associate(pairingRequest,
                executor,
                object : CompanionDeviceManager.Callback() {
                    // Called when a device is found. Launch the IntentSender so the user
                    // can select the device they want to pair with.
                    override fun onAssociationPending(intentSender: IntentSender) {
                        intentSender?.let {
                            startIntentSenderForResult(it, SELECT_DEVICE_REQUEST_CODE, null, 0, 0, 0)
                        }
                    }

                    override fun onAssociationCreated(associationInfo: AssociationInfo) {
                        // An association is created.
                    }

                    override fun onFailure(errorMessage: CharSequence?) {
                        // To handle the failure.
                    }
                })
        }else {
            //安卓12或者更低版本设备
            deviceManager.associate(pairingRequest,
                object : CompanionDeviceManager.Callback() {
                    // Called when a device is found. Launch the IntentSender so the user
                    // can select the device they want to pair with.
                    override fun onDeviceFound(chooserLauncher: IntentSender) {
                        Log.d("ly", "onDeviceFound: ")
                        startIntentSenderForResult(chooserLauncher,
                            SELECT_DEVICE_REQUEST_CODE, null, 0, 0, 0)
                    }

                    override fun onFailure(error: CharSequence?) {
                        // To handle the failure.
                        Log.d("ly", "error:${error.toString()} ")
                    }
                }, null)


        }



    }




    private fun initView() {

    }

    //用户选择结果发送回这里
    @SuppressLint("MissingPermission")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        when (requestCode) {
            SELECT_DEVICE_REQUEST_CODE -> when(resultCode) {
                Activity.RESULT_OK -> {
                    // The user chose to pair the app with a Bluetooth device.
                    val deviceToPair: BluetoothDevice? =
                        data?.getParcelableExtra(CompanionDeviceManager.EXTRA_DEVICE)
                    deviceToPair?.let { device ->
                        if (BlueUtil.hasBluetoothConnectPermission(this)){
                            Log.d("ly", "createBond")
                            device.createBond()
                        }

                        // Continue to interact with the paired device.
                    }
                }
            }
            else -> super.onActivityResult(requestCode, resultCode, data)
        }
    }


    override fun onDestroy() {
        super.onDestroy()
    }
}