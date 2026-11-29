// port-lint: tests stdnet/net.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet.net

import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.tempfile.dir.TempDir
import io.github.kotlinmania.tempfile.tempdir
import io.github.kotlinmania.udswindows.stdnet.ErrorKind
import io.github.kotlinmania.udswindows.stdnet.INVALID_SOCKET
import io.github.kotlinmania.udswindows.stdnet.IoError
import io.github.kotlinmania.udswindows.stdnet.IoResult
import io.github.kotlinmania.udswindows.stdnet.OwnedSocket
import io.github.kotlinmania.udswindows.stdnet.Path
import io.github.kotlinmania.udswindows.stdnet.PathBuf
import io.github.kotlinmania.udswindows.stdnet.Shutdown
import io.github.kotlinmania.udswindows.stdnet.fromPath
import io.github.kotlinmania.udswindows.stdnet.hasKernelAfUnixHost
import io.github.kotlinmania.udswindows.stdnet.socket.Socket
import io.github.kotlinmania.udswindows.stdnet.socket.fromOwnedSocket
import io.github.kotlinmania.udswindows.stdnet.socket.init
import io.github.kotlinmania.udswindows.stdnet.spawnThread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

public class NetTest {
    private fun <T> orPanic(res: IoResult<T>): T =
        when (res) {
            is Result.Ok<*, *> -> res.okValue()
            is Result.Err<*, *> -> error("${res.errValue()}")
        }

    private fun tmpdir(): IoResult<Pair<TempDir, PathBuf>> {
        val dir =
            tempdir().getOrElse { err ->
                return Result.Err(IoError.new(ErrorKind.Other, err.message ?: "tempdir failed"))
            }
        val path = Path.new(dir.path()).join("sock")
        return Result.Ok(Pair(dir, path))
    }

    @Test
    public fun basic() {
        if (!hasKernelAfUnixHost()) {
            val res = UnixStream.connect("/tmp/unsupported_browser_af_unix.sock")
            assertTrue(res.isErr())
            assertEquals(ErrorKind.Unsupported, res.unwrapErr().kind())
            return
        }
        val (dir, socketPath) = orPanic(tmpdir())
        try {
            val msg1 = "hello".encodeToByteArray().map { it.toUByte() }
            val msg2 = "world!".encodeToByteArray().map { it.toUByte() }

            val listener = orPanic(UnixListener.bind(socketPath))
            try {
                val thread =
                    spawnThread {
                        val serverStream = orPanic(listener.accept()).first
                        try {
                            val buf = MutableList(5) { 0u.toUByte() }
                            orPanic(serverStream.readExact(buf))
                            assertEquals(msg1, buf)
                            orPanic(serverStream.writeAll(msg2))
                        } finally {
                            serverStream.close()
                        }
                    }

                val stream = orPanic(UnixStream.connect(socketPath))
                try {
                    assertEquals(
                        socketPath,
                        orPanic(stream.peerAddr()).asPathname(),
                    )
                    orPanic(stream.writeAll(msg1))
                    val buf = mutableListOf<UByte>()
                    orPanic(stream.readToEnd(buf))
                    assertEquals(msg2, buf)
                } finally {
                    stream.close()
                }

                assertTrue(thread.join().isOk())
            } finally {
                listener.close()
            }
        } finally {
            dir.close()
        }
    }

    @Test
    public fun tryClone() {
        if (!hasKernelAfUnixHost()) {
            assertTrue(UnixListener.bind("/tmp/unsupported_browser_af_unix.sock").isErr())
            return
        }
        val (dir, socketPath) = orPanic(tmpdir())
        try {
            val msg1 = "hello".encodeToByteArray().map { it.toUByte() }
            val msg2 = "world".encodeToByteArray().map { it.toUByte() }

            val listener = orPanic(UnixListener.bind(socketPath))
            try {
                val thread =
                    spawnThread {
                        val serverStream = orPanic(listener.accept()).first
                        try {
                            orPanic(serverStream.writeAll(msg1))
                            orPanic(serverStream.writeAll(msg2))
                        } finally {
                            serverStream.close()
                        }
                    }

                val stream = orPanic(UnixStream.connect(socketPath))
                val stream2 = orPanic(stream.tryClone())
                try {
                    assertEquals(
                        socketPath,
                        orPanic(stream2.peerAddr()).asPathname(),
                    )

                    val buf = MutableList(5) { 0u.toUByte() }
                    orPanic(stream.readExact(buf))
                    assertEquals(msg1, buf)
                    orPanic(stream2.readExact(buf))
                    assertEquals(msg2, buf)
                } finally {
                    stream2.close()
                    stream.close()
                }

                assertTrue(thread.join().isOk())
            } finally {
                listener.close()
            }
        } finally {
            dir.close()
        }
    }

    @Test
    public fun iter() {
        if (!hasKernelAfUnixHost()) {
            assertTrue(UnixListener.bind("/tmp/unsupported_browser_af_unix.sock").isErr())
            return
        }
        val (dir, socketPath) = orPanic(tmpdir())
        try {
            val listener = orPanic(UnixListener.bind(socketPath))
            try {
                val thread =
                    spawnThread {
                        for (item in listener.incoming().asSequence().take(2)) {
                            val serverStream = orPanic(item)
                            try {
                                val buf = MutableList(1) { 0u.toUByte() }
                                orPanic(serverStream.readExact(buf))
                                assertEquals(42u.toUByte(), buf[0])
                            } finally {
                                serverStream.close()
                            }
                        }
                    }

                repeat(2) {
                    val client = orPanic(UnixStream.connect(socketPath))
                    try {
                        orPanic(client.writeAll(listOf(42u.toUByte())))
                    } finally {
                        client.close()
                    }
                }

                assertTrue(thread.join().isOk())
            } finally {
                listener.close()
            }
        } finally {
            dir.close()
        }
    }

