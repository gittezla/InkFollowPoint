package org.inkfollowpoint.companion

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** Same check values as the converter's Python tests, so phone and reader compute identical keys. */
class ProtocolTest {

    @Test
    fun crc16CheckValue() {
        assertEquals(0x29B1, Protocol.crc16("123456789".toByteArray()))
    }

    @Test
    fun bookIdMatchesConverter() {
        assertEquals(0x5209C9F3L, Protocol.bookId("The strange case of Dr. Jekyll and Mr. Hyde"))
    }

    @Test
    fun normalizeKeepsOnlyLettersAndDecimalDigits() {
        assertEquals("drjekyll2", Protocol.normalizeTitle("Dr. Jekyll (2)!"))
        assertEquals("part", Protocol.normalizeTitle("Part Ⅳ ²"))
        assertEquals("größe", Protocol.normalizeTitle("Größe"))
    }

    @Test
    fun trackKeyUsesDecodedBaseName() {
        val expected = Protocol.crc16("00001-00001.mp3".toByteArray())
        assertEquals(expected, Protocol.trackKey("Audio/00001-00001.mp3"))
        assertEquals(expected, Protocol.trackKey("00001-00001.mp3#t=10"))
        assertEquals(Protocol.crc16("My Book.mp3".toByteArray()), Protocol.trackKey("OEBPS/Audio/My%20Book.mp3"))
    }

    @Test
    fun encodeIsLittleEndianSixteenBytes() {
        val bytes = Protocol.encode(
            Protocol.State(
                playing = true,
                seeked = false,
                bookId = 0x5209C9F3L,
                trackKey = 0x29B1,
                positionMs = 123_456,
                speed = 1.25f,
                seq = 7,
            ),
        )
        val expected = intArrayOf(
            0x01, 0x01, 0xF3, 0xC9, 0x09, 0x52, 0xB1, 0x29,
            0x40, 0xE2, 0x01, 0x00, 0xE2, 0x04, 0x07, 0x00,
        ).map { it.toByte() }.toByteArray()
        assertArrayEquals(expected, bytes)
    }

    @Test
    fun markChoiceTravelsInTheFlags() {
        // Style in bits 2 to 4, short mark in bit 5; an app that does not know them sends 0, the underlined sentence.
        val frameShort = Protocol.encode(Protocol.State(true, false, 0, 0, 0, 1f, 0, markStyle = 2, shortMark = true))
        assertEquals(0x01 or (2 shl 2) or 0x20, frameShort[1].toInt())
        val off = Protocol.encode(Protocol.State(false, false, 0, 0, 0, 1f, 0, markStyle = 4))
        assertEquals(4 shl 2, off[1].toInt())
    }

    @Test
    fun seekFlagIsBitOne() {
        val bytes = Protocol.encode(Protocol.State(false, true, 0, 0, 0, 1f, 0))
        assertEquals(0x02, bytes[1].toInt())
    }
}
