// port-lint: source stdnet/ext.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet.ext

import io.github.kotlinmania.rustlang.core.ffi.primitives.CInt
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.intrinsics.KmForgettableResource
import io.github.kotlinmania.rustlang.core.intrinsics.KmResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmAllocZeroed
import io.github.kotlinmania.rustlang.core.intrinsics.kmCompareBytes
import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU16
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU32
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU64
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU8
import io.github.kotlinmania.rustlang.core.intrinsics.kmRegisterResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU16
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU32
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU64
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU8
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.num.fromBeByte
import io.github.kotlinmania.rustlang.core.num.fromBeInt
import io.github.kotlinmania.rustlang.core.num.fromBeLong
import io.github.kotlinmania.rustlang.core.num.fromBeShort
import io.github.kotlinmania.rustlang.core.num.fromBeUByte
import io.github.kotlinmania.rustlang.core.num.fromBeUInt
import io.github.kotlinmania.rustlang.core.num.fromBeULong
import io.github.kotlinmania.rustlang.core.num.fromBeUShort
import io.github.kotlinmania.rustlang.core.num.toBe
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.sync.atomic.AtomicU64
import io.github.kotlinmania.rustlang.core.sync.atomic.Ordering
import io.github.kotlinmania.rustlang.core.sync.atomic.store
import io.github.kotlinmania.udswindows.stdnet.AF_UNIX
import io.github.kotlinmania.udswindows.stdnet.IoError
import io.github.kotlinmania.udswindows.stdnet.IoResult
import io.github.kotlinmania.udswindows.stdnet.RawSocket
import io.github.kotlinmania.udswindows.stdnet.SOCKET_ERROR
import io.github.kotlinmania.udswindows.stdnet.SOL_SOCKET
import io.github.kotlinmania.udswindows.stdnet.SockaddrUn
import io.github.kotlinmania.udswindows.stdnet.SocketAddr
import io.github.kotlinmania.udswindows.stdnet.WSA_IO_PENDING
import io.github.kotlinmania.udswindows.stdnet.fromSockaddrUn
import io.github.kotlinmania.udswindows.stdnet.net.UnixListener
import io.github.kotlinmania.udswindows.stdnet.net.UnixStream
import io.github.kotlinmania.udswindows.stdnet.sunPathOffset
import io.github.kotlinmania.udswindows.stdnet.winsockBind
import io.github.kotlinmania.udswindows.stdnet.winsockCallAcceptEx
import io.github.kotlinmania.udswindows.stdnet.winsockCallConnectEx
import io.github.kotlinmania.udswindows.stdnet.winsockCallGetAcceptExSockaddrs
import io.github.kotlinmania.udswindows.stdnet.winsockSetsockopt
import io.github.kotlinmania.udswindows.stdnet.winsockWsaGetOverlappedResult
import io.github.kotlinmania.udswindows.stdnet.winsockWsaIoctlExtensionPtr
import io.github.kotlinmania.udswindows.stdnet.winsockWsaRecv
import io.github.kotlinmania.udswindows.stdnet.winsockWsaSend
import io.github.kotlinmania.udswindows.stdnet.wsaGetLastError
import io.github.kotlinmania.winapi.shared.guiddef.GUID
import io.github.kotlinmania.winapi.shared.minwindef.FALSE
import io.github.kotlinmania.winapi.shared.minwindef.TRUE
import io.github.kotlinmania.udswindows.stdnet.cvt as cvtSocket

public const val SO_UPDATE_ACCEPT_CONTEXT: CInt = 0x700B
public const val SO_UPDATE_CONNECT_CONTEXT: CInt = 0x7010

public typealias ConnectEx = ULong
public typealias AcceptEx = ULong
public typealias GetAcceptExSockaddrs = ULong

