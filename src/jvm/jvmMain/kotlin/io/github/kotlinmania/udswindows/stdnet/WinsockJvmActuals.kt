@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicReference

private object WinsockJniLoader {
    init {
        loadNativeLibrary()
    }

    fun ensureLoaded() {
        // Ensures the static initializer runs once before any JNI bridge call.
    }

    private fun loadNativeLibrary() {
        val osRaw = System.getProperty("os.name", "").lowercase()
        val archRaw = System.getProperty("os.arch", "").lowercase()
        val hostPlatform =
            when {
                osRaw.contains("win") -> "windows"
                osRaw.contains("mac") || osRaw.contains("darwin") -> "macos"
                else -> "linux"
            }
        val hostArch =
            when {
                archRaw == "aarch64" || archRaw == "arm64" -> "aarch64"
                archRaw == "amd64" || archRaw == "x86_64" -> "x86_64"
                else -> archRaw
            }
        val libFileName =
            when (hostPlatform) {
                "windows" -> "ffi_jni.dll"
                "macos" -> "libffi_jni.dylib"
                else -> "libffi_jni.so"
            }
        val wantDebug =
            System.getenv("KOTLINMANIA_FFI_DEBUG")?.lowercase() in setOf("1", "true", "yes") ||
                System.getProperty("kotlinmania.ffi.debug", "").lowercase() in setOf("1", "true", "yes")
        val pathSep = System.getProperty("path.separator", ":")
        val libPathProp = System.getProperty("java.library.path", "")
        for (dirEntry in libPathProp.split(pathSep)) {
            if (dirEntry.isEmpty()) continue
            val candidates =
                if (wantDebug) {
                    listOf(File(dirEntry, "debug/$libFileName"), File(dirEntry, libFileName))
                } else {
                    listOf(File(dirEntry, libFileName))
                }
            for (candidate in candidates) {
                if (candidate.isFile) {
                    System.load(candidate.absolutePath)
                    return
                }
            }
        }
        val resourcePaths =
            if (wantDebug) {
                listOf(
                    "io/github/kotlinmania/udswindows/native/$hostPlatform-$hostArch/debug/$libFileName",
                    "io/github/kotlinmania/udswindows/native/$hostPlatform-$hostArch/$libFileName",
                )
            } else {
                listOf("io/github/kotlinmania/udswindows/native/$hostPlatform-$hostArch/$libFileName")
            }
        for (resourcePath in resourcePaths) {
            val stream = WinsockJniLoader::class.java.classLoader?.getResourceAsStream(resourcePath) ?: continue
            val suffix = "." + libFileName.substringAfterLast('.')
            val extracted = Files.createTempFile("udswindows_ffi_jni-", suffix).toFile()
            extracted.deleteOnExit()
            stream.use { input ->
                extracted.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            System.load(extracted.absolutePath)
            return
        }
        System.loadLibrary("ffi_jni")
    }
}

private object WinsockJniBridge {
    init {
        WinsockJniLoader.ensureLoaded()
    }

    @JvmStatic
    external fun udswindowsHostKind(): Int

    @JvmStatic
    external fun udswindowsWsaGetLastError(): Int

    @JvmStatic
    external fun udswindowsWsaSetLastError(err: Int)

    @JvmStatic
    external fun udswindowsGetLastError(): Int

    @JvmStatic
    external fun udswindowsWsaStartup(
        versionRequested: Int,
        wsaDataOut: Long,
    ): Int

    @JvmStatic
    external fun udswindowsWsaSocketW(
        af: Int,
        sockType: Int,
        protocol: Int,
        protocolInfo: Long,
        group: Int,
        flags: Int,
    ): Long

    @JvmStatic
    external fun udswindowsSetHandleInformation(
        handle: Long,
        mask: Int,
        flags: Int,
    ): Int

    @JvmStatic
    external fun udswindowsGetCurrentProcessId(): Int

    @JvmStatic
    external fun udswindowsWsaDuplicateSocketW(
        s: Long,
        processId: Int,
        protocolInfoOut: Long,
    ): Int

