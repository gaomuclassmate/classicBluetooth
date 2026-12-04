package com.quick.classicbluetooth

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import com.quick.classicbluetooth.databinding.ActivityMessageTransBinding
import com.quick.classicbluetooth.utils.BlueUtil.toastShow

class MessageTransActivity: AppCompatActivity() {

    companion object {
       const val DEVICENAME = "DEVICENAME"
       const val DEVICEMAC = "DEVICEMAC"
       const val DEVICETYPE = "DEVICETYPE"
    }



    private lateinit var binding: ActivityMessageTransBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMessageTransBinding.inflate(layoutInflater)
        setContentView(binding.root)
        initView()
        initAction()
        initListener()

    }

    private fun initListener() {
        ConnectThread.setMessageListener { message ->
            binding.etAccept.append(message)
        }

        binding.mbSend.setOnClickListener {
            val message = binding.etMessage.text.toString()
            if (message.isEmpty()) {
                toastShow(this, "请输入要发送的消息")
                return@setOnClickListener
            }

            Thread {
                val sent = ConnectThread.sendMessage(message)
                runOnUiThread {
                    if (sent) {
                        binding.etMessage.text.clear()
                        toastShow(this, "消息发送成功")
                    } else {
                        toastShow(this, "发送失败，请重新连接蓝牙设备")
                    }
                }
            }.start()
        }

        binding.mbClear.setOnClickListener {
            binding.etMessage.text.clear()
        }

        binding.mbClearAccept.setOnClickListener {
            binding.etAccept.text.clear()
        }
    }

    override fun onDestroy() {
        ConnectThread.setMessageListener(null)
        ConnectThread.connectedThread?.cancel()
        super.onDestroy()
    }
    private fun initAction() {
        binding.etMessage.addTextChangedListener(object : TextWatcher{
            override fun afterTextChanged(p0: Editable?) {

            }

            override fun beforeTextChanged(
                text: CharSequence?,
                p1: Int,
                p2: Int,
                p3: Int
            ) {

            }

            override fun onTextChanged(
                text: CharSequence?,
                p1: Int,
                p2: Int,
                p3: Int
            ) {
                Log.d("ly", "onTextChanged:${text},${p1},${p2},${p3} ")
            }
        })

    }


    private fun initView() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        val name = intent.getStringExtra(DEVICENAME)?:""
        val mac = intent.getStringExtra(DEVICEMAC)
        val type = intent.getIntExtra(DEVICETYPE,-1)
        binding.tvDevice.text = "设备mac:${mac}"
        binding.tvType.text = "设备类型:${type}"

    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }


}
