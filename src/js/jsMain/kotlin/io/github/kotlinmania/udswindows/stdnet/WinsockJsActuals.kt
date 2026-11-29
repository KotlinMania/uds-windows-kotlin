@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU32
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU64
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU8
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU32
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU64
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU8
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get
import org.khronos.webgl.set

private val ffiNapiAddon: dynamic =
    js(
        "(new Function(\"\" + " +
            "\"if (typeof globalThis !== 'undefined' && typeof globalThis.__km_napi_udswindows !== 'undefined') return globalThis.__km_napi_udswindows;\" + " +
            "\"if (typeof process === 'undefined' || !process.versions || !process.versions.node) { if (typeof globalThis !== 'undefined') globalThis.__km_napi_udswindows = null; return null; }\" + " +
            "\"var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor);\" + " +
            "\"var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null);\" + " +
            "\"if (!req) { if (typeof globalThis !== 'undefined') globalThis.__km_napi_udswindows = null; return null; }\" + " +
            "\"try { var pkg = req('@kotlinmania/ffi-native-bindings'); if (typeof globalThis !== 'undefined') globalThis.__km_napi_udswindows = pkg; return pkg; } catch (_) {}\" + " +
            "\"var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.';\" + " +
            "\"var rels = ['ffi_native.node', 'src/js/node-ffi/dist/build/Release/ffi_native.node', 'src/js/node-ffi/dist/build/Debug/ffi_native.node', 'build/js/node_modules/@kotlinmania/ffi-native-bindings/build/Release/ffi_native.node'];\" + " +
            "\"for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { var loaded = req(c); if (typeof globalThis !== 'undefined') globalThis.__km_napi_udswindows = loaded; return loaded; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; }\" + " +
            "\"if (typeof globalThis !== 'undefined') globalThis.__km_napi_udswindows = null; return null;\"" +
            "))()",
    )

private var jsFallbackLastError: Int = 10047

private val jsPendingThreadQueue: ArrayDeque<JoinHandle> = ArrayDeque()

private fun pumpPendingJsThreads() {
    while (jsPendingThreadQueue.isNotEmpty()) {
        val next = jsPendingThreadQueue.removeFirst()
        next.runIfPending()
    }
}

public actual class JoinHandle internal constructor(
    private val block: () -> Unit,
) {
    private var completed: Boolean = false
    private var thrown: Throwable? = null

    internal fun runIfPending() {
        if (completed) return
        completed = true
        try {
            block()
        } catch (err: Throwable) {
            thrown = err
        }
    }

    public actual fun join(): Result<Unit, Unit> {
        runIfPending()
        return if (thrown == null) {
            Result.Ok(Unit)
        } else {
            Result.Err(Unit)
        }
    }
}

public actual fun spawnThread(block: () -> Unit): JoinHandle {
    val handle = JoinHandle(block)
    jsPendingThreadQueue.addLast(handle)
    return handle
}

private fun readLinearBytes(
    addr: Long,
    len: Int,
): Uint8Array {
    val out = Uint8Array(len)
    if (addr != 0L && len > 0) {
        for (i in 0 until len) {
            out[i] = kmLoadU8(addr + i).toByte()
        }
    }
    return out
}

private fun writeLinearBytes(
    addr: Long,
    src: Uint8Array,
    len: Int,
) {
    if (addr != 0L && len > 0) {
        val bound = minOf(len, src.length)
        for (i in 0 until bound) {
            kmStoreU8(addr + i, src[i].toUByte())
        }
    }
}

internal actual fun hasKernelAfUnixHost(): Boolean =
    ffiNapiAddon != null && (ffiNapiAddon.udswindowsHostKind() as Int) != 0

internal actual fun wsaGetLastError(): Int =
    if (ffiNapiAddon != null) {
        ffiNapiAddon.udswindowsWsaGetLastError() as Int
    } else {
        jsFallbackLastError
    }

internal actual fun wsaSetLastError(err: Int) {
    jsFallbackLastError = err
    if (ffiNapiAddon != null) {
        ffiNapiAddon.udswindowsWsaSetLastError(err)
    }
}

internal actual fun winGetLastError(): Int =
    if (ffiNapiAddon != null) {
        ffiNapiAddon.udswindowsGetLastError() as Int
    } else {
        jsFallbackLastError
    }

