@file:OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsAccept
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsBind
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsCallAcceptEx
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsCallConnectEx
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsCallGetAcceptExSockaddrs
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsClosesocket
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsConnect
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsGetCurrentProcessId
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsGetLastError
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsGetpeername
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsGetsockname
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsGetsockopt
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsHostKind
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsIoctlsocket
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsJoinThread
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsListen
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsRecv
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsSend
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsSetHandleInformation
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsSetsockopt
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsShutdown
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsSpawnThread
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaDuplicateSocketW
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaGetLastError
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaGetOverlappedResult
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaIoctlExtensionPtr
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaRecv
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaSend
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaSetLastError
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaSocketW
import io.github.kotlinmania.udswindows.stdnet.cinterop.udswindowsWsaStartup
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.ULongVar
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toCPointer

internal class NativeThreadBox(
    val block: () -> Unit,
) {
    var failed: Boolean = false
}

private fun runNativeThreadBox(ctx: COpaquePointer?) {
    if (ctx == null) return
    val ref = ctx.asStableRef<NativeThreadBox>()
    val box = ref.get()
    try {
        box.block()
    } catch (_: Throwable) {
        box.failed = true
    }
}

public actual class JoinHandle internal constructor(
    private val handle: ULong,
    private val ref: StableRef<NativeThreadBox>,
) {
    private var joined: Boolean = false

    public actual fun join(): Result<Unit, Unit> {
        if (joined) {
            return Result.Ok(Unit)
        }
        joined = true
        val rc = udswindowsJoinThread(handle)
        val box = ref.get()
        ref.dispose()
        return if (rc == 0 && !box.failed) {
            Result.Ok(Unit)
        } else {
            Result.Err(Unit)
        }
    }
}

public actual fun spawnThread(block: () -> Unit): JoinHandle {
    val ref = StableRef.create(NativeThreadBox(block))
    val handle = udswindowsSpawnThread(staticCFunction(::runNativeThreadBox), ref.asCPointer())
    if (handle == 0uL) {
        val box = ref.get()
        box.failed = true
    }
    return JoinHandle(handle, ref)
}

internal actual fun hasKernelAfUnixHost(): Boolean = udswindowsHostKind() != 0

internal actual fun wsaGetLastError(): Int = udswindowsWsaGetLastError()

internal actual fun wsaSetLastError(err: Int) {
    udswindowsWsaSetLastError(err)
}

internal actual fun winGetLastError(): Int = udswindowsGetLastError()

internal actual fun wsaStartup(
    versionRequested: UShort,
    wsaDataOut: MutPtr,
): Int = udswindowsWsaStartup(versionRequested, wsaDataOut.rawAddress.toCPointer<ByteVar>())

internal actual fun wsaSocketW(
    af: Int,
    sockType: Int,
    protocol: Int,
    protocolInfo: MutPtr,
    group: UInt,
    flags: UInt,
): ULong = udswindowsWsaSocketW(af, sockType, protocol, protocolInfo.rawAddress.toCPointer<ByteVar>(), group, flags)

internal actual fun setHandleInformation(
    handle: ULong,
    mask: UInt,
    flags: UInt,
): Int = udswindowsSetHandleInformation(handle, mask, flags)

internal actual fun getCurrentProcessId(): UInt = udswindowsGetCurrentProcessId()

internal actual fun wsaDuplicateSocketW(
    s: ULong,
    processId: UInt,
    protocolInfoOut: MutPtr,
): Int = udswindowsWsaDuplicateSocketW(s, processId, protocolInfoOut.rawAddress.toCPointer<ByteVar>())

