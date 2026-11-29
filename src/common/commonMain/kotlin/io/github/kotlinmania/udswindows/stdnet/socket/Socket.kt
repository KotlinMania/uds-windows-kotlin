// port-lint: source stdnet/socket.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet.socket

import io.github.kotlinmania.rustlang.core.ffi.primitives.CInt
import io.github.kotlinmania.rustlang.core.fmt.DebugTuple
import io.github.kotlinmania.rustlang.core.intrinsics.KmForgettableResource
import io.github.kotlinmania.rustlang.core.intrinsics.KmResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmAllocZeroed
import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU32
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU8
import io.github.kotlinmania.rustlang.core.intrinsics.kmRegisterResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU8
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.mem.forget
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.num.checkedAdd
import io.github.kotlinmania.rustlang.core.num.checkedMul
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.rustlang.core.time.Duration
import io.github.kotlinmania.rustlang.std.sync.once.Once
import io.github.kotlinmania.udswindows.stdnet.AF_UNIX
import io.github.kotlinmania.udswindows.stdnet.AsRawSocket
import io.github.kotlinmania.udswindows.stdnet.AsSocket
import io.github.kotlinmania.udswindows.stdnet.BorrowedSocket
import io.github.kotlinmania.udswindows.stdnet.ErrorKind
import io.github.kotlinmania.udswindows.stdnet.FIONBIO
import io.github.kotlinmania.udswindows.stdnet.FromRawSocket
import io.github.kotlinmania.udswindows.stdnet.INFINITE
import io.github.kotlinmania.udswindows.stdnet.INVALID_SOCKET
import io.github.kotlinmania.udswindows.stdnet.IntoRawSocket
import io.github.kotlinmania.udswindows.stdnet.IoError
import io.github.kotlinmania.udswindows.stdnet.IoResult
import io.github.kotlinmania.udswindows.stdnet.OwnedSocket
import io.github.kotlinmania.udswindows.stdnet.RawSocket
import io.github.kotlinmania.udswindows.stdnet.SOCK_STREAM
import io.github.kotlinmania.udswindows.stdnet.SOL_SOCKET
import io.github.kotlinmania.udswindows.stdnet.SO_ERROR
import io.github.kotlinmania.udswindows.stdnet.Shutdown
import io.github.kotlinmania.udswindows.stdnet.cvt
import io.github.kotlinmania.udswindows.stdnet.getCurrentProcessId
import io.github.kotlinmania.udswindows.stdnet.lastError
import io.github.kotlinmania.udswindows.stdnet.setHandleInformation
import io.github.kotlinmania.udswindows.stdnet.winsockAccept
import io.github.kotlinmania.udswindows.stdnet.winsockClosesocket
import io.github.kotlinmania.udswindows.stdnet.winsockGetsockopt
import io.github.kotlinmania.udswindows.stdnet.winsockIoctlsocket
import io.github.kotlinmania.udswindows.stdnet.winsockRecv
import io.github.kotlinmania.udswindows.stdnet.winsockSend
import io.github.kotlinmania.udswindows.stdnet.winsockSetsockopt
import io.github.kotlinmania.udswindows.stdnet.winsockShutdown
import io.github.kotlinmania.udswindows.stdnet.wsaDuplicateSocketW
import io.github.kotlinmania.udswindows.stdnet.wsaSocketW
import io.github.kotlinmania.udswindows.stdnet.wsaStartup

public const val WSA_FLAG_OVERLAPPED: UInt = 0x01u
public const val HANDLE_FLAG_INHERIT: UInt = 0x01u
public const val SD_RECEIVE: CInt = 0x00
public const val SD_SEND: CInt = 0x01
public const val SD_BOTH: CInt = 0x02

private const val WSADATA_SIZE_BYTES: Long = 408L
private const val WSAPROTOCOL_INFOW_SIZE_BYTES: Long = 628L
private const val WSAPROTOCOL_INFOW_AF_OFFSET: Long = 76L
private const val WSAPROTOCOL_INFOW_TYPE_OFFSET: Long = 88L
private const val WSAPROTOCOL_INFOW_PROTO_OFFSET: Long = 92L

private val START: Once = Once.new()

/**
 * Checks whether the Windows socket interface has been started already, and
 * if not, starts it.
 */