internal actual fun wsaStartup(
    versionRequested: UShort,
    wsaDataOut: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 0
        return 0
    }
    val buf = Uint8Array(408)
    val rc = ffiNapiAddon.udswindowsWsaStartup(versionRequested.toInt(), buf) as Int
    if (wsaDataOut.rawAddress != 0L) {
        writeLinearBytes(wsaDataOut.rawAddress, buf, 408)
    }
    return rc
}

internal actual fun wsaSocketW(
    af: Int,
    sockType: Int,
    protocol: Int,
    protocolInfo: MutPtr,
    group: UInt,
    flags: UInt,
): ULong {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10047
        return INVALID_SOCKET
    }
    val protoBuf =
        if (protocolInfo.rawAddress != 0L) {
            readLinearBytes(protocolInfo.rawAddress, 628)
        } else {
            null
        }
    val sStr =
        ffiNapiAddon.udswindowsWsaSocketW(
            af,
            sockType,
            protocol,
            protoBuf,
            group.toDouble(),
            flags.toDouble(),
        ) as String
    return sStr.toULong()
}

internal actual fun setHandleInformation(
    handle: ULong,
    mask: UInt,
    flags: UInt,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return 0
    }
    return ffiNapiAddon.udswindowsSetHandleInformation(
        handle.toString(),
        mask.toDouble(),
        flags.toDouble(),
    ) as Int
}

internal actual fun getCurrentProcessId(): UInt =
    if (ffiNapiAddon != null) {
        (ffiNapiAddon.udswindowsGetCurrentProcessId() as Double).toLong().toUInt()
    } else {
        1u
    }

internal actual fun wsaDuplicateSocketW(
    s: ULong,
    processId: UInt,
    protocolInfoOut: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val protoBuf = Uint8Array(628)
    val rc = ffiNapiAddon.udswindowsWsaDuplicateSocketW(s.toString(), processId.toDouble(), protoBuf) as Int
    if (rc == 0 && protocolInfoOut.rawAddress != 0L) {
        writeLinearBytes(protocolInfoOut.rawAddress, protoBuf, 628)
    }
    return rc
}

internal actual fun winsockBind(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10047
        return SOCKET_ERROR
    }
    val nameBuf = readLinearBytes(name.rawAddress, maxOf(namelen, 0))
    return ffiNapiAddon.udswindowsBind(s.toString(), nameBuf, namelen) as Int
}

internal actual fun winsockListen(
    s: ULong,
    backlog: Int,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    return ffiNapiAddon.udswindowsListen(s.toString(), backlog) as Int
}

internal actual fun winsockAccept(
    s: ULong,
    addr: MutPtr,
    addrlen: MutPtr,
): ULong {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return INVALID_SOCKET
    }
    val initialLen = if (addrlen.rawAddress != 0L) kmLoadU32(addrlen.rawAddress).toInt() else 0
    val addrBuf = if (addr.rawAddress != 0L && initialLen > 0) Uint8Array(initialLen) else null
    val res = ffiNapiAddon.udswindowsAccept(s.toString(), addrBuf, initialLen)
    val accepted = (res.socket as String).toULong()
    val outLen = res.len as Int
    if (accepted != INVALID_SOCKET) {
        if (addrBuf != null && addr.rawAddress != 0L) {
            writeLinearBytes(addr.rawAddress, addrBuf, minOf(initialLen, 110))
        }
        if (addrlen.rawAddress != 0L) {
            kmStoreU32(addrlen.rawAddress, outLen.toUInt())
        }
    }
    return accepted
}

internal actual fun winsockConnect(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10047
        return SOCKET_ERROR
    }
    val nameBuf = readLinearBytes(name.rawAddress, maxOf(namelen, 0))
    return ffiNapiAddon.udswindowsConnect(s.toString(), nameBuf, namelen) as Int
}

internal actual fun winsockClosesocket(s: ULong): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    return ffiNapiAddon.udswindowsClosesocket(s.toString()) as Int
}

internal actual fun winsockRecv(
    s: ULong,
    buf: MutPtr,
    len: Int,
    flags: Int,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    if (jsPendingThreadQueue.isNotEmpty()) {
        pumpPendingJsThreads()
    }
    val safeLen = maxOf(len, 0)
    val jsBuf = Uint8Array(safeLen)
    val n = ffiNapiAddon.udswindowsRecv(s.toString(), jsBuf, safeLen, flags) as Int
    if (n > 0 && buf.rawAddress != 0L) {
        writeLinearBytes(buf.rawAddress, jsBuf, n)
    }
    return n
}