internal actual fun winsockBind(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int = udswindowsBind(s, name.rawAddress.toCPointer<ByteVar>(), namelen)

internal actual fun winsockListen(
    s: ULong,
    backlog: Int,
): Int = udswindowsListen(s, backlog)

internal actual fun winsockAccept(
    s: ULong,
    addr: MutPtr,
    addrlen: MutPtr,
): ULong = udswindowsAccept(s, addr.rawAddress.toCPointer<ByteVar>(), addrlen.rawAddress.toCPointer<IntVar>())

internal actual fun winsockConnect(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int = udswindowsConnect(s, name.rawAddress.toCPointer<ByteVar>(), namelen)

internal actual fun winsockClosesocket(s: ULong): Int = udswindowsClosesocket(s)

internal actual fun winsockRecv(
    s: ULong,
    buf: MutPtr,
    len: Int,
    flags: Int,
): Int = udswindowsRecv(s, buf.rawAddress.toCPointer<ByteVar>(), len, flags)

internal actual fun winsockSend(
    s: ULong,
    buf: ConstPtr,
    len: Int,
    flags: Int,
): Int = udswindowsSend(s, buf.rawAddress.toCPointer<ByteVar>(), len, flags)

internal actual fun winsockIoctlsocket(
    s: ULong,
    cmd: Int,
    argp: MutPtr,
): Int = udswindowsIoctlsocket(s, cmd, argp.rawAddress.toCPointer<UIntVar>())

internal actual fun winsockShutdown(
    s: ULong,
    how: Int,
): Int = udswindowsShutdown(s, how)

internal actual fun winsockGetsockname(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int = udswindowsGetsockname(s, name.rawAddress.toCPointer<ByteVar>(), namelen.rawAddress.toCPointer<IntVar>())

internal actual fun winsockGetpeername(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int = udswindowsGetpeername(s, name.rawAddress.toCPointer<ByteVar>(), namelen.rawAddress.toCPointer<IntVar>())

internal actual fun winsockSetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: ConstPtr,
    optlen: Int,
): Int = udswindowsSetsockopt(s, level, optname, optval.rawAddress.toCPointer<ByteVar>(), optlen)

internal actual fun winsockGetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: MutPtr,
    optlen: MutPtr,
): Int =
    udswindowsGetsockopt(
        s,
        level,
        optname,
        optval.rawAddress.toCPointer<ByteVar>(),
        optlen.rawAddress.toCPointer<IntVar>(),
    )

internal actual fun winsockWsaRecv(
    s: ULong,
    wsaBuf: MutPtr,
    bufCount: UInt,
    bytesRecvdOut: MutPtr,
    flagsInout: MutPtr,
    overlapped: MutPtr,
): Int =
    udswindowsWsaRecv(
        s,
        wsaBuf.rawAddress.toCPointer<ByteVar>(),
        bufCount,
        bytesRecvdOut.rawAddress.toCPointer<UIntVar>(),
        flagsInout.rawAddress.toCPointer<UIntVar>(),
        overlapped.rawAddress.toCPointer<ByteVar>(),
    )

internal actual fun winsockWsaSend(
    s: ULong,
    wsaBuf: ConstPtr,
    bufCount: UInt,
    bytesSentOut: MutPtr,
    flags: UInt,
    overlapped: MutPtr,
): Int =
    udswindowsWsaSend(
        s,
        wsaBuf.rawAddress.toCPointer<ByteVar>(),
        bufCount,
        bytesSentOut.rawAddress.toCPointer<UIntVar>(),
        flags,
        overlapped.rawAddress.toCPointer<ByteVar>(),
    )

internal actual fun winsockWsaGetOverlappedResult(
    s: ULong,
    overlapped: MutPtr,
    transferredOut: MutPtr,
    waitFlag: Int,
    flagsOut: MutPtr,
): Int =
    udswindowsWsaGetOverlappedResult(
        s,
        overlapped.rawAddress.toCPointer<ByteVar>(),
        transferredOut.rawAddress.toCPointer<UIntVar>(),
        waitFlag,
        flagsOut.rawAddress.toCPointer<UIntVar>(),
    )

internal actual fun winsockWsaIoctlExtensionPtr(
    s: ULong,
    guid16Bytes: ConstPtr,
    fnPtrOut: MutPtr,
    bytesReturnedOut: MutPtr,
): Int =
    udswindowsWsaIoctlExtensionPtr(
        s,
        guid16Bytes.rawAddress.toCPointer<ByteVar>(),
        fnPtrOut.rawAddress.toCPointer<ULongVar>(),
        bytesReturnedOut.rawAddress.toCPointer<UIntVar>(),
    )

internal actual fun winsockCallConnectEx(
    fnPtr: ULong,
    s: ULong,
    name: ConstPtr,
    namelen: Int,
    sendBuf: ConstPtr,
    sendDataLen: UInt,
    bytesSentOut: MutPtr,
    overlapped: MutPtr,
): Int =
    udswindowsCallConnectEx(
        fnPtr,
        s,
        name.rawAddress.toCPointer<ByteVar>(),
        namelen,
        sendBuf.rawAddress.toCPointer<ByteVar>(),
        sendDataLen,
        bytesSentOut.rawAddress.toCPointer<UIntVar>(),
        overlapped.rawAddress.toCPointer<ByteVar>(),
    )

internal actual fun winsockCallAcceptEx(
    fnPtr: ULong,
    listenSock: ULong,
    acceptSock: ULong,
    outputBuf: MutPtr,
    recvDataLen: UInt,
    localAddrLen: UInt,
    remoteAddrLen: UInt,
    bytesReceivedOut: MutPtr,
    overlapped: MutPtr,
): Int =
    udswindowsCallAcceptEx(
        fnPtr,
        listenSock,
        acceptSock,
        outputBuf.rawAddress.toCPointer<ByteVar>(),
        recvDataLen,
        localAddrLen,
        remoteAddrLen,
        bytesReceivedOut.rawAddress.toCPointer<UIntVar>(),
        overlapped.rawAddress.toCPointer<ByteVar>(),
    )

internal actual fun winsockCallGetAcceptExSockaddrs(
    fnPtr: ULong,
    buffer: ConstPtr,
    recvDataLen: UInt,
    localAddrLen: UInt,
    remoteAddrLen: UInt,
    localSockaddrOut: MutPtr,
    localLenOut: MutPtr,
    remoteSockaddrOut: MutPtr,
    remoteLenOut: MutPtr,
) {
    udswindowsCallGetAcceptExSockaddrs(
        fnPtr,
        buffer.rawAddress.toCPointer<ByteVar>(),
        recvDataLen,
        localAddrLen,
        remoteAddrLen,
        localSockaddrOut.rawAddress.toCPointer<ULongVar>(),
        localLenOut.rawAddress.toCPointer<IntVar>(),
        remoteSockaddrOut.rawAddress.toCPointer<ULongVar>(),
        remoteLenOut.rawAddress.toCPointer<IntVar>(),
    )
}
