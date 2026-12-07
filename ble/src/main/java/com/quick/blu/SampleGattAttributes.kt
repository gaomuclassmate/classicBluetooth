package com.quick.blu

import java.util.Locale
import java.util.UUID

/**
 * 常见 GATT UUID 与可读名称的对照表。
 * 系统只提供 UUID，这个类用于把 UUID 转成更容易理解的名称。
 */
object SampleGattAttributes {

    const val CLIENT_CHARACTERISTIC_CONFIG =
        "00002902-0000-1000-8000-00805f9b34fb"

    private val attributes = mapOf(
        // 常见服务
        "00001800-0000-1000-8000-00805f9b34fb" to "通用访问服务",
        "00001801-0000-1000-8000-00805f9b34fb" to "通用属性服务",
        "00001802-0000-1000-8000-00805f9b34fb" to "即时提醒服务",
        "00001803-0000-1000-8000-00805f9b34fb" to "链路丢失服务",
        "00001804-0000-1000-8000-00805f9b34fb" to "发射功率服务",
        "00001805-0000-1000-8000-00805f9b34fb" to "当前时间服务",
        "0000180a-0000-1000-8000-00805f9b34fb" to "设备信息服务",
        "0000180d-0000-1000-8000-00805f9b34fb" to "心率服务",
        "0000180f-0000-1000-8000-00805f9b34fb" to "电量服务",
        "00001812-0000-1000-8000-00805f9b34fb" to "人机接口设备服务",
        "00001816-0000-1000-8000-00805f9b34fb" to "骑行速度与踏频服务",
        "0000ffe0-0000-1000-8000-00805f9b34fb" to "HM-10 串口服务",
        "6e400001-b5a3-f393-e0a9-e50e24dcca9e" to "Nordic UART 服务",

        // 常见特征
        "00002a00-0000-1000-8000-00805f9b34fb" to "设备名称",
        "00002a01-0000-1000-8000-00805f9b34fb" to "设备外观",
        "00002a04-0000-1000-8000-00805f9b34fb" to "首选连接参数",
        "00002a05-0000-1000-8000-00805f9b34fb" to "服务变更",
        "00002a19-0000-1000-8000-00805f9b34fb" to "电池电量",
        "00002a24-0000-1000-8000-00805f9b34fb" to "型号",
        "00002a25-0000-1000-8000-00805f9b34fb" to "序列号",
        "00002a26-0000-1000-8000-00805f9b34fb" to "固件版本",
        "00002a27-0000-1000-8000-00805f9b34fb" to "硬件版本",
        "00002a28-0000-1000-8000-00805f9b34fb" to "软件版本",
        "00002a29-0000-1000-8000-00805f9b34fb" to "厂商名称",
        "00002a37-0000-1000-8000-00805f9b34fb" to "心率测量",
        "00002901-0000-1000-8000-00805f9b34fb" to "用户描述",
        "00002902-0000-1000-8000-00805f9b34fb" to "客户端特征配置",
        "0000ffe1-0000-1000-8000-00805f9b34fb" to "HM-10 串口数据",
        "6e400002-b5a3-f393-e0a9-e50e24dcca9e" to "Nordic UART TX",
        "6e400003-b5a3-f393-e0a9-e50e24dcca9e" to "Nordic UART RX"
    )

    fun lookup(uuid: String, defaultName: String): String {
        return attributes[uuid.lowercase(Locale.ROOT)] ?: defaultName
    }

    fun lookup(uuid: UUID, defaultName: String): String {
        return lookup(uuid.toString(), defaultName)
    }
}
