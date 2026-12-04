package com.quick.classicbluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothCodecConfig
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.ParcelUuid
import android.service.notification.NotificationListenerService
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import com.quick.classicbluetooth.databinding.ActivityA2dpBinding
import com.quick.classicbluetooth.utils.BlueUtil

class AaDpActivity : AppCompatActivity() {

    private var ctl: MediaController? = null
    private lateinit var component: ComponentName
    private lateinit var msm: MediaSessionManager
    private var a2dpDevice: BluetoothDevice? = null
    private lateinit var binding: ActivityA2dpBinding

    val NOTIFICATIONLISTENER = 1001

    private var bluetoothA2dp: BluetoothA2dp? = null

    private val connectStateReceiver = object : BroadcastReceiver() {

        @SuppressLint("MissingPermission")
        override fun onReceive(p0: Context, intent: Intent) {
            if (intent.action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) {
                Log.d("ly", "ACTION_CONNECTION_STATE_CHANGED: ")
                //连接状态更改，更新当前蓝牙设备
                if (!BlueUtil.hasBluetoothConnectPermission(p0)) {
                    return
                }
                val devices = bluetoothA2dp?.connectedDevices.orEmpty()
                a2dpDevice = devices.firstOrNull()
                if (a2dpDevice == null) {
                    binding.currentDevice.text = "当前连接设备名称：无"
                    binding.currentState.text = "当前连接设备状态：未连接"
                    binding.isplay.text = "当前是否在播放音乐：false"
                    return
                }
                val state = bluetoothA2dp?.getConnectionState(a2dpDevice)
                binding.currentDevice.text = "当前连接设备名称：${a2dpDevice?.name}"
                binding.currentState.text =
                    "当前连接设备状态：${if (state == 2) "已连接" else "未连接"} "

            }
        }
    }