public data class Overlapped(
    public var internal: ULong = 0uL,
    public var internalHigh: ULong = 0uL,
    public var offset: UInt = 0u,
    public var offsetHigh: UInt = 0u,
    public var hEvent: MutPtr = MutPtr(0L),
) {
    public companion object {
        public const val SIZE_BYTES: Long = 32L
        public const val ALIGN_BYTES: Long = 8L

        public fun zeroed(): Overlapped = Overlapped()

        public val LAYOUT: TypeLayout<Overlapped> =
            object : TypeLayout<Overlapped> {
                override val sizeBytes: Long = SIZE_BYTES
                override val alignBytes: Long = ALIGN_BYTES

                override fun readNative(addr: Long): Overlapped =
                    Overlapped(
                        internal = kmLoadU64(addr),
                        internalHigh = kmLoadU64(addr + 8L),
                        offset = kmLoadU32(addr + 16L),
                        offsetHigh = kmLoadU32(addr + 20L),
                        hEvent = MutPtr(kmLoadU64(addr + 24L).toLong()),
                    )

                override fun writeNative(
                    addr: Long,
                    value: Overlapped,
                ) {
                    kmStoreU64(addr, value.internal)
                    kmStoreU64(addr + 8L, value.internalHigh)
                    kmStoreU32(addr + 16L, value.offset)
                    kmStoreU32(addr + 20L, value.offsetHigh)
                    kmStoreU64(addr + 24L, value.hEvent.rawAddress.toULong())
                }
            }
    }
}

public data class Wsabuf(
    public var len: UInt = 0u,
    public var buf: MutPtr = MutPtr(0L),
) {
    public companion object {
        public const val SIZE_BYTES: Long = 16L
        public const val ALIGN_BYTES: Long = 8L

        public val LAYOUT: TypeLayout<Wsabuf> =
            object : TypeLayout<Wsabuf> {
                override val sizeBytes: Long = SIZE_BYTES
                override val alignBytes: Long = ALIGN_BYTES

                override fun readNative(addr: Long): Wsabuf =
                    Wsabuf(
                        len = kmLoadU32(addr),
                        buf = MutPtr(kmLoadU64(addr + 8L).toLong()),
                    )

                override fun writeNative(
                    addr: Long,
                    value: Wsabuf,
                ) {
                    kmStoreU32(addr, value.len)
                    kmStoreU32(addr + 4L, 0u)
                    kmStoreU64(addr + 8L, value.buf.rawAddress.toULong())
                }
            }
    }
}

public data class AcceptAddrsArgs(
    public val outputBuf: MutPtr,
    public val recvDataLen: UInt,
    public val localAddrLen: UInt,
    public val remoteAddrLen: UInt,
)

/**
 * A buffer in which an accepted socket's address will be stored.
 */