    @JvmStatic
    external fun udswindowsBind(
        s: Long,
        name: Long,
        namelen: Int,
    ): Int

    @JvmStatic
    external fun udswindowsListen(
        s: Long,
        backlog: Int,
    ): Int

    @JvmStatic
    external fun udswindowsAccept(
        s: Long,
        addr: Long,
        addrlenPtr: Long,
    ): Long

    @JvmStatic
    external fun udswindowsConnect(
        s: Long,
        name: Long,
        namelen: Int,
    ): Int

    @JvmStatic
    external fun udswindowsClosesocket(s: Long): Int

    @JvmStatic
    external fun udswindowsRecv(
        s: Long,
        buf: Long,
        len: Int,
        flags: Int,
    ): Int

    @JvmStatic
    external fun udswindowsSend(
        s: Long,
        buf: Long,
        len: Int,
        flags: Int,
    ): Int

    @JvmStatic
    external fun udswindowsIoctlsocket(
        s: Long,
        cmd: Int,
        argpPtr: Long,
    ): Int

    @JvmStatic
    external fun udswindowsShutdown(
        s: Long,
        how: Int,
    ): Int

    @JvmStatic
    external fun udswindowsGetsockname(
        s: Long,
        name: Long,
        namelenPtr: Long,
    ): Int

    @JvmStatic
    external fun udswindowsGetpeername(
        s: Long,
        name: Long,
        namelenPtr: Long,
    ): Int

    @JvmStatic
    external fun udswindowsSetsockopt(
        s: Long,
        level: Int,
        optname: Int,
        optval: Long,
        optlen: Int,
    ): Int

    @JvmStatic
    external fun udswindowsGetsockopt(
        s: Long,
        level: Int,
        optname: Int,
        optval: Long,
        optlenPtr: Long,
    ): Int

    @JvmStatic
    external fun udswindowsWsaRecv(
        s: Long,
        wsaBuf: Long,
        bufCount: Int,
        bytesRecvdOutPtr: Long,
        flagsInoutPtr: Long,
        overlapped: Long,
    ): Int

    @JvmStatic
    external fun udswindowsWsaSend(
        s: Long,
        wsaBuf: Long,
        bufCount: Int,
        bytesSentOutPtr: Long,
        flags: Int,
        overlapped: Long,
    ): Int

    @JvmStatic
    external fun udswindowsWsaGetOverlappedResult(
        s: Long,
        overlapped: Long,
        transferredOutPtr: Long,
        waitFlag: Int,
        flagsOutPtr: Long,
    ): Int

    @JvmStatic
    external fun udswindowsWsaIoctlExtensionPtr(
        s: Long,
        guidPtr: Long,
        fnPtrOutPtr: Long,
        bytesReturnedOutPtr: Long,
    ): Int

    @JvmStatic
    external fun udswindowsCallConnectEx(
        fnPtr: Long,
        s: Long,
        name: Long,
        namelen: Int,
        sendBuf: Long,
        sendDataLen: Int,
        bytesSentOutPtr: Long,
        overlapped: Long,
    ): Int

    @JvmStatic
    external fun udswindowsCallAcceptEx(
        fnPtr: Long,
        listenSock: Long,
        acceptSock: Long,
        outputBuf: Long,
        recvDataLen: Int,
        localAddrLen: Int,
        remoteAddrLen: Int,
        bytesReceivedOutPtr: Long,
        overlapped: Long,
    ): Int