    private val playStateReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(p0: Context, intent: Intent) {
            if (intent.action == BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED) {
                //播放状态变化的广播
                if (!BlueUtil.hasBluetoothConnectPermission(p0) || a2dpDevice == null) {
                    return
                }
                val playing = bluetoothA2dp?.isA2dpPlaying(a2dpDevice)
                var now = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                var prev = intent.getIntExtra(BluetoothProfile.EXTRA_PREVIOUS_STATE, -1)
                binding.isplay.text = "当前是否在播放音乐：${playing}"
                Log.d("ly", "ACTION_PLAYING_STATE_CHANGED:${playing} ")
                Log.d(
                    "ly",
                    "now:${now},prev:${prev} "
                )   //STATE_NOT_PLAYING:11 没有播放   ，STATE_PLAYING：10  在播放
            }
        }
    }

    private val listener = object : BluetoothProfile.ServiceListener {

        @SuppressLint("MissingPermission")
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.A2DP) {
                bluetoothA2dp = proxy as BluetoothA2dp
//                val status = bluetoothA2dp?.supportedCodecTypes  获取蓝牙编解码器配置需要安卓15及以上


                if (!BlueUtil.hasBluetoothConnectPermission(this@AaDpActivity)) {
                    Log.d("ly", "权限不够 ")
                    return
                }
                val devices = bluetoothA2dp?.connectedDevices
                if (devices.isNullOrEmpty()) {
                    Log.d("ly", "连接设备为空或者null ")
                    binding.currentDevice.text = "连接设备为空或者null"
                    return
                } else {
                    a2dpDevice = devices[0]
                    val state = bluetoothA2dp?.getConnectionState(a2dpDevice)
                    binding.currentDevice.text = "当前连接设备名称：${a2dpDevice?.name}"
                    binding.currentState.text =
                        "当前连接设备状态：${if (state == 2) "已连接" else "未连接"} "
//                    a2dpDevice!!.uuids.forEach { it: ParcelUuid? ->
//                        Log.d("ly", "uuid:${it?.uuid}")
//                    }

                }

                Log.d("ly", "A2dp 代理绑定成功，可以操作耳机流媒体")
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) {
                bluetoothA2dp = null
                Log.d("ly", "A2dp 代理关闭")
            }
        }

    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityA2dpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initAction()
        initView()

        initListener()

    }


    @RequiresApi(Build.VERSION_CODES.O_MR1)
    override fun onResume() {
        super.onResume()

        val access = isGrantNotifyAccess()
        if (access) {
            Log.d("ly", "通知使用权已授予")
        }
    }


    @SuppressLint("NewApi")
    fun isGrantNotifyAccess(): Boolean {
        component = ComponentName(this, MyNotificationListener::class.java)
        val granted = getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(component)
        val controllerList = msm.getActiveSessions(component)
        controllerList.forEach { controller ->
            val controller = controllerList.firstOrNull()
            if (controller != null) {
                this.ctl = controller
            }
        }
        return granted
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.aadp, menu)
        return super.onCreateOptionsMenu(menu)
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.remote_device -> {
                //获取远程设备的类
                val btClass = a2dpDevice?.bluetoothClass ?: return true
                val major = btClass.majorDeviceClass
                val fullDeviceClass = btClass.deviceClass
                Log.d("ly", "major=$major device=$fullDeviceClass")
                Log.d("ly", "isAudioService=${btClass.hasService(BluetoothClass.Service.AUDIO)}")
                Log.d("ly", "isTelephony=${btClass.hasService(BluetoothClass.Service.TELEPHONY)}")
                Log.d("ly", "toString: ${btClass}")
                when (major) {
                    BluetoothClass.Device.Major.AUDIO_VIDEO -> Log.d("ly", "音频视频大类")
                    BluetoothClass.Device.Major.PHONE -> Log.d("ly", "手机大类")
                    BluetoothClass.Device.Major.COMPUTER -> Log.d("ly", "电脑大类")
                }
            }

            R.id.noti_access -> {

                val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                startActivity(intent)
            }

            R.id.a2dp_next -> {
                val state = ctl?.playbackState ?: return true
                val actions = state.actions

                val hasNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L
                if (hasNext) {
                    ctl?.transportControls?.skipToNext()
                    Log.d("ly", "下一首")
                } else {
                    Log.w("ly", "该媒体会话不支持下一首")
                }
            }

            R.id.a2dp_last -> {
                val state = ctl?.playbackState ?: return true
                val actions = state.actions
                val hasPrev = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L
                if (hasPrev) {
                    ctl?.transportControls?.skipToPrevious()
                    Log.d("ly", "上一首")
                } else {
                    Log.w("ly", "该媒体会话不支持上一首")
                }

            }

            R.id.a2ap_stop -> {
                if (isGrantNotifyAccess()) {
                    val state = ctl?.playbackState?:return true
                    val hasPlay = (state.actions and PlaybackState.ACTION_PLAY) != 0L  //true：可以发送指令
                    val hasPause =
                        (state.actions and PlaybackState.ACTION_PAUSE) != 0L //true：可以发送指令

                    when (state.state) {
                        PlaybackState.STATE_PLAYING -> {
                            if (hasPause) {
                                ctl?.transportControls?.pause()
                                Log.d("ly", "发送 pause")
                            } else {
                                Log.w("ly", "不支持 pause")
                            }
                        }

                        PlaybackState.STATE_PAUSED, PlaybackState.STATE_STOPPED -> {
                            if (hasPlay) {
                                ctl?.transportControls?.play()
                                Log.d("ly", "发送 play")
                            } else {
                                Log.w("ly", "不支持 play")
                            }
                        }

                        else -> {
                            Log.d("ly", "当前状态：${state.state}，不处理")
                        }
                    }

                }
            }

            else -> {
                BlueUtil.toastShow(this, "通知")
            }



    }
    return super.onOptionsItemSelected(item)
}

private fun initListener() {


    val connectFilter = IntentFilter(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
    val playFilter = IntentFilter(BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED)
    registerReceiver(connectStateReceiver, connectFilter)
    registerReceiver(playStateReceiver, playFilter)

}


private fun initAction() {
    msm = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
    connectAadp()


}

@SuppressLint("MissingPermission")
private fun initView() {
    a2dpDevice?.let {
        binding.currentDevice.text = "当前设备：${it.name}"
        val state = bluetoothA2dp?.getConnectionState(a2dpDevice)
        binding.currentState.text = "当前连接设备状态：${if (state == 2) "已连接" else "未连接"} "
        val playing = bluetoothA2dp?.isA2dpPlaying(a2dpDevice)
        binding.isplay.text = "当前是否在播放音乐：${playing}"
    }


}


override fun onDestroy() {
    super.onDestroy()
    unregisterReceiver(connectStateReceiver)
    unregisterReceiver(playStateReceiver)
    bluetoothA2dp?.finalize()

}


@SuppressLint("MissingPermission")
fun connectAadp(): Boolean {

    val result =
        BlueUtil.bluetoothAdapter?.getProfileProxy(this, listener, BluetoothProfile.A2DP)
            ?: false
    if (!BlueUtil.hasBluetoothConnectPermission(this)) {
        Log.d("ly", "权限不够 ")
        return false
    }

    return result
}

}