public open class AcceptAddrsBuf private constructor(
    internal val rawBufferAddr: Long,
) : KmForgettableResource,
    AutoCloseable {
    private var closed: Boolean = false
    private val cleaner: KmResourceCleaner =
        kmRegisterResourceCleaner(this) {
            if (rawBufferAddr != 0L) {
                kmDealloc(rawBufferAddr, TOTAL_SIZE_BYTES, ALIGN_BYTES)
            }
        }

    public constructor() : this(kmAllocZeroed(TOTAL_SIZE_BYTES, ALIGN_BYTES))

    public override fun disarmCleaner() {
        closed = true
        cleaner.disarm()
    }

    public override fun close() {
        if (!closed) {
            closed = true
            cleaner.disarm()
            if (rawBufferAddr != 0L) {
                kmDealloc(rawBufferAddr, TOTAL_SIZE_BYTES, ALIGN_BYTES)
            }
        }
    }

    public open fun fmt(f: StringBuilder) {
        val local = SockaddrUn.LAYOUT.readNative(rawBufferAddr)
        val remote = SockaddrUn.LAYOUT.readNative(rawBufferAddr + REMOTE_OFFSET_BYTES)
        DebugStruct(f, "AcceptAddrsBuf")
            .field("local", local)
            .field("remote", remote)
            .finish()
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    public override fun equals(other: Any?): Boolean =
        other is AcceptAddrsBuf &&
            kmCompareBytes(rawBufferAddr, other.rawBufferAddr, TOTAL_SIZE_BYTES) == 0

    public override fun hashCode(): Int {
        var h = 1
        for (idx in 0 until TOTAL_SIZE_BYTES.toInt()) {
            h = 31 * h + kmLoadU8(rawBufferAddr + idx).toInt()
        }
        return h
    }

    /**
     * Parses the data contained in this address buffer, returning the parsed
     * result if successful.
     */
    public open fun parse(socket: UnixListener): IoResult<AcceptAddrs> {
        val fnPtr =
            when (val extRes = GETACCEPTEXSOCKADDRS.get(socket.asRawSocket())) {
                is Result.Ok<*, *> -> extRes.okValue()
                is Result.Err<*, *> -> return Result.Err(extRes.errValue())
            }
        check(fnPtr != 0uL) { "GetAcceptExSockaddrs extension pointer was null" }
        val callArgs = args()
        val localPtrSlot = AddressableLocal(0uL, PrimitiveLayouts.U64)
        val localLenSlot = AddressableLocal(0, PrimitiveLayouts.I32)
        val remotePtrSlot = AddressableLocal(0uL, PrimitiveLayouts.U64)
        val remoteLenSlot = AddressableLocal(0, PrimitiveLayouts.I32)
        winsockCallGetAcceptExSockaddrs(
            fnPtr = fnPtr,
            buffer = ConstPtr(callArgs.outputBuf.rawAddress),
            recvDataLen = callArgs.recvDataLen,
            localAddrLen = callArgs.localAddrLen,
            remoteAddrLen = callArgs.remoteAddrLen,
            localSockaddrOut = localPtrSlot.asMutPtr(),
            localLenOut = localLenSlot.asMutPtr(),
            remoteSockaddrOut = remotePtrSlot.asMutPtr(),
            remoteLenOut = remoteLenSlot.asMutPtr(),
        )
        val localAddr by localPtrSlot
        val localLen by localLenSlot
        val remoteAddr by remotePtrSlot
        val remoteLen by remoteLenSlot
        return Result.Ok(
            AcceptAddrs(
                local = ConstPtr(localAddr.toLong()),
                localLen = localLen,
                remote = ConstPtr(remoteAddr.toLong()),
                remoteLen = remoteLen,
                data = this,
            ),
        )
    }

    public open fun args(): AcceptAddrsArgs =
        AcceptAddrsArgs(
            outputBuf = MutPtr(rawBufferAddr),
            recvDataLen = 0u,
            localAddrLen = REMOTE_OFFSET_BYTES.toUInt(),
            remoteAddrLen = (TOTAL_SIZE_BYTES - REMOTE_OFFSET_BYTES).toUInt(),
        )

    public companion object {
        public const val SOCKADDR_STORAGE_BYTES: Long = 128L
        public const val PAD_BYTES: Long = 16L
        public const val REMOTE_OFFSET_BYTES: Long = SOCKADDR_STORAGE_BYTES + PAD_BYTES
        public const val TOTAL_SIZE_BYTES: Long = REMOTE_OFFSET_BYTES * 2L
        public const val ALIGN_BYTES: Long = 8L

        public fun default(): AcceptAddrsBuf = new()

        public fun new(): AcceptAddrsBuf = AcceptAddrsBuf()
    }
}

/**
 * The parsed return value of [AcceptAddrsBuf].
 */
public open class AcceptAddrs(
    public val local: ConstPtr,
    public val localLen: CInt,
    public val remote: ConstPtr,
    public val remoteLen: CInt,
    public val data: AcceptAddrsBuf,
) {
    public open fun fmt(f: StringBuilder) {
        data.fmt(f)
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    /**
     * Returns the local socket address contained in this buffer.
     */
    public open fun local(): SocketAddr? = ptrsToSocketAddr(local, localLen)

    /**
     * Returns the remote socket address contained in this buffer.
     */
    public open fun remote(): SocketAddr? = ptrsToSocketAddr(remote, remoteLen)
}

internal class WsaExtension(
    val guid: GUID,
    val cachedPtr: AtomicU64,
) {
    fun get(socket: RawSocket): IoResult<ULong> {
        val prev = cachedPtr.load(Ordering.SeqCst)
        if (prev != 0uL) {
            return Result.Ok(prev)
        }
        val guidMem = kmAllocZeroed(16L, 4L)
        try {
            kmStoreU32(guidMem, guid.Data1)
            kmStoreU16(guidMem + 4L, guid.Data2)
            kmStoreU16(guidMem + 6L, guid.Data3)
            for (idx in 0 until 8) {
                kmStoreU8(guidMem + 8L + idx, guid.Data4[idx])
            }
            val fnPtrSlot = AddressableLocal(0uL, PrimitiveLayouts.U64)
            val bytesSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
            val rc =
                winsockWsaIoctlExtensionPtr(
                    s = socket,
                    guid16Bytes = ConstPtr(guidMem),
                    fnPtrOut = fnPtrSlot.asMutPtr(),
                    bytesReturnedOut = bytesSlot.asMutPtr(),
                )
            return cvt(rc, 0u).map {
                val resolved by fnPtrSlot
                val returnedBytes by bytesSlot
                check(returnedBytes == 8u) { "WSAIoctl extension pointer size mismatch: $returnedBytes" }
                cachedPtr.store(resolved, Ordering.SeqCst)
                resolved
            }
        } finally {
            kmDealloc(guidMem, 16L, 4L)
        }
    }
}

private val CONNECTEX: WsaExtension =
    WsaExtension(
        guid =
            GUID(
                Data1 = 0x25a207b9u,
                Data2 = 0xddf3u,
                Data3 = 0x4660u,
                Data4 = ubyteArrayOf(0x8eu, 0xe9u, 0x76u, 0xe5u, 0x8cu, 0x74u, 0x06u, 0x3eu),
            ),
        cachedPtr = AtomicU64.new(0uL),
    )

private val ACCEPTEX: WsaExtension =
    WsaExtension(
        guid =
            GUID(
                Data1 = 0xb5367df1u,
                Data2 = 0xcbacu,
                Data3 = 0x11cfu,
                Data4 = ubyteArrayOf(0x95u, 0xcau, 0x00u, 0x80u, 0x5fu, 0x48u, 0xa1u, 0x92u),
            ),
        cachedPtr = AtomicU64.new(0uL),
    )

private val GETACCEPTEXSOCKADDRS: WsaExtension =
    WsaExtension(
        guid =
            GUID(
                Data1 = 0xb5367df2u,
                Data2 = 0xcbacu,
                Data3 = 0x11cfu,
                Data4 = ubyteArrayOf(0x95u, 0xcau, 0x00u, 0x80u, 0x5fu, 0x48u, 0xa1u, 0x92u),
            ),
        cachedPtr = AtomicU64.new(0uL),
    )

/**
 * Additional methods for the [UnixStream] type.
 */
public interface UnixStreamExt {
    public fun readOverlapped(
        buf: MutableList<UByte>,
        overlapped: MutPtr,
    ): IoResult<Int?>

    public fun writeOverlapped(
        buf: List<UByte>,
        overlapped: MutPtr,
    ): IoResult<Int?>

    public fun connectOverlapped(
        addr: SocketAddr,
        buf: List<UByte>,
        overlapped: MutPtr,
    ): IoResult<Int?>

    public fun connectComplete(): IoResult<Unit>

    public fun result(overlapped: MutPtr): IoResult<Pair<Int, UInt>>
}

/**
 * Additional methods for the [UnixListener] type.
 */
public interface UnixListenerExt {
    public fun acceptOverlapped(
        socket: UnixStream,
        addrs: AcceptAddrsBuf,
        overlapped: MutPtr,
    ): IoResult<Boolean>

    public fun acceptComplete(socket: UnixStream): IoResult<Unit>

    public fun result(overlapped: MutPtr): IoResult<Pair<Int, UInt>>
}

public interface NetInt<T> {
    public fun fromBe(i: T): T

    public fun toBe(): T
}

public fun netIntFromBeByte(i: Byte): Byte = fromBeByte(i)

public fun Byte.netIntToBe(): Byte = toBe()

public fun netIntFromBeShort(i: Short): Short = fromBeShort(i)

public fun Short.netIntToBe(): Short = toBe()

public fun netIntFromBeInt(i: Int): Int = fromBeInt(i)

public fun Int.netIntToBe(): Int = toBe()

public fun netIntFromBeLong(i: Long): Long = fromBeLong(i)

public fun Long.netIntToBe(): Long = toBe()

public fun netIntFromBeUByte(i: UByte): UByte = fromBeUByte(i)

public fun UByte.netIntToBe(): UByte = toBe()

public fun netIntFromBeUShort(i: UShort): UShort = fromBeUShort(i)

public fun UShort.netIntToBe(): UShort = toBe()

public fun netIntFromBeUInt(i: UInt): UInt = fromBeUInt(i)

public fun UInt.netIntToBe(): UInt = toBe()

public fun netIntFromBeULong(i: ULong): ULong = fromBeULong(i)

public fun ULong.netIntToBe(): ULong = toBe()

public fun lastErr(): IoResult<Int?> {
    val err = wsaGetLastError()
    return if (err == WSA_IO_PENDING) {
        Result.Ok(null)
    } else {
        Result.Err(IoError.fromRawOsError(err))
    }
}

public fun cvt(
    i: CInt,
    size: UInt,
): IoResult<Int?> =
    if (i == SOCKET_ERROR) {
        lastErr()
    } else {
        Result.Ok(size.toInt())
    }

public fun socketAddrToPtrs(addr: SocketAddr): Pair<ConstPtr, CInt> {
    val local = AddressableLocal(addr.addr, SockaddrUn.LAYOUT)
    return Pair(local.asConstPtr(), sizeOf(SockaddrUn.LAYOUT))
}

public fun ptrsToSocketAddr(
    ptr: ConstPtr,
    len: CInt,
): SocketAddr? {
    if (ptr.rawAddress == 0L || len < sizeOf(PrimitiveLayouts.I32)) {
        return null
    }
    val saFamily = kmLoadU16(ptr.rawAddress)
    if (saFamily != AF_UNIX || len < sizeOf(SockaddrUn.LAYOUT)) {
        return null
    }
    val un = SockaddrUn.LAYOUT.readNative(ptr.rawAddress)
    val zeroIdx = un.sunPath.indexOfFirst { it == 0.toByte() }
    return when {
        zeroIdx == 0 -> fromSockaddrUn(un, len).ok()
        zeroIdx > 0 -> {
            var resolvedLen = sunPathOffset(un) + zeroIdx
            if (un.sunPath[0] != 0.toByte()) {
                resolvedLen += 1
            }
            fromSockaddrUn(un, resolvedLen).ok()
        }
        else -> null
    }
}

public fun slice2buf(
    bufPtr: MutPtr,
    byteLen: Int,
): Wsabuf =
    Wsabuf(
        len = byteLen.coerceAtLeast(0).toUInt(),
        buf = bufPtr,
    )

public fun result(
    socket: RawSocket,
    overlapped: MutPtr,
): IoResult<Pair<Int, UInt>> {
    val transferredSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
    val flagsSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
    val rc =
        winsockWsaGetOverlappedResult(
            s = socket,
            overlapped = overlapped,
            transferredOut = transferredSlot.asMutPtr(),
            waitFlag = FALSE,
            flagsOut = flagsSlot.asMutPtr(),
        )
    return if (rc == 0) {
        Result.Err(IoError.lastOsError())
    } else {
        val transferred by transferredSlot
        val flags by flagsSlot
        Result.Ok(Pair(transferred.toInt(), flags))
    }
}

internal fun streamReadOverlappedImpl(
    socket: RawSocket,
    buf: MutableList<UByte>,
    overlapped: MutPtr,
): IoResult<Int?> {
    val allocSize = maxOf(buf.size, 1).toLong()
    val rawBuf = kmAllocZeroed(allocSize, 1L)
    try {
        val wsaBufLocal = AddressableLocal(slice2buf(MutPtr(rawBuf), buf.size), Wsabuf.LAYOUT)
        val flagsSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
        val bytesReadSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
        val r =
            winsockWsaRecv(
                s = socket,
                wsaBuf = wsaBufLocal.asMutPtr(),
                bufCount = 1u,
                bytesRecvdOut = bytesReadSlot.asMutPtr(),
                flagsInout = flagsSlot.asMutPtr(),
                overlapped = overlapped,
            )
        val bytesRead by bytesReadSlot
        if (r == 0) {
            val count = minOf(bytesRead.toInt(), buf.size)
            for (idx in 0 until count) {
                buf[idx] = kmLoadU8(rawBuf + idx)
            }
        }
        return cvt(r, bytesRead)
    } finally {
        kmDealloc(rawBuf, allocSize, 1L)
    }
}

internal fun streamWriteOverlappedImpl(
    socket: RawSocket,
    buf: List<UByte>,
    overlapped: MutPtr,
): IoResult<Int?> {
    val allocSize = maxOf(buf.size, 1).toLong()
    val rawBuf = kmAllocZeroed(allocSize, 1L)
    try {
        for (idx in buf.indices) {
            kmStoreU8(rawBuf + idx, buf[idx])
        }
        val wsaBufLocal = AddressableLocal(slice2buf(MutPtr(rawBuf), buf.size), Wsabuf.LAYOUT)
        val bytesWrittenSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
        val r =
            winsockWsaSend(
                s = socket,
                wsaBuf = wsaBufLocal.asConstPtr(),
                bufCount = 1u,
                bytesSentOut = bytesWrittenSlot.asMutPtr(),
                flags = 0u,
                overlapped = overlapped,
            )
        val bytesWritten by bytesWrittenSlot
        return cvt(r, bytesWritten)
    } finally {
        kmDealloc(rawBuf, allocSize, 1L)
    }
}

public fun connectOverlapped(
    socket: RawSocket,
    addr: SocketAddr,
    buf: List<UByte>,
    overlapped: MutPtr,
): IoResult<Int?> {
    val anonAddrLocal = AddressableLocal(SockaddrUn(sunFamily = AF_UNIX), SockaddrUn.LAYOUT)
    val anonLen = sizeOf(SockaddrUn.LAYOUT)
    when (val bindRes = cvtSocket(winsockBind(socket, anonAddrLocal.asConstPtr(), anonLen))) {
        is Result.Ok<*, *> -> bindRes.okValue()
        is Result.Err<*, *> -> return Result.Err(bindRes.errValue())
    }

    val fnPtr =
        when (val extRes = CONNECTEX.get(socket)) {
            is Result.Ok<*, *> -> extRes.okValue()
            is Result.Err<*, *> -> return Result.Err(extRes.errValue())
        }
    check(fnPtr != 0uL) { "ConnectEx extension pointer was null" }

    val targetAddrLocal = AddressableLocal(addr.addr, SockaddrUn.LAYOUT)
    val targetLen = sizeOf(SockaddrUn.LAYOUT)
    val sendAlloc = maxOf(buf.size, 1).toLong()
    val sendMem = kmAllocZeroed(sendAlloc, 1L)
    try {
        for (idx in buf.indices) {
            kmStoreU8(sendMem + idx, buf[idx])
        }
        val bytesSentSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
        val ok =
            winsockCallConnectEx(
                fnPtr = fnPtr,
                s = socket,
                name = targetAddrLocal.asConstPtr(),
                namelen = targetLen,
                sendBuf = if (buf.isEmpty()) ConstPtr(0L) else ConstPtr(sendMem),
                sendDataLen = buf.size.toUInt(),
                bytesSentOut = bytesSentSlot.asMutPtr(),
                overlapped = overlapped,
            )
        return if (ok == TRUE) {
            val sent by bytesSentSlot
            Result.Ok(sent.toInt())
        } else {
            lastErr()
        }
    } finally {
        kmDealloc(sendMem, sendAlloc, 1L)
    }
}

internal fun streamConnectCompleteImpl(socket: RawSocket): IoResult<Unit> {
    val rc = winsockSetsockopt(socket, SOL_SOCKET, SO_UPDATE_CONNECT_CONTEXT, ConstPtr(0L), 0)
    return if (rc == 0) {
        Result.Ok(Unit)
    } else {
        Result.Err(IoError.lastOsError())
    }
}

internal fun listenerAcceptOverlappedImpl(
    listenSocket: RawSocket,
    acceptSocket: RawSocket,
    addrs: AcceptAddrsBuf,
    overlapped: MutPtr,
): IoResult<Boolean> {
    val fnPtr =
        when (val extRes = ACCEPTEX.get(listenSocket)) {
            is Result.Ok<*, *> -> extRes.okValue()
            is Result.Err<*, *> -> return Result.Err(extRes.errValue())
        }
    check(fnPtr != 0uL) { "AcceptEx extension pointer was null" }

    val bytesSlot = AddressableLocal(0u, PrimitiveLayouts.U32)
    val callArgs = addrs.args()
    val ok =
        winsockCallAcceptEx(
            fnPtr = fnPtr,
            listenSock = listenSocket,
            acceptSock = acceptSocket,
            outputBuf = callArgs.outputBuf,
            recvDataLen = callArgs.recvDataLen,
            localAddrLen = callArgs.localAddrLen,
            remoteAddrLen = callArgs.remoteAddrLen,
            bytesReceivedOut = bytesSlot.asMutPtr(),
            overlapped = overlapped,
        )
    return if (ok == TRUE) {
        Result.Ok(true)
    } else {
        when (val pending = lastErr()) {
            is Result.Ok<*, *> -> Result.Ok(false)
            is Result.Err<*, *> -> Result.Err(pending.errValue())
        }
    }
}

internal fun listenerAcceptCompleteImpl(
    listenSocket: RawSocket,
    acceptSocket: RawSocket,
): IoResult<Unit> {
    val meSlot = AddressableLocal(listenSocket, PrimitiveLayouts.U64)
    val rc =
        winsockSetsockopt(
            s = acceptSocket,
            level = SOL_SOCKET,
            optname = SO_UPDATE_ACCEPT_CONTEXT,
            optval = meSlot.asConstPtr(),
            optlen = sizeOf(PrimitiveLayouts.U64),
        )
    return if (rc == 0) {
        Result.Ok(Unit)
    } else {
        Result.Err(IoError.lastOsError())
    }
}
