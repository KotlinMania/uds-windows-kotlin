@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.tempfile.tempdir
import io.github.kotlinmania.udswindows.stdnet.ext.AcceptAddrsBuf
import io.github.kotlinmania.udswindows.stdnet.ext.Overlapped
import io.github.kotlinmania.udswindows.stdnet.ext.netIntFromBeInt
import io.github.kotlinmania.udswindows.stdnet.ext.netIntFromBeUShort
import io.github.kotlinmania.udswindows.stdnet.ext.netIntToBe
import io.github.kotlinmania.udswindows.stdnet.net.UnixListener
import io.github.kotlinmania.udswindows.stdnet.net.UnixStream
import io.github.kotlinmania.udswindows.stdnet.socket.Socket
import io.github.kotlinmania.udswindows.stdnet.socket.init
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

public class ExtTest {
    @Test
    public fun overlappedConnectAcceptReadWriteAndParseAddrs() {
        if (!hasKernelAfUnixHost()) {
            return
        }
        init()
        val dir = tempdir().getOrThrow()
        try {
            val socketPath = Path.new(dir.path()).join("ovl_sock")
            val targetAddr = fromPath(socketPath).unwrap()
            val listener = UnixListener.bind(socketPath).unwrap()
            val clientStream = UnixStream(Socket.new().unwrap())
            val acceptStream = UnixStream(Socket.new().unwrap())
            val addrsBuf = AcceptAddrsBuf.new()
            try {
                assertEquals(addrsBuf, AcceptAddrsBuf.default())

                val connectOvl = AddressableLocal(Overlapped.zeroed(), Overlapped.LAYOUT)
                val connectRes = clientStream.connectOverlapped(targetAddr, emptyList(), connectOvl.asMutPtr()).unwrap()
                if (connectRes == null) {
                    clientStream.result(connectOvl.asMutPtr()).unwrap()
                }
                clientStream.connectComplete().unwrap()

                val acceptOvl = AddressableLocal(Overlapped.zeroed(), Overlapped.LAYOUT)
                val acceptedNow = listener.acceptOverlapped(acceptStream, addrsBuf, acceptOvl.asMutPtr()).unwrap()
                if (!acceptedNow) {
                    listener.result(acceptOvl.asMutPtr()).unwrap()
                }
                listener.acceptComplete(acceptStream).unwrap()

                val parsed = addrsBuf.parse(listener).unwrap()
                val localParsed = parsed.local()
                assertNotNull(localParsed)
                assertEquals(socketPath, localParsed.asPathname())
                assertNotNull(parsed.remote())
                assertTrue(addrsBuf.toString().contains("AcceptAddrsBuf"))
                assertTrue(parsed.toString().contains("AcceptAddrsBuf"))

                val payload = "overlapped-hello".encodeToByteArray().map { it.toUByte() }
                val writeOvl = AddressableLocal(Overlapped.zeroed(), Overlapped.LAYOUT)
                val writtenNow = clientStream.writeOverlapped(payload, writeOvl.asMutPtr()).unwrap()
                val writtenCount = writtenNow ?: clientStream.result(writeOvl.asMutPtr()).unwrap().first
                assertEquals(payload.size, writtenCount)

                val recvBuf = MutableList(payload.size) { 0u.toUByte() }
                val readOvl = AddressableLocal(Overlapped.zeroed(), Overlapped.LAYOUT)
                val readNow = acceptStream.readOverlapped(recvBuf, readOvl.asMutPtr()).unwrap()
                val readCount = readNow ?: acceptStream.result(readOvl.asMutPtr()).unwrap().first
                assertEquals(payload.size, readCount)
                assertEquals(payload, recvBuf)
            } finally {
                addrsBuf.close()
                acceptStream.close()
                clientStream.close()
                listener.close()
            }
        } finally {
            dir.close()
        }
    }

    @Test
    public fun netIntBigEndianRoundTrip() {
        val port: UShort = 0x1234u
        assertEquals(port, netIntFromBeUShort(port.netIntToBe()))
        val seq = 0x01020304
        assertEquals(seq, netIntFromBeInt(seq.netIntToBe()))
    }
}
