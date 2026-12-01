package com.quick.classicbluetooth.utils

import android.content.Context
import android.location.LocationManager
import android.os.Build
import androidx.annotation.RequiresApi

object LocationUtil {
    @RequiresApi(Build.VERSION_CODES.P)
    fun isLocationSwitchOpen(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isLocationEnabled
    }
}