internal actual fun winsockSend(
    s: ULong,
    buf: ConstPtr,
    len: Int,
    flags: Int,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val safeLen = maxOf(len, 0)
    val jsBuf = readLinearBytes(buf.rawAddress, safeLen)
    return ffiNapiAddon.udswindowsSend(s.toString(), jsBuf, safeLen, flags) as Int
}

internal actual fun winsockIoctlsocket(
    s: ULong,
    cmd: Int,
    argp: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val initialArg = if (argp.rawAddress != 0L) kmLoadU32(argp.rawAddress) else 0u
    val res = ffiNapiAddon.udswindowsIoctlsocket(s.toString(), cmd, initialArg.toDouble())
    if (argp.rawAddress != 0L) {
        kmStoreU32(argp.rawAddress, (res.arg as Double).toLong().toUInt())
    }
    return res.rc as Int
}

internal actual fun winsockShutdown(
    s: ULong,
    how: Int,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    return ffiNapiAddon.udswindowsShutdown(s.toString(), how) as Int
}

internal actual fun winsockGetsockname(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val cap = if (namelen.rawAddress != 0L) kmLoadU32(namelen.rawAddress).toInt() else 110
    val jsBuf = Uint8Array(maxOf(cap, 110))
    val res = ffiNapiAddon.udswindowsGetsockname(s.toString(), jsBuf, cap)
    val rc = res.rc as Int
    if (rc == 0) {
        if (name.rawAddress != 0L) {
            writeLinearBytes(name.rawAddress, jsBuf, minOf(cap, 110))
        }
        if (namelen.rawAddress != 0L) {
            kmStoreU32(namelen.rawAddress, (res.len as Int).toUInt())
        }
    }
    return rc
}

internal actual fun winsockGetpeername(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val cap = if (namelen.rawAddress != 0L) kmLoadU32(namelen.rawAddress).toInt() else 110
    val jsBuf = Uint8Array(maxOf(cap, 110))
    val res = ffiNapiAddon.udswindowsGetpeername(s.toString(), jsBuf, cap)
    val rc = res.rc as Int
    if (rc == 0) {
        if (name.rawAddress != 0L) {
            writeLinearBytes(name.rawAddress, jsBuf, minOf(cap, 110))
        }
        if (namelen.rawAddress != 0L) {
            kmStoreU32(namelen.rawAddress, (res.len as Int).toUInt())
        }
    }
    return rc
}

internal actual fun winsockSetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: ConstPtr,
    optlen: Int,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val jsOpt = if (optval.rawAddress != 0L && optlen > 0) readLinearBytes(optval.rawAddress, optlen) else null
    return ffiNapiAddon.udswindowsSetsockopt(s.toString(), level, optname, jsOpt, optlen) as Int
}

internal actual fun winsockGetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: MutPtr,
    optlen: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val cap = if (optlen.rawAddress != 0L) kmLoadU32(optlen.rawAddress).toInt() else 0
    val jsOpt = Uint8Array(maxOf(cap, 4))
    val res = ffiNapiAddon.udswindowsGetsockopt(s.toString(), level, optname, jsOpt, cap)
    val rc = res.rc as Int
    if (rc == 0) {
        val outLen = res.len as Int
        if (optval.rawAddress != 0L) {
            writeLinearBytes(optval.rawAddress, jsOpt, minOf(cap, outLen))
        }
        if (optlen.rawAddress != 0L) {
            kmStoreU32(optlen.rawAddress, outLen.toUInt())
        }
    }
    return rc
}

