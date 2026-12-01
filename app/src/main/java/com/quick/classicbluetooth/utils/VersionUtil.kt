package com.quick.classicbluetooth.utils

import android.os.Build

object VersionUtil {

    fun isExceed13(): Boolean{
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
}