public fun init() {
    START.callOnce {
        val dataPtr = kmAllocZeroed(WSADATA_SIZE_BYTES, 8L)
        try {
            val ret = wsaStartup(0x202u, MutPtr(dataPtr))
            check(ret == 0) { "WSAStartup failed with code $ret" }
        } finally {
            kmDealloc(dataPtr, WSADATA_SIZE_BYTES, 8L)
        }
    }
}

public interface IsZero {
    public fun isZero(): Boolean
}

public fun Byte.isZero(): Boolean = this == 0.toByte()

public fun Short.isZero(): Boolean = this == 0.toShort()

public fun Int.isZero(): Boolean = this == 0

public fun Long.isZero(): Boolean = this == 0L

public fun UByte.isZero(): Boolean = this == 0u.toUByte()

public fun UShort.isZero(): Boolean = this == 0u.toUShort()

public fun UInt.isZero(): Boolean = this == 0u

public fun ULong.isZero(): Boolean = this == 0uL

public fun <I : IsZero> cvtZ(i: I): IoResult<I> =
    if (i.isZero()) {
        Result.Err(IoError.lastOsError())
    } else {
        Result.Ok(i)
    }

public fun cvtZ(i: Int): IoResult<Int> =
    if (i.isZero()) {
        Result.Err(IoError.lastOsError())
    } else {
        Result.Ok(i)
    }