    @Test
    public fun longPath() {
        val longLeaf =
            "asdfasdfasdfasdfasdfasdfasdfasdfasdfasdfasdfasdfasdfasdfasdfa" +
                "sasdfasdfasdasdfasdfasdfadfasdfasdfasdfasdfasdf"
        assertEquals(ErrorKind.InvalidInput, fromPath(longLeaf).unwrapErr().kind())
        if (!hasKernelAfUnixHost()) {
            return
        }
        val dir = tempdir().getOrThrow()
        try {
            val socketPath = Path.new(dir.path()).join(longLeaf)
            val connectRes = UnixStream.connect(socketPath)
            assertTrue(connectRes.isErr())
            assertEquals(ErrorKind.InvalidInput, connectRes.unwrapErr().kind())

            val bindRes = UnixListener.bind(socketPath)
            assertTrue(bindRes.isErr())
            assertEquals(ErrorKind.InvalidInput, bindRes.unwrapErr().kind())
        } finally {
            dir.close()
        }
    }

    @Test
    public fun abstractNamespaceNotAllowed() {
        val nulPath = charArrayOf('\u0000', 'a', 's', 'd', 'f').concatToString()
        assertTrue(fromPath(nulPath).isErr())
        assertTrue(UnixStream.connect(nulPath).isErr())
        assertTrue(UnixListener.bind(nulPath).isErr())
    }

    @Test
    public fun pairAndShutdown() {
        if (!hasKernelAfUnixHost()) {
            assertTrue(UnixStream.pair().isErr())
            return
        }
        val (a, b) = orPanic(UnixStream.pair())
        try {
            orPanic(a.writeAllBytes("ping".encodeToByteArray()))
            orPanic(a.shutdown(Shutdown.Write))
            val received = StringBuilder()
            val count = orPanic(b.readToString(received))
            assertEquals(4, count)
            assertEquals("ping", received.toString())
            orPanic(b.flush())
        } finally {
            a.close()
            b.close()
        }
    }

    @Test
    public fun timeoutsNonblockingAndFormatting() {
        if (!hasKernelAfUnixHost()) {
            return
        }
        val (dir, socketPath) = orPanic(tmpdir())
        try {
            val listener = orPanic(UnixListener.bind(socketPath))
            val listenerClone = orPanic(listener.tryClone())
            try {
                assertEquals(socketPath, orPanic(listener.localAddr()).asPathname())
                assertNull(orPanic(listener.takeError()))
                assertEquals(Pair(Int.MAX_VALUE, null), listener.incoming().sizeHint())
                assertTrue(listener.toString().contains("UnixListener"))
                assertTrue(listener.incoming().toString().contains("Incoming"))

                orPanic(listener.setNonblocking(true))
                val emptyAccept = listener.accept()
                assertTrue(emptyAccept.isErr())
                assertEquals(ErrorKind.WouldBlock, emptyAccept.unwrapErr().kind())
                orPanic(listener.setNonblocking(false))

                val client = orPanic(UnixStream.connect(socketPath))
                val (server, _) = orPanic(listenerClone.accept())
                try {
                    assertTrue(client.toString().contains("UnixStream"))
                    assertNull(orPanic(client.takeError()))
                    assertNull(orPanic(client.readTimeout()))
                    assertNull(orPanic(client.writeTimeout()))

                    val zeroTimeout = client.setReadTimeout(Duration.new(0uL, 0u))
                    assertTrue(zeroTimeout.isErr())
                    assertEquals(ErrorKind.InvalidInput, zeroTimeout.unwrapErr().kind())

                    val fiftyMs = Duration.fromMillis(50uL)
                    orPanic(client.setReadTimeout(fiftyMs))
                    orPanic(client.setWriteTimeout(fiftyMs))
                    assertNotNull(orPanic(client.readTimeout()))
                    assertNotNull(orPanic(client.writeTimeout()))

                    orPanic(client.setReadTimeout(null))
                    orPanic(client.setWriteTimeout(null))
                    assertNull(orPanic(client.readTimeout()))
                    assertNull(orPanic(client.writeTimeout()))
                } finally {
                    server.close()
                    client.close()
                }
            } finally {
                listenerClone.close()
                listener.close()
            }
        } finally {
            dir.close()
        }
    }

    @Test
    public fun rawSocketAndOwnedSocketConversions() {
        if (!hasKernelAfUnixHost()) {
            return
        }
        init()
        val sock = orPanic(Socket.new())
        val raw = sock.asRawSocket()
        assertNotEquals(INVALID_SOCKET, raw)
        assertEquals(raw, sock.asSocket().asRawSocket())

        val owned: OwnedSocket = fromOwnedSocket(sock)
        assertTrue(sock.isClosed())
        assertEquals(raw, owned.asRawSocket())

        val roundTripped = Socket.from(owned)
        assertEquals(raw, roundTripped.asRawSocket())

        val stream = UnixStream.fromRawSocket(roundTripped.intoRawSocket())
        assertEquals(raw, stream.asRawSocket())
        assertEquals(raw, stream.asSocket().asRawSocket())
        stream.close()
    }
}