internal actual fun winsockWsaRecv(
    s: ULong,
    wsaBuf: MutPtr,
    bufCount: UInt,
    bytesRecvdOut: MutPtr,
    flagsInout: MutPtr,
    overlapped: MutPtr,
): Int {
    if (ffiNapiAddon == null || bufCount == 0u) {
        jsFallbackLastError = if (ffiNapiAddon == null) 10038 else 10022
        return SOCKET_ERROR
    }
    if (jsPendingThreadQueue.isNotEmpty()) {
        pumpPendingJsThreads()
    }
    val bufLen = kmLoadU32(wsaBuf.rawAddress).toInt()
    val bufAddr = kmLoadU64(wsaBuf.rawAddress + 8).toLong()
    val dataArr = Uint8Array(maxOf(bufLen, 0))
    val ovlArr = if (overlapped.rawAddress != 0L) readLinearBytes(overlapped.rawAddress, 32) else null
    val initialFlags = if (flagsInout.rawAddress != 0L) kmLoadU32(flagsInout.rawAddress) else 0u
    val res = ffiNapiAddon.udswindowsWsaRecv(s.toString(), dataArr, bufLen, initialFlags.toDouble(), ovlArr)
    val rc = res.rc as Int
    val recvd = (res.recvd as Double).toLong().toUInt()
    val outFlags = (res.flags as Double).toLong().toUInt()
    if (rc == 0 && recvd > 0u && bufAddr != 0L) {
        writeLinearBytes(bufAddr, dataArr, recvd.toInt())
    }
    if (bytesRecvdOut.rawAddress != 0L) {
        kmStoreU32(bytesRecvdOut.rawAddress, recvd)
    }
    if (flagsInout.rawAddress != 0L) {
        kmStoreU32(flagsInout.rawAddress, outFlags)
    }
    if (ovlArr != null && overlapped.rawAddress != 0L) {
        writeLinearBytes(overlapped.rawAddress, ovlArr, 32)
    }
    return rc
}

internal actual fun winsockWsaSend(
    s: ULong,
    wsaBuf: ConstPtr,
    bufCount: UInt,
    bytesSentOut: MutPtr,
    flags: UInt,
    overlapped: MutPtr,
): Int {
    if (ffiNapiAddon == null || bufCount == 0u) {
        jsFallbackLastError = if (ffiNapiAddon == null) 10038 else 10022
        return SOCKET_ERROR
    }
    val bufLen = kmLoadU32(wsaBuf.rawAddress).toInt()
    val bufAddr = kmLoadU64(wsaBuf.rawAddress + 8).toLong()
    val dataArr = readLinearBytes(bufAddr, maxOf(bufLen, 0))
    val ovlArr = if (overlapped.rawAddress != 0L) readLinearBytes(overlapped.rawAddress, 32) else null
    val res = ffiNapiAddon.udswindowsWsaSend(s.toString(), dataArr, bufLen, flags.toDouble(), ovlArr)
    val rc = res.rc as Int
    val sent = (res.sent as Double).toLong().toUInt()
    if (bytesSentOut.rawAddress != 0L) {
        kmStoreU32(bytesSentOut.rawAddress, sent)
    }
    if (ovlArr != null && overlapped.rawAddress != 0L) {
        writeLinearBytes(overlapped.rawAddress, ovlArr, 32)
    }
    return rc
}

internal actual fun winsockWsaGetOverlappedResult(
    s: ULong,
    overlapped: MutPtr,
    transferredOut: MutPtr,
    waitFlag: Int,
    flagsOut: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return 0
    }
    val ovlArr = if (overlapped.rawAddress != 0L) readLinearBytes(overlapped.rawAddress, 32) else null
    val res = ffiNapiAddon.udswindowsWsaGetOverlappedResult(s.toString(), ovlArr, waitFlag)
    val rc = res.rc as Int
    if (rc != 0) {
        if (transferredOut.rawAddress != 0L) {
            kmStoreU32(transferredOut.rawAddress, (res.transferred as Double).toLong().toUInt())
        }
        if (flagsOut.rawAddress != 0L) {
            kmStoreU32(flagsOut.rawAddress, (res.flags as Double).toLong().toUInt())
        }
    }
    return rc
}

internal actual fun winsockWsaIoctlExtensionPtr(
    s: ULong,
    guid16Bytes: ConstPtr,
    fnPtrOut: MutPtr,
    bytesReturnedOut: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return SOCKET_ERROR
    }
    val guidArr = readLinearBytes(guid16Bytes.rawAddress, 16)
    val res = ffiNapiAddon.udswindowsWsaIoctlExtensionPtr(s.toString(), guidArr)
    val rc = res.rc as Int
    if (rc == 0) {
        if (fnPtrOut.rawAddress != 0L) {
            kmStoreU64(fnPtrOut.rawAddress, (res.fnPtr as String).toULong())
        }
        if (bytesReturnedOut.rawAddress != 0L) {
            kmStoreU32(bytesReturnedOut.rawAddress, (res.bytes as Double).toLong().toUInt())
        }
    }
    return rc
}