    @JvmStatic
    external fun udswindowsCallGetAcceptExSockaddrs(
        fnPtr: Long,
        buffer: Long,
        recvDataLen: Int,
        localAddrLen: Int,
        remoteAddrLen: Int,
        localSockaddrOutPtr: Long,
        localLenOutPtr: Long,
        remoteSockaddrOutPtr: Long,
        remoteLenOutPtr: Long,
    )
}

public actual class JoinHandle internal constructor(
    private val thread: Thread,
    private val failure: AtomicReference<Throwable?>,
) {
    public actual fun join(): Result<Unit, Unit> {
        thread.join()
        return if (failure.get() == null) {
            Result.Ok(Unit)
        } else {
            Result.Err(Unit)
        }
    }
}

public actual fun spawnThread(block: () -> Unit): JoinHandle {
    val failure = AtomicReference<Throwable?>(null)
    val t =
        Thread {
            try {
                block()
            } catch (err: Throwable) {
                failure.set(err)
            }
        }
    t.isDaemon = true
    t.start()
    return JoinHandle(t, failure)
}

internal actual fun hasKernelAfUnixHost(): Boolean = WinsockJniBridge.udswindowsHostKind() != 0

internal actual fun wsaGetLastError(): Int = WinsockJniBridge.udswindowsWsaGetLastError()

internal actual fun wsaSetLastError(err: Int) {
    WinsockJniBridge.udswindowsWsaSetLastError(err)
}

internal actual fun winGetLastError(): Int = WinsockJniBridge.udswindowsGetLastError()

internal actual fun wsaStartup(
    versionRequested: UShort,
    wsaDataOut: MutPtr,
): Int = WinsockJniBridge.udswindowsWsaStartup(versionRequested.toInt(), wsaDataOut.rawAddress)

internal actual fun wsaSocketW(
    af: Int,
    sockType: Int,
    protocol: Int,
    protocolInfo: MutPtr,
    group: UInt,
    flags: UInt,
): ULong =
    WinsockJniBridge
        .udswindowsWsaSocketW(
            af,
            sockType,
            protocol,
            protocolInfo.rawAddress,
            group.toInt(),
            flags.toInt(),
        ).toULong()

internal actual fun setHandleInformation(
    handle: ULong,
    mask: UInt,
    flags: UInt,
): Int = WinsockJniBridge.udswindowsSetHandleInformation(handle.toLong(), mask.toInt(), flags.toInt())

internal actual fun getCurrentProcessId(): UInt = WinsockJniBridge.udswindowsGetCurrentProcessId().toUInt()

internal actual fun wsaDuplicateSocketW(
    s: ULong,
    processId: UInt,
    protocolInfoOut: MutPtr,
): Int = WinsockJniBridge.udswindowsWsaDuplicateSocketW(s.toLong(), processId.toInt(), protocolInfoOut.rawAddress)

internal actual fun winsockBind(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int = WinsockJniBridge.udswindowsBind(s.toLong(), name.rawAddress, namelen)

internal actual fun winsockListen(
    s: ULong,
    backlog: Int,
): Int = WinsockJniBridge.udswindowsListen(s.toLong(), backlog)

internal actual fun winsockAccept(
    s: ULong,
    addr: MutPtr,
    addrlen: MutPtr,
): ULong = WinsockJniBridge.udswindowsAccept(s.toLong(), addr.rawAddress, addrlen.rawAddress).toULong()

internal actual fun winsockConnect(
    s: ULong,
    name: ConstPtr,
    namelen: Int,
): Int = WinsockJniBridge.udswindowsConnect(s.toLong(), name.rawAddress, namelen)

internal actual fun winsockClosesocket(s: ULong): Int = WinsockJniBridge.udswindowsClosesocket(s.toLong())

internal actual fun winsockRecv(
    s: ULong,
    buf: MutPtr,
    len: Int,
    flags: Int,
): Int = WinsockJniBridge.udswindowsRecv(s.toLong(), buf.rawAddress, len, flags)

internal actual fun winsockSend(
    s: ULong,
    buf: ConstPtr,
    len: Int,
    flags: Int,
): Int = WinsockJniBridge.udswindowsSend(s.toLong(), buf.rawAddress, len, flags)

internal actual fun winsockIoctlsocket(
    s: ULong,
    cmd: Int,
    argp: MutPtr,
): Int = WinsockJniBridge.udswindowsIoctlsocket(s.toLong(), cmd, argp.rawAddress)

internal actual fun winsockShutdown(
    s: ULong,
    how: Int,
): Int = WinsockJniBridge.udswindowsShutdown(s.toLong(), how)

internal actual fun winsockGetsockname(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int = WinsockJniBridge.udswindowsGetsockname(s.toLong(), name.rawAddress, namelen.rawAddress)

internal actual fun winsockGetpeername(
    s: ULong,
    name: MutPtr,
    namelen: MutPtr,
): Int = WinsockJniBridge.udswindowsGetpeername(s.toLong(), name.rawAddress, namelen.rawAddress)

internal actual fun winsockSetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: ConstPtr,
    optlen: Int,
): Int = WinsockJniBridge.udswindowsSetsockopt(s.toLong(), level, optname, optval.rawAddress, optlen)

internal actual fun winsockGetsockopt(
    s: ULong,
    level: Int,
    optname: Int,
    optval: MutPtr,
    optlen: MutPtr,
): Int = WinsockJniBridge.udswindowsGetsockopt(s.toLong(), level, optname, optval.rawAddress, optlen.rawAddress)

internal actual fun winsockWsaRecv(
    s: ULong,
    wsaBuf: MutPtr,
    bufCount: UInt,
    bytesRecvdOut: MutPtr,
    flagsInout: MutPtr,
    overlapped: MutPtr,
): Int =
    WinsockJniBridge.udswindowsWsaRecv(
        s.toLong(),
        wsaBuf.rawAddress,
        bufCount.toInt(),
        bytesRecvdOut.rawAddress,
        flagsInout.rawAddress,
        overlapped.rawAddress,
    )

internal actual fun winsockWsaSend(
    s: ULong,
    wsaBuf: ConstPtr,
    bufCount: UInt,
    bytesSentOut: MutPtr,
    flags: UInt,
    overlapped: MutPtr,
): Int =
    WinsockJniBridge.udswindowsWsaSend(
        s.toLong(),
        wsaBuf.rawAddress,
        bufCount.toInt(),
        bytesSentOut.rawAddress,
        flags.toInt(),
        overlapped.rawAddress,
    )

internal actual fun winsockWsaGetOverlappedResult(
    s: ULong,
    overlapped: MutPtr,
    transferredOut: MutPtr,
    waitFlag: Int,
    flagsOut: MutPtr,
): Int =
    WinsockJniBridge.udswindowsWsaGetOverlappedResult(
        s.toLong(),
        overlapped.rawAddress,
        transferredOut.rawAddress,
        waitFlag,
        flagsOut.rawAddress,
    )

internal actual fun winsockWsaIoctlExtensionPtr(
    s: ULong,
    guid16Bytes: ConstPtr,
    fnPtrOut: MutPtr,
    bytesReturnedOut: MutPtr,
): Int =
    WinsockJniBridge.udswindowsWsaIoctlExtensionPtr(
        s.toLong(),
        guid16Bytes.rawAddress,
        fnPtrOut.rawAddress,
        bytesReturnedOut.rawAddress,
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
    WinsockJniBridge.udswindowsCallConnectEx(
        fnPtr.toLong(),
        s.toLong(),
        name.rawAddress,
        namelen,
        sendBuf.rawAddress,
        sendDataLen.toInt(),
        bytesSentOut.rawAddress,
        overlapped.rawAddress,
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
    WinsockJniBridge.udswindowsCallAcceptEx(
        fnPtr.toLong(),
        listenSock.toLong(),
        acceptSock.toLong(),
        outputBuf.rawAddress,
        recvDataLen.toInt(),
        localAddrLen.toInt(),
        remoteAddrLen.toInt(),
        bytesReceivedOut.rawAddress,
        overlapped.rawAddress,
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
    WinsockJniBridge.udswindowsCallGetAcceptExSockaddrs(
        fnPtr.toLong(),
        buffer.rawAddress,
        recvDataLen.toInt(),
        localAddrLen.toInt(),
        remoteAddrLen.toInt(),
        localSockaddrOut.rawAddress,
        localLenOut.rawAddress,
        remoteSockaddrOut.rawAddress,
        remoteLenOut.rawAddress,
    )
}
