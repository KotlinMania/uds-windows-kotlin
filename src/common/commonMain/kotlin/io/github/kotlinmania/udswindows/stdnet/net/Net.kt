// port-lint: source stdnet/net.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet.net

import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.intrinsics.KmForgettableResource
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.forget
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.rustlang.std.sync.nonpoison.rwlock.RwLock
import io.github.kotlinmania.tempfile.tempdir
import io.github.kotlinmania.udswindows.stdnet.AsRawSocket
import io.github.kotlinmania.udswindows.stdnet.AsSocket
import io.github.kotlinmania.udswindows.stdnet.BorrowedSocket
import io.github.kotlinmania.udswindows.stdnet.ErrorKind
import io.github.kotlinmania.udswindows.stdnet.FromRawSocket
import io.github.kotlinmania.udswindows.stdnet.IntoRawSocket
import io.github.kotlinmania.udswindows.stdnet.IoError
import io.github.kotlinmania.udswindows.stdnet.IoResult
import io.github.kotlinmania.udswindows.stdnet.Path
import io.github.kotlinmania.udswindows.stdnet.RawSocket
import io.github.kotlinmania.udswindows.stdnet.Read
import io.github.kotlinmania.udswindows.stdnet.SO_RCVTIMEO
import io.github.kotlinmania.udswindows.stdnet.SO_SNDTIMEO
import io.github.kotlinmania.udswindows.stdnet.Shutdown
import io.github.kotlinmania.udswindows.stdnet.SockaddrUn
import io.github.kotlinmania.udswindows.stdnet.SocketAddr
import io.github.kotlinmania.udswindows.stdnet.Write
import io.github.kotlinmania.udswindows.stdnet.cvt
import io.github.kotlinmania.udswindows.stdnet.ext.AcceptAddrsBuf
import io.github.kotlinmania.udswindows.stdnet.ext.UnixListenerExt
import io.github.kotlinmania.udswindows.stdnet.ext.UnixStreamExt
import io.github.kotlinmania.udswindows.stdnet.ext.connectOverlapped
import io.github.kotlinmania.udswindows.stdnet.ext.listenerAcceptCompleteImpl
import io.github.kotlinmania.udswindows.stdnet.ext.listenerAcceptOverlappedImpl
import io.github.kotlinmania.udswindows.stdnet.ext.result
import io.github.kotlinmania.udswindows.stdnet.ext.streamConnectCompleteImpl
import io.github.kotlinmania.udswindows.stdnet.ext.streamReadOverlappedImpl
import io.github.kotlinmania.udswindows.stdnet.ext.streamWriteOverlappedImpl
import io.github.kotlinmania.udswindows.stdnet.fromSockaddrUn
import io.github.kotlinmania.udswindows.stdnet.sockaddrUn
import io.github.kotlinmania.udswindows.stdnet.socket.Socket
import io.github.kotlinmania.udswindows.stdnet.socket.init
import io.github.kotlinmania.udswindows.stdnet.spawnThread
import io.github.kotlinmania.udswindows.stdnet.winsockBind
import io.github.kotlinmania.udswindows.stdnet.winsockConnect
import io.github.kotlinmania.udswindows.stdnet.winsockGetpeername
import io.github.kotlinmania.udswindows.stdnet.winsockGetsockname
import io.github.kotlinmania.udswindows.stdnet.winsockListen

/**
 * A Unix stream socket.
 */