public open class Socket(
    public var value: RawSocket,
) : AsRawSocket,
    IntoRawSocket,
    AsSocket,
    KmForgettableResource,
    AutoCloseable {
    private var closed: Boolean = false
    private val cleaner: KmResourceCleaner =
        kmRegisterResourceCleaner(this) {
            val raw = value
            if (raw != INVALID_SOCKET) {
                winsockClosesocket(raw)
            }
        }

    public fun isClosed(): Boolean = closed

    public override fun disarmCleaner() {
        closed = true
        cleaner.disarm()
    }

    public override fun close() {
        drop()
    }

    public open fun drop() {
        if (!closed) {
            closed = true
            cleaner.disarm()
            if (value != INVALID_SOCKET) {
                winsockClosesocket(value)
            }
        }
    }

    public open fun fmt(fmt: StringBuilder) {
        DebugTuple(fmt, "Socket").field(value).finish()
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    public open fun accept(
        storage: MutPtr,
        len: MutPtr,
    ): IoResult<Socket> {
        val accepted = winsockAccept(value, storage, len)
        if (accepted == INVALID_SOCKET) {
            return Result.Err(lastError())
        }
        val socket = Socket(accepted)
        return when (val inh = socket.setNoInherit()) {
            is Result.Ok<*, *> -> Result.Ok(socket)
            is Result.Err<*, *> -> {
                socket.close()
                Result.Err(inh.errValue())
            }
        }
    }

    public open fun duplicate(): IoResult<Socket> {
        val infoPtr = kmAllocZeroed(WSAPROTOCOL_INFOW_SIZE_BYTES, 8L)
        val rawDup: RawSocket
        try {
            val dupRc = wsaDuplicateSocketW(value, getCurrentProcessId(), MutPtr(infoPtr))
            when (val dupCheck = cvt(dupRc)) {
                is Result.Ok<*, *> -> dupCheck.okValue()
                is Result.Err<*, *> -> return Result.Err(dupCheck.errValue())
            }
            val af = kmLoadU32(infoPtr + WSAPROTOCOL_INFOW_AF_OFFSET).toInt()
            val sockType = kmLoadU32(infoPtr + WSAPROTOCOL_INFOW_TYPE_OFFSET).toInt()
            val proto = kmLoadU32(infoPtr + WSAPROTOCOL_INFOW_PROTO_OFFSET).toInt()
            rawDup = wsaSocketW(af, sockType, proto, MutPtr(infoPtr), 0u, WSA_FLAG_OVERLAPPED)
            if (rawDup == INVALID_SOCKET) {
                return Result.Err(lastError())
            }
        } finally {
            kmDealloc(infoPtr, WSAPROTOCOL_INFOW_SIZE_BYTES, 8L)
        }
        val socket = Socket(rawDup)
        return when (val inh = socket.setNoInherit()) {
            is Result.Ok<*, *> -> Result.Ok(socket)
            is Result.Err<*, *> -> {
                socket.close()
                Result.Err(inh.errValue())
            }
        }
    }

    internal open fun recvWithFlags(
        buf: MutableList<UByte>,
        flags: CInt,
    ): IoResult<Int> {
        if (buf.isEmpty()) {
            val dummy = kmAllocZeroed(1L, 1L)
            try {
                val rc = winsockRecv(value, MutPtr(dummy), 0, flags)
                return when (val checked = cvt(rc)) {
                    is Result.Ok<*, *> -> Result.Ok(checked.okValue())
                    is Result.Err<*, *> -> Result.Err(checked.errValue())
                }
            } finally {
                kmDealloc(dummy, 1L, 1L)
            }
        }
        val nativeBuf = kmAllocZeroed(buf.size.toLong(), 1L)
        try {
            val rc = winsockRecv(value, MutPtr(nativeBuf), buf.size, flags)
            return when (val checked = cvt(rc)) {
                is Result.Ok<*, *> -> {
                    val count = checked.okValue()
                    for (idx in 0 until count) {
                        buf[idx] = kmLoadU8(nativeBuf + idx)
                    }
                    Result.Ok(count)
                }
                is Result.Err<*, *> -> Result.Err(checked.errValue())
            }
        } finally {
            kmDealloc(nativeBuf, buf.size.toLong(), 1L)
        }
    }

    public open fun read(buf: MutableList<UByte>): IoResult<Int> = recvWithFlags(buf, 0)

    public open fun write(buf: List<UByte>): IoResult<Int> {
        if (buf.isEmpty()) {
            val dummy = kmAllocZeroed(1L, 1L)
            try {
                val rc = winsockSend(value, ConstPtr(dummy), 0, 0)
                return when (val checked = cvt(rc)) {
                    is Result.Ok<*, *> -> Result.Ok(checked.okValue())
                    is Result.Err<*, *> -> Result.Err(checked.errValue())
                }
            } finally {
                kmDealloc(dummy, 1L, 1L)
            }
        }
        val nativeBuf = kmAllocZeroed(buf.size.toLong(), 1L)
        try {
            for (idx in buf.indices) {
                kmStoreU8(nativeBuf + idx, buf[idx])
            }
            val rc = winsockSend(value, ConstPtr(nativeBuf), buf.size, 0)
            return when (val checked = cvt(rc)) {
                is Result.Ok<*, *> -> Result.Ok(checked.okValue())
                is Result.Err<*, *> -> Result.Err(checked.errValue())
            }
        } finally {
            kmDealloc(nativeBuf, buf.size.toLong(), 1L)
        }
    }

    internal open fun setNoInherit(): IoResult<Unit> =
        cvtZ(setHandleInformation(value, HANDLE_FLAG_INHERIT, 0u)).map { }

    public open fun setNonblocking(nonblocking: Boolean): IoResult<Unit> {
        val flagLocal = AddressableLocal(if (nonblocking) 1u else 0u, PrimitiveLayouts.U32)
        val rc = winsockIoctlsocket(value, FIONBIO.toInt(), flagLocal.asMutPtr())
        return if (rc == 0) {
            Result.Ok(Unit)
        } else {
            Result.Err(IoError.lastOsError())
        }
    }

    public open fun shutdown(how: Shutdown): IoResult<Unit> {
        val rawHow =
            when (how) {
                Shutdown.Write -> SD_SEND
                Shutdown.Read -> SD_RECEIVE
                Shutdown.Both -> SD_BOTH
            }
        return cvt(winsockShutdown(value, rawHow)).map { }
    }

    public open fun takeError(): IoResult<IoError?> {
        val raw =
            when (val res = getsockopt(this, SOL_SOCKET, SO_ERROR, 0, PrimitiveLayouts.I32)) {
                is Result.Ok<*, *> -> res.okValue()
                is Result.Err<*, *> -> return Result.Err(res.errValue())
            }
        return if (raw == 0) {
            Result.Ok(null)
        } else {
            Result.Ok(IoError.fromRawOsError(raw))
        }
    }

    public open fun setTimeout(
        dur: Duration?,
        kind: CInt,
    ): IoResult<Unit> {
        val timeoutMs: UInt =
            if (dur != null) {
                val computed = dur2timeout(dur)
                if (computed == 0u) {
                    return Result.Err(
                        IoError.new(ErrorKind.InvalidInput, "cannot set a 0 duration timeout"),
                    )
                }
                computed
            } else {
                0u
            }
        return setsockopt(this, SOL_SOCKET, kind, timeoutMs, PrimitiveLayouts.U32)
    }

    public open fun timeout(kind: CInt): IoResult<Duration?> {
        val raw =
            when (val res = getsockopt(this, SOL_SOCKET, kind, 0u, PrimitiveLayouts.U32)) {
                is Result.Ok<*, *> -> res.okValue()
                is Result.Err<*, *> -> return Result.Err(res.errValue())
            }
        return if (raw == 0u) {
            Result.Ok(null)
        } else {
            val secs = (raw / 1000u).toULong()
            val nsec = (raw % 1000u) * 1_000_000u
            Result.Ok(Duration.new(secs, nsec))
        }
    }

    public override fun asRawSocket(): RawSocket = value

    public override fun intoRawSocket(): RawSocket {
        val ret = value
        forget(this)
        return ret
    }

    public override fun asSocket(): BorrowedSocket = BorrowedSocket.borrowRaw(asRawSocket())

    public companion object : FromRawSocket<Socket> {
        public fun new(): IoResult<Socket> {
            val raw = wsaSocketW(AF_UNIX.toInt(), SOCK_STREAM, 0, MutPtr(0L), 0u, WSA_FLAG_OVERLAPPED)
            if (raw == INVALID_SOCKET) {
                return Result.Err(lastError())
            }
            val socket = Socket(raw)
            return when (val inh = socket.setNoInherit()) {
                is Result.Ok<*, *> -> Result.Ok(socket)
                is Result.Err<*, *> -> {
                    socket.close()
                    Result.Err(inh.errValue())
                }
            }
        }

        public override fun fromRawSocket(sock: RawSocket): Socket = Socket(sock)

        public fun from(owned: OwnedSocket): Socket = fromRawSocket(owned.intoRawSocket())
    }
}

public fun <T> setsockopt(
    sock: Socket,
    opt: CInt,
    value: CInt,
    payload: T,
    typeLayoutT: TypeLayout<T>,
): IoResult<Unit> {
    val payloadLocal = AddressableLocal(payload, typeLayoutT)
    val optLen = sizeOf(typeLayoutT)
    return cvt(winsockSetsockopt(sock.asRawSocket(), opt, value, payloadLocal.asConstPtr(), optLen)).map { }
}

public fun <T> getsockopt(
    sock: Socket,
    opt: CInt,
    value: CInt,
    initialZero: T,
    typeLayoutT: TypeLayout<T>,
): IoResult<T> {
    val slotLocal = AddressableLocal(initialZero, typeLayoutT)
    val expectedLen = sizeOf(typeLayoutT)
    val lenLocal = AddressableLocal(expectedLen, PrimitiveLayouts.I32)
    when (val res = cvt(winsockGetsockopt(sock.asRawSocket(), opt, value, slotLocal.asMutPtr(), lenLocal.asMutPtr()))) {
        is Result.Ok<*, *> -> res.okValue()
        is Result.Err<*, *> -> return Result.Err(res.errValue())
    }
    val actualLen by lenLocal
    check(actualLen == expectedLen) { "getsockopt returned len $actualLen, expected $expectedLen" }
    val out by slotLocal
    return Result.Ok(out)
}

public fun dur2timeout(dur: Duration): UInt {
    val secsMs = dur.asSecs().checkedMul(1000uL) ?: return INFINITE
    val subMs = secsMs.checkedAdd(dur.subsecNanos().toULong() / 1_000_000uL) ?: return INFINITE
    val rounded =
        subMs.checkedAdd(if (dur.subsecNanos() % 1_000_000u > 0u) 1uL else 0uL) ?: return INFINITE
    return if (rounded > UInt.MAX_VALUE.toULong()) {
        INFINITE
    } else {
        rounded.toUInt()
    }
}

public fun OwnedSocket.Companion.from(sock: Socket): OwnedSocket = OwnedSocket.fromRawSocket(sock.intoRawSocket())

public fun fromOwnedSocket(sock: Socket): OwnedSocket = OwnedSocket.from(sock)
