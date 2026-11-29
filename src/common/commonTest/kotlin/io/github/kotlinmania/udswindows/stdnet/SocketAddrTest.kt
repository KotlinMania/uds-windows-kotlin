@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.udswindows.stdnet.socket.cvtZ
import io.github.kotlinmania.udswindows.stdnet.socket.dur2timeout
import io.github.kotlinmania.udswindows.stdnet.socket.isZero
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

public class SocketAddrTest {
    @Test
    public fun pathnameAddressRoundTrips() {
        val addr = fromPath("/tmp/sock").unwrap()

        assertFalse(addr.isUnnamed())
        assertEquals(Path.new("/tmp/sock"), addr.asPathname())
        assertEquals("\"/tmp/sock\" (pathname)", addr.toString())
        assertEquals(addr, addr.clone())
    }

    @Test
    public fun emptyPathIsUnnamed() {
        val addr = fromPath("").unwrap()

        assertTrue(addr.isUnnamed())
        assertNull(addr.asPathname())
        assertEquals("(unnamed)", addr.toString())
    }

    @Test
    public fun sockaddrLengthIncludesTrailingNullForPathnames() {
        val (un, len) = sockaddrUn("/tmp/sock").unwrap()

        assertEquals(sunPathOffset(un) + "/tmp/sock".encodeToByteArray().size + 1, len)
        assertTrue(un.toString().contains("sockaddr_un"))
    }

    @Test
    public fun interiorNullBytesAreRejected() {
        val badPath = "bad" + charArrayOf('\u0000').concatToString() + "path"
        val err = fromPath(badPath).unwrapErr()

        assertEquals(ErrorKind.InvalidInput, err.kind())
        assertEquals("paths may not contain interior null bytes", err.description())
    }

    @Test
    public fun sunPathLengthMustLeaveRoomForNullTerminator() {
        val err = fromPath("a".repeat(SUN_PATH_LEN)).unwrapErr()

        assertEquals(ErrorKind.InvalidInput, err.kind())
        assertEquals("path must be shorter than SUN_LEN", err.description())
    }

    @Test
    public fun unpairedSurrogatePathIsRejected() {
        val loneSurrogate = charArrayOf('\uD800').concatToString()
        val err = fromPath(Path.new(loneSurrogate)).unwrapErr()

        assertEquals(ErrorKind.InvalidInput, err.kind())
        assertEquals("path contains invalid characters", err.description())
    }

    @Test
    public fun nonUnixFamilyIsRejectedInFromSockaddrUn() {
        val badUn = SockaddrUn(sunFamily = 2u)
        val err = fromSockaddrUn(badUn, 16).unwrapErr()

        assertEquals(ErrorKind.InvalidInput, err.kind())
        assertEquals("file descriptor did not correspond to a Unix socket", err.description())
    }

    @Test
    public fun isMinusOneIsZeroAndCvtSentinels() {
        assertTrue((-1).toByte().isMinusOne())
        assertTrue((-1).toShort().isMinusOne())
        assertTrue((-1).isMinusOne())
        assertTrue((-1L).isMinusOne())
        assertFalse(0.isMinusOne())
        assertFalse(0xFFFFFFFFL.isMinusOne())

        assertTrue(0.toByte().isZero())
        assertTrue(0.toShort().isZero())
        assertTrue(0.isZero())
        assertTrue(0L.isZero())
        assertTrue(0u.toUByte().isZero())
        assertTrue(0u.toUShort().isZero())
        assertTrue(0u.isZero())
        assertTrue(0uL.isZero())

        assertEquals(42, cvt(42).unwrap())
        assertEquals(0, cvt(0).unwrap())
        assertEquals(0xFFFFFFFFL, cvt(0xFFFFFFFFL).unwrap())
        assertEquals(1, cvtZ(1).unwrap())

        wsaSetLastError(10060)
        val wsaErr = cvt(-1).unwrapErr()
        assertEquals(10060, wsaErr.rawOsError())
        assertEquals(ErrorKind.TimedOut, wsaErr.kind())

        wsaSetLastError(10022)
        val zeroErr = cvtZ(0).unwrapErr()
        assertEquals(10022, zeroErr.rawOsError())
        assertEquals(ErrorKind.InvalidInput, zeroErr.kind())
    }

    @Test
    public fun dur2timeoutRoundsUpSubmillisecondAndSaturates() {
        assertEquals(0u, dur2timeout(Duration.new(0uL, 0u)))
        assertEquals(1u, dur2timeout(Duration.new(0uL, 1u)))
        assertEquals(1u, dur2timeout(Duration.new(0uL, 1_000_000u)))
        assertEquals(2u, dur2timeout(Duration.new(0uL, 1_000_001u)))
        assertEquals(1500u, dur2timeout(Duration.new(1uL, 500_000_000u)))
        assertEquals(INFINITE, dur2timeout(Duration.new(UInt.MAX_VALUE.toULong(), 0u)))
    }

    @Test
    public fun asciiEscapedFormatsControlAndPrintableBytes() {
        val escaped = AsciiEscaped(listOf(0u, '\t'.code.toUByte(), 'A'.code.toUByte(), '"'.code.toUByte(), 0xFFu))
        assertEquals("\"\\x00\\tA\\\"\\xff\"", escaped.toString())
    }
}