public open class UnixStream(
    public var value: Socket,
) : Read,
    Write,
    AsSocket,
    AsRawSocket,
    IntoRawSocket,
    UnixStreamExt,
    KmForgettableResource,
    AutoCloseable {
    public override fun disarmCleaner() {
        value.disarmCleaner()
    }

    public override fun close() {
        value.close()
    }

    public open fun fmt(fmt: StringBuilder) {
        val builder = DebugStruct(fmt, "UnixStream")
        builder.field("socket", value.asRawSocket())
        val local = localAddr()
        if (local is Result.Ok<*, *>) {
            builder.field("local", local.okValue())
        }
        val peer = peerAddr()
        if (peer is Result.Ok<*, *>) {
            builder.field("peer", peer.okValue())
        }
        builder.finish()
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    /**
     * Creates a new independently owned handle to the underlying socket.
     */
    public open fun tryClone(): IoResult<UnixStream> = value.duplicate().map { UnixStream(it) }

    /**
     * Returns the socket address of the local half of this connection.
     */
    public open fun localAddr(): IoResult<SocketAddr> =
        SocketAddr.new { addr, len -> winsockGetsockname(value.asRawSocket(), addr, len) }

    /**
     * Returns the socket address of the remote half of this connection.
     */
    public open fun peerAddr(): IoResult<SocketAddr> =
        SocketAddr.new { addr, len -> winsockGetpeername(value.asRawSocket(), addr, len) }

    /**
     * Moves the socket into or out of nonblocking mode.
     */
    public open fun setNonblocking(nonblocking: Boolean): IoResult<Unit> = value.setNonblocking(nonblocking)

    /**
     * Returns the value of the `SO_ERROR` option.
     */
    public open fun takeError(): IoResult<IoError?> = value.takeError()

    /**
     * Shuts down the read, write, or both halves of this connection.
     */
    public open fun shutdown(how: Shutdown): IoResult<Unit> = value.shutdown(how)

    /**
     * Sets the read timeout to the timeout specified.
     */
    public open fun setReadTimeout(dur: Duration?): IoResult<Unit> = value.setTimeout(dur, SO_RCVTIMEO)

    /**
     * Sets the write timeout to the timeout specified.
     */
    public open fun setWriteTimeout(dur: Duration?): IoResult<Unit> = value.setTimeout(dur, SO_SNDTIMEO)

    /**
     * Returns the read timeout of this socket.
     */
    public open fun readTimeout(): IoResult<Duration?> = value.timeout(SO_RCVTIMEO)

    /**
     * Returns the write timeout of this socket.
     */
    public open fun writeTimeout(): IoResult<Duration?> = value.timeout(SO_SNDTIMEO)

    public override fun read(buf: MutableList<UByte>): IoResult<Int> = value.read(buf)

    public override fun write(buf: List<UByte>): IoResult<Int> = value.write(buf)

    public override fun flush(): IoResult<Unit> = Result.Ok(Unit)

    public override fun asSocket(): BorrowedSocket = value.asSocket()

    public override fun asRawSocket(): RawSocket = value.asRawSocket()

    public override fun intoRawSocket(): RawSocket {
        val ret = value.asRawSocket()
        forget(this)
        return ret
    }

    public override fun readOverlapped(
        buf: MutableList<UByte>,
        overlapped: MutPtr,
    ): IoResult<Int?> = streamReadOverlappedImpl(asRawSocket(), buf, overlapped)

    public override fun writeOverlapped(
        buf: List<UByte>,
        overlapped: MutPtr,
    ): IoResult<Int?> = streamWriteOverlappedImpl(asRawSocket(), buf, overlapped)

    public override fun connectOverlapped(
        addr: SocketAddr,
        buf: List<UByte>,
        overlapped: MutPtr,
    ): IoResult<Int?> = connectOverlapped(asRawSocket(), addr, buf, overlapped)

    public override fun connectComplete(): IoResult<Unit> = streamConnectCompleteImpl(asRawSocket())

    public override fun result(overlapped: MutPtr): IoResult<Pair<Int, UInt>> = result(asRawSocket(), overlapped)

    public companion object : FromRawSocket<UnixStream> {
        /**
         * Connects to the socket named by [path].
         */
        public fun connect(path: Path): IoResult<UnixStream> {
            init()

            fun inner(targetPath: Path): IoResult<UnixStream> {
                val sock =
                    when (val sockRes = Socket.new()) {
                        is Result.Ok<*, *> -> sockRes.okValue()
                        is Result.Err<*, *> -> return Result.Err(sockRes.errValue())
                    }
                val (addr, len) =
                    when (val addrRes = sockaddrUn(targetPath)) {
                        is Result.Ok<*, *> -> addrRes.okValue()
                        is Result.Err<*, *> -> {
                            sock.close()
                            return Result.Err(addrRes.errValue())
                        }
                    }
                val addrLocal = AddressableLocal(addr, SockaddrUn.LAYOUT)
                return when (val connRes = cvt(winsockConnect(sock.asRawSocket(), addrLocal.asConstPtr(), len))) {
                    is Result.Ok<*, *> -> Result.Ok(UnixStream(sock))
                    is Result.Err<*, *> -> {
                        sock.close()
                        Result.Err(connRes.errValue())
                    }
                }
            }

            return inner(path)
        }

        public fun connect(path: String): IoResult<UnixStream> = connect(Path.new(path))

        public fun pair(): IoResult<Pair<UnixStream, UnixStream>> {
            val dir =
                tempdir().getOrElse { err ->
                    return Result.Err(IoError.new(ErrorKind.Other, err.message ?: "tempdir failed"))
                }
            try {
                val filePath = Path.new(dir.path()).join("socket")
                val acceptedHolder: RwLock<IoResult<UnixStream>?> = RwLock.new(null)
                val ul =
                    when (val bindRes = UnixListener.bind(filePath)) {
                        is Result.Ok<*, *> -> bindRes.okValue()
                        is Result.Err<*, *> -> return Result.Err(bindRes.errValue())
                    }
                try {
                    val server =
                        spawnThread {
                            val accepted = ul.accept().map { it.first }
                            acceptedHolder.write().use { guard ->
                                guard.set(accepted)
                            }
                        }
                    val stream1 =
                        when (val connRes = connect(filePath)) {
                            is Result.Ok<*, *> -> connRes.okValue()
                            is Result.Err<*, *> -> return Result.Err(connRes.errValue())
                        }
                    if (server.join().isErr()) {
                        stream1.close()
                        return Result.Err(IoError.from(ErrorKind.ConnectionRefused))
                    }
                    val stored =
                        acceptedHolder.write().use { guard ->
                            val prev = guard.value
                            guard.set(null)
                            prev
                        } ?: run {
                            stream1.close()
                            return Result.Err(IoError.from(ErrorKind.ConnectionRefused))
                        }
                    val stream0 =
                        when (stored) {
                            is Result.Ok<*, *> -> stored.okValue()
                            is Result.Err<*, *> -> {
                                stream1.close()
                                return Result.Err(stored.errValue())
                            }
                        }
                    return Result.Ok(Pair(stream0, stream1))
                } finally {
                    ul.close()
                }
            } finally {
                dir.close()
            }
        }

        public override fun fromRawSocket(sock: RawSocket): UnixStream = UnixStream(Socket.fromRawSocket(sock))
    }
}

/**
 * A Unix domain socket server.
 */
public open class UnixListener(
    public var value: Socket,
) : AsRawSocket,
    IntoRawSocket,
    UnixListenerExt,
    Iterable<IoResult<UnixStream>>,
    KmForgettableResource,
    AutoCloseable {
    public override fun disarmCleaner() {
        value.disarmCleaner()
    }

    public override fun close() {
        value.close()
    }

    public open fun fmt(fmt: StringBuilder) {
        val builder = DebugStruct(fmt, "UnixListener")
        builder.field("socket", value.asRawSocket())
        val local = localAddr()
        if (local is Result.Ok<*, *>) {
            builder.field("local", local.okValue())
        }
        builder.finish()
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    /**
     * Accepts a new incoming connection to this listener.
     */
    public open fun accept(): IoResult<Pair<UnixStream, SocketAddr>> {
        val storageLocal = AddressableLocal(SockaddrUn(), SockaddrUn.LAYOUT)
        val lenLocal = AddressableLocal(sizeOf(SockaddrUn.LAYOUT), PrimitiveLayouts.I32)
        val sock =
            when (val accRes = value.accept(storageLocal.asMutPtr(), lenLocal.asMutPtr())) {
                is Result.Ok<*, *> -> accRes.okValue()
                is Result.Err<*, *> -> return Result.Err(accRes.errValue())
            }
        val outStorage by storageLocal
        val outLen by lenLocal
        val addr =
            when (val addrRes = fromSockaddrUn(outStorage, outLen)) {
                is Result.Ok<*, *> -> addrRes.okValue()
                is Result.Err<*, *> -> {
                    sock.close()
                    return Result.Err(addrRes.errValue())
                }
            }
        return Result.Ok(Pair(UnixStream(sock), addr))
    }

    /**
     * Creates a new independently owned handle to the underlying socket.
     */
    public open fun tryClone(): IoResult<UnixListener> = value.duplicate().map { UnixListener(it) }

    /**
     * Returns the local socket address of this listener.
     */
    public open fun localAddr(): IoResult<SocketAddr> =
        SocketAddr.new { addr, len -> winsockGetsockname(value.asRawSocket(), addr, len) }

    /**
     * Moves the socket into or out of nonblocking mode.
     */
    public open fun setNonblocking(nonblocking: Boolean): IoResult<Unit> = value.setNonblocking(nonblocking)

    /**
     * Returns the value of the `SO_ERROR` option.
     */
    public open fun takeError(): IoResult<IoError?> = value.takeError()

    /**
     * Returns an iterator over incoming connections.
     */
    public open fun incoming(): Incoming = Incoming(this)

    public open fun intoIter(): Incoming = incoming()

    public override fun iterator(): Iterator<IoResult<UnixStream>> = incoming()

    public override fun asRawSocket(): RawSocket = value.asRawSocket()

    public override fun intoRawSocket(): RawSocket {
        val ret = value.asRawSocket()
        forget(this)
        return ret
    }

    public override fun acceptOverlapped(
        socket: UnixStream,
        addrs: AcceptAddrsBuf,
        overlapped: MutPtr,
    ): IoResult<Boolean> = listenerAcceptOverlappedImpl(asRawSocket(), socket.asRawSocket(), addrs, overlapped)

    public override fun acceptComplete(socket: UnixStream): IoResult<Unit> =
        listenerAcceptCompleteImpl(asRawSocket(), socket.asRawSocket())

    public override fun result(overlapped: MutPtr): IoResult<Pair<Int, UInt>> = result(asRawSocket(), overlapped)

    public companion object : FromRawSocket<UnixListener> {
        /**
         * Creates a new [UnixListener] bound to the specified socket.
         */
        public fun bind(path: Path): IoResult<UnixListener> {
            init()

            fun inner(targetPath: Path): IoResult<UnixListener> {
                val sock =
                    when (val sockRes = Socket.new()) {
                        is Result.Ok<*, *> -> sockRes.okValue()
                        is Result.Err<*, *> -> return Result.Err(sockRes.errValue())
                    }
                val (addr, len) =
                    when (val addrRes = sockaddrUn(targetPath)) {
                        is Result.Ok<*, *> -> addrRes.okValue()
                        is Result.Err<*, *> -> {
                            sock.close()
                            return Result.Err(addrRes.errValue())
                        }
                    }
                val addrLocal = AddressableLocal(addr, SockaddrUn.LAYOUT)
                when (val bindRes = cvt(winsockBind(sock.asRawSocket(), addrLocal.asConstPtr(), len))) {
                    is Result.Ok<*, *> -> bindRes.okValue()
                    is Result.Err<*, *> -> {
                        sock.close()
                        return Result.Err(bindRes.errValue())
                    }
                }
                return when (val listenRes = cvt(winsockListen(sock.asRawSocket(), 128))) {
                    is Result.Ok<*, *> -> Result.Ok(UnixListener(sock))
                    is Result.Err<*, *> -> {
                        sock.close()
                        Result.Err(listenRes.errValue())
                    }
                }
            }

            return inner(path)
        }

        public fun bind(path: String): IoResult<UnixListener> = bind(Path.new(path))

        public override fun fromRawSocket(sock: RawSocket): UnixListener = UnixListener(Socket.fromRawSocket(sock))
    }
}

/**
 * An iterator over incoming connections to a [UnixListener].
 */
public open class Incoming(
    public val listener: UnixListener,
) : Iterator<IoResult<UnixStream>> {
    public override fun hasNext(): Boolean = true

    public override fun next(): IoResult<UnixStream> {
        if (!hasNext()) {
            throw NoSuchElementException()
        }
        return listener.accept().map { it.first }
    }

    public open fun sizeHint(): Pair<Int, Int?> = Pair(Int.MAX_VALUE, null)

    public open fun fmt(fmt: StringBuilder) {
        DebugStruct(fmt, "Incoming")
            .field("listener", listener)
            .finish()
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }
}
