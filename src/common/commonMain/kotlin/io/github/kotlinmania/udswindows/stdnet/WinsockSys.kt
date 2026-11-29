@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result

public const val INVALID_SOCKET: ULong = ULong.MAX_VALUE
public const val SOCKET_ERROR: Int = -1
public const val WSA_IO_PENDING: Int = 997
public const val INFINITE: UInt = UInt.MAX_VALUE
public const val SOCK_STREAM: Int = 1
public const val SOL_SOCKET: Int = 0xFFFF
public const val SO_SNDTIMEO: Int = 0x1005
public const val SO_RCVTIMEO: Int = 0x1006
public const val SO_ERROR: Int = 0x1007
public const val FIONBIO: UInt = 0x8004667Eu
public const val SIO_GET_EXTENSION_FUNCTION_POINTER: UInt = 0xC8000006u

public expect class JoinHandle {
    public fun join(): Result<Unit, Unit>
}

public expect fun spawnThread(block: () -> Unit): JoinHandle

internal expect fun hasKernelAfUnixHost(): Boolean

internal expect fun wsaGetLastError(): Int

internal expect fun wsaSetLastError(err: Int)

internal expect fun winGetLastError(): Int

internal expect fun wsaStartup(
    versionRequested: UShort,
    wsaDataOut: MutPtr,
): Int

internal expect fun wsaSocketW(
    af: Int,
    sockType: Int,
    protocol: Int,
    protocolInfo: MutPtr,
    group: UInt,
    flags: UInt,
): ULong

internal expect fun setHandleInformation(
    handle: ULong,
    mask: UInt,
    flags: UInt,
): Int

internal expect fun getCurrentProcessId(): UInt

internal expect fun wsaDuplicateSocketW(
    s: ULong,
    processId: UInt,
    protocolInfoOut: MutPtr,
): Int

internal expect fun winsockBind(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int

internal expect fun winsockListen(
    s: ULong,
    backlog: Int,
): Int

internal expect fun winsockAccept(
    s: ULong,
    addr: MutPtr,
    addrlen: MutPtr,
): ULong

internal expect fun winsockConnect(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int

internal expect fun winsockClosesocket(s: ULong): Int

internal expect fun winsockRecv(
    s: ULong,
    buf: MutPtr,
    len: Int,
    flags: Int,
): Int

internal expect fun winsockSend(
    s: ULong,
    buf: ConstPtr,
    len: Int,
    flags: Int,
): Int

internal expect fun winsockIoctlsocket(
    s: ULong,
    cmd: Int,
    argp: MutPtr,
): Int

internal expect fun winsockShutdown(
    s: ULong,
    how: Int,
): Int

internal expect fun winsockGetsockname(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int

internal expect fun winsockGetpeername(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int

internal expect fun winsockSetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: ConstPtr,
    optlen: Int,
): Int

internal expect fun winsockGetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: MutPtr,
    optlen: MutPtr,
): Int

internal expect fun winsockWsaRecv(
    s: ULong,
    wsaBuf: MutPtr,
    bufCount: UInt,
    bytesRecvdOut: MutPtr,
    flagsInout: MutPtr,
    overlapped: MutPtr,
): Int

internal expect fun winsockWsaSend(
    s: ULong,
    wsaBuf: ConstPtr,
    bufCount: UInt,
    bytesSentOut: MutPtr,
    flags: UInt,
    overlapped: MutPtr,
): Int

internal expect fun winsockWsaGetOverlappedResult(
    s: ULong,
    overlapped: MutPtr,
    transferredOut: MutPtr,
    waitFlag: Int,
    flagsOut: MutPtr,
): Int

internal expect fun winsockWsaIoctlExtensionPtr(
    s: ULong,
    guid16Bytes: ConstPtr,
    fnPtrOut: MutPtr,
    bytesReturnedOut: MutPtr,
): Int

internal expect fun winsockCallConnectEx(
    fnPtr: ULong,
    s: ULong,
    name: ConstPtr,
    namelen: Int,
    sendBuf: ConstPtr,
    sendDataLen: UInt,
    bytesSentOut: MutPtr,
    overlapped: MutPtr,
): Int

internal expect fun winsockCallAcceptEx(
    fnPtr: ULong,
    listenSock: ULong,
    acceptSock: ULong,
    outputBuf: MutPtr,
    recvDataLen: UInt,
    localAddrLen: UInt,
    remoteAddrLen: UInt,
    bytesReceivedOut: MutPtr,
    overlapped: MutPtr,
): Int

internal expect fun winsockCallGetAcceptExSockaddrs(
    fnPtr: ULong,
    buffer: ConstPtr,
    recvDataLen: UInt,
    localAddrLen: UInt,
    remoteAddrLen: UInt,
    localSockaddrOut: MutPtr,
    localLenOut: MutPtr,
    remoteSockaddrOut: MutPtr,
    remoteLenOut: MutPtr,
)
