package org.inkfollowpoint.companion

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.Normalizer
import java.util.Locale
import java.util.UUID
import java.util.zip.CRC32

/** Phone to reader protocol, see docs/protocol.md and docs/timetable-format.md. */
object Protocol {
    val SERVICE_UUID: UUID = UUID.fromString("6e770001-b24d-478c-b179-a619d9e01d94")
    val STATE_UUID: UUID = UUID.fromString("6e770002-b24d-478c-b179-a619d9e01d94")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private const val VERSION: Byte = 1
    const val STATE_SIZE = 16

    /** NFC, lower case, then only letters (L*) and decimal digits (Nd); the converter does the same. */
    fun normalizeTitle(title: String): String {
        val lower = Normalizer.normalize(title, Normalizer.Form.NFC).lowercase(Locale.ROOT)
        val out = StringBuilder(lower.length)
        lower.codePoints().forEach { cp ->
            if (Character.isLetter(cp) || Character.getType(cp) == Character.DECIMAL_DIGIT_NUMBER.toInt()) {
                out.appendCodePoint(cp)
            }
        }
        return out.toString()
    }

    fun bookId(title: String): Long {
        val crc = CRC32()
        crc.update(normalizeTitle(title).toByteArray(Charsets.UTF_8))
        return crc.value
    }

    /** CRC-16/CCITT-FALSE of the audio file name without folders. */
    fun trackKey(mediaId: String): Int {
        val name = percentDecode(mediaId.substringBefore('#').substringBefore('?')).substringAfterLast('/')
        return crc16(name.toByteArray(Charsets.UTF_8))
    }

    fun crc16(data: ByteArray): Int {
        var crc = 0xFFFF
        for (b in data) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1
                crc = crc and 0xFFFF
            }
        }
        return crc
    }

    /** %XX decoding as in Python's urllib.parse.unquote; '+' stays '+'. */
    fun percentDecode(s: String): String {
        if ('%' !in s) return s
        val bytes = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length && s[i + 1].isHexDigit() && s[i + 2].isHexDigit()) {
                bytes.write(s.substring(i + 1, i + 3).toInt(16))
                i += 3
            } else {
                bytes.write(c.toString().toByteArray(Charsets.UTF_8))
                i += 1
            }
        }
        return bytes.toString(Charsets.UTF_8.name())
    }

    private fun Char.isHexDigit() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    data class State(
        val playing: Boolean,
        val seeked: Boolean,
        val bookId: Long,
        val trackKey: Int,
        val positionMs: Long,
        val speed: Float,
        val seq: Int,
        /** How the reader marks the spoken text: 0 underline, 1 margin bar, 2 frame, 3 gray, 4 off. */
        val markStyle: Int = 0,
        /** Mark a few words around the voice, not the whole sentence. */
        val shortMark: Boolean = false,
    )

    fun encode(s: State): ByteArray {
        val flags = (if (s.playing) 0x01 else 0) or (if (s.seeked) 0x02 else 0) or
            ((s.markStyle and 0x07) shl 2) or (if (s.shortMark) 0x20 else 0)
        val speed = (s.speed * 1000f).toInt().coerceIn(1, 65535)
        return ByteBuffer.allocate(STATE_SIZE).order(ByteOrder.LITTLE_ENDIAN)
            .put(VERSION)
            .put(flags.toByte())
            .putInt(s.bookId.toInt())
            .putShort(s.trackKey.toShort())
            .putInt(s.positionMs.coerceIn(0, 0xFFFFFFFFL).toInt())
            .putShort(speed.toShort())
            .putShort(s.seq.toShort())
            .array()
    }
}
