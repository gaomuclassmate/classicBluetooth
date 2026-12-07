package com.quick.blu

import android.app.Application
import com.quick.blu.utils.BluetoothUtil

class AppContext: Application() {



    override fun onCreate() {
        super.onCreate()
        BluetoothUtil.init(this)
    }
}