internal actual fun winsockCallConnectEx(
    fnPtr: ULong,
    s: ULong,
    name: ConstPtr,
    namelen: Int,
    sendBuf: ConstPtr,
    sendDataLen: UInt,
    bytesSentOut: MutPtr,
    overlapped: MutPtr,
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return 0
    }
    val nameArr = readLinearBytes(name.rawAddress, maxOf(namelen, 0))
    val sendArr =
        if (sendDataLen > 0u && sendBuf.rawAddress != 0L) {
            readLinearBytes(sendBuf.rawAddress, sendDataLen.toInt())
        } else {
            null
        }
    val ovlArr = if (overlapped.rawAddress != 0L) readLinearBytes(overlapped.rawAddress, 32) else null
    val res =
        ffiNapiAddon.udswindowsCallConnectEx(
            fnPtr.toString(),
            s.toString(),
            nameArr,
            namelen,
            sendArr,
            sendDataLen.toDouble(),
            ovlArr,
        )
    val rc = res.rc as Int
    if (bytesSentOut.rawAddress != 0L) {
        kmStoreU32(bytesSentOut.rawAddress, (res.sent as Double).toLong().toUInt())
    }
    if (ovlArr != null && overlapped.rawAddress != 0L) {
        writeLinearBytes(overlapped.rawAddress, ovlArr, 32)
    }
    return rc
}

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
): Int {
    if (ffiNapiAddon == null) {
        jsFallbackLastError = 10038
        return 0
    }
    val totalOut = (recvDataLen + localAddrLen + remoteAddrLen).toInt()
    val outArr = Uint8Array(maxOf(totalOut, 288))
    val ovlArr = if (overlapped.rawAddress != 0L) readLinearBytes(overlapped.rawAddress, 32) else null
    val res =
        ffiNapiAddon.udswindowsCallAcceptEx(
            fnPtr.toString(),
            listenSock.toString(),
            acceptSock.toString(),
            outArr,
            recvDataLen.toDouble(),
            localAddrLen.toDouble(),
            remoteAddrLen.toDouble(),
            ovlArr,
        )
    val rc = res.rc as Int
    if (outputBuf.rawAddress != 0L && totalOut > 0) {
        writeLinearBytes(outputBuf.rawAddress, outArr, totalOut)
    }
    if (bytesReceivedOut.rawAddress != 0L) {
        kmStoreU32(bytesReceivedOut.rawAddress, (res.recvd as Double).toLong().toUInt())
    }
    if (ovlArr != null && overlapped.rawAddress != 0L) {
        writeLinearBytes(overlapped.rawAddress, ovlArr, 32)
    }
    return rc
}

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
    if (ffiNapiAddon == null || buffer.rawAddress == 0L) {
        return
    }
    val totalLen = (recvDataLen + localAddrLen + remoteAddrLen).toInt()
    val bufArr = readLinearBytes(buffer.rawAddress, maxOf(totalLen, 288))
    val res =
        ffiNapiAddon.udswindowsCallGetAcceptExSockaddrs(
            fnPtr.toString(),
            bufArr,
            recvDataLen.toDouble(),
            localAddrLen.toDouble(),
            remoteAddrLen.toDouble(),
        )
    val localOff = (res.localOffset as Double).toLong()
    val remoteOff = (res.remoteOffset as Double).toLong()
    val localLen = res.localLen as Int
    val remoteLen = res.remoteLen as Int
    if (localSockaddrOut.rawAddress != 0L) {
        kmStoreU64(localSockaddrOut.rawAddress, (buffer.rawAddress + localOff).toULong())
    }
    if (localLenOut.rawAddress != 0L) {
        kmStoreU32(localLenOut.rawAddress, localLen.toUInt())
    }
    if (remoteSockaddrOut.rawAddress != 0L) {
        kmStoreU64(remoteSockaddrOut.rawAddress, (buffer.rawAddress + remoteOff).toULong())
    }
    if (remoteLenOut.rawAddress != 0L) {
        kmStoreU32(remoteLenOut.rawAddress, remoteLen.toUInt())
    }
}
