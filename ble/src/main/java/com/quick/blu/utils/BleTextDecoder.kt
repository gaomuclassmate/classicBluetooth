package com.quick.blu.utils

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Decodes text received from a BLE characteristic.
 *
 * BLE notifications may split one encoded character across several packets, and some
 * embedded devices send GBK/GB18030 instead of UTF-8. This decoder keeps the trailing
 * incomplete bytes for the next notification and selects UTF-8 unless its byte sequence
 * is invalid, in which case it falls back to GB18030.
 */
class BleTextDecoder(
    private val fallbackCharset: Charset = Charset.forName("GB18030")
) {
    private var pendingBytes = ByteArray(0)
    private var detectedCharset: Charset? = null

    val charsetName: String
        get() = detectedCharset?.name() ?: "auto"

    fun decode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""

        val data = if (pendingBytes.isEmpty()) {
            bytes
        } else {
            pendingBytes + bytes
        }

        if (detectedCharset == null && data.all { (it.toInt() and 0xFF) < 0x80 }) {
            return data.toString(Charsets.US_ASCII)
        }

        val charset = detectedCharset ?: when (probeUtf8(data)) {
            Utf8Probe.INCOMPLETE -> {
                pendingBytes = data
                return ""
            }

            Utf8Probe.INVALID -> fallbackCharset
            Utf8Probe.VALID -> Charsets.UTF_8
        }.also { detectedCharset = it }

        return decodeIncrementally(data, charset)
    }

    fun reset() {
        pendingBytes = ByteArray(0)
        detectedCharset = null
    }

    private fun probeUtf8(data: ByteArray): Utf8Probe {
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val output = CharBuffer.allocate(data.size * 2 + 8)
        val input = ByteBuffer.wrap(data)

        return try {
            val result = decoder.decode(input, output, false)
            when {
                result.isError -> Utf8Probe.INVALID
                input.hasRemaining() -> Utf8Probe.INCOMPLETE
                else -> Utf8Probe.VALID
            }
        } catch (_: CharacterCodingException) {
            Utf8Probe.INVALID
        }
    }

    private fun decodeIncrementally(data: ByteArray, charset: Charset): String {
        val decoder = charset.newDecoder()
            .onMalformedInput(CodingErrorAction.REPLACE)
            .onUnmappableCharacter(CodingErrorAction.REPLACE)
        val output = CharBuffer.allocate(data.size * 2 + 8)
        val input = ByteBuffer.wrap(data)

        val result: java.nio.charset.CoderResult = try {
            decoder.decode(input, output, false)
        } catch (_: CharacterCodingException) {
            pendingBytes = ByteArray(0)
            return ""
        }

        pendingBytes = if (result.isError) {
            ByteArray(0)
        } else {
            data.copyOfRange(input.position(), data.size)
        }
        output.flip()
        return output.toString()
    }

    private enum class Utf8Probe {
        VALID,
        INCOMPLETE,
        INVALID
    }
}
