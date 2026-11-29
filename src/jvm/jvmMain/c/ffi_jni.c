#include <jni.h>
#include "ffi_core.h"

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsHostKind(
    JNIEnv* env,
    jclass clazz
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_host_kind();
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaGetLastError(
    JNIEnv* env,
    jclass clazz
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_wsa_get_last_error();
}

JNIEXPORT void JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaSetLastError(
    JNIEnv* env,
    jclass clazz,
    jint err
) {
    (void)env;
    (void)clazz;
    udswindows_core_wsa_set_last_error((int)err);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsGetLastError(
    JNIEnv* env,
    jclass clazz
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_get_last_error();
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaStartup(
    JNIEnv* env,
    jclass clazz,
    jint versionRequested,
    jlong wsaDataOut
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_wsa_startup(
        (uint16_t)versionRequested,
        (void*)(uintptr_t)wsaDataOut
    );
}

JNIEXPORT jlong JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaSocketW(
    JNIEnv* env,
    jclass clazz,
    jint af,
    jint sockType,
    jint protocol,
    jlong protocolInfo,
    jint group,
    jint flags
) {
    (void)env;
    (void)clazz;
    return (jlong)udswindows_core_wsa_socket_w(
        (int)af,
        (int)sockType,
        (int)protocol,
        (void*)(uintptr_t)protocolInfo,
        (uint32_t)group,
        (uint32_t)flags
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsSetHandleInformation(
    JNIEnv* env,
    jclass clazz,
    jlong handle,
    jint mask,
    jint flags
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_set_handle_information(
        (uint64_t)handle,
        (uint32_t)mask,
        (uint32_t)flags
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsGetCurrentProcessId(
    JNIEnv* env,
    jclass clazz
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_get_current_process_id();
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaDuplicateSocketW(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jint processId,
    jlong protocolInfoOut
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_wsa_duplicate_socket_w(
        (uint64_t)s,
        (uint32_t)processId,
        (void*)(uintptr_t)protocolInfoOut
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsBind(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong name,
    jint namelen
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_bind(
        (uint64_t)s,
        (const void*)(uintptr_t)name,
        (int)namelen
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsListen(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jint backlog
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_listen((uint64_t)s, (int)backlog);
}

JNIEXPORT jlong JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsAccept(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong addr,
    jlong addrlenPtr
) {
    (void)env;
    (void)clazz;
    return (jlong)udswindows_core_accept(
        (uint64_t)s,
        (void*)(uintptr_t)addr,
        (int*)(uintptr_t)addrlenPtr
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsConnect(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong name,
    jint namelen
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_connect(
        (uint64_t)s,
        (const void*)(uintptr_t)name,
        (int)namelen
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsClosesocket(
    JNIEnv* env,
    jclass clazz,
    jlong s
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_closesocket((uint64_t)s);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsRecv(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong buf,
    jint len,
    jint flags
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_recv(
        (uint64_t)s,
        (void*)(uintptr_t)buf,
        (int)len,
        (int)flags
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsSend(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong buf,
    jint len,
    jint flags
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_send(
        (uint64_t)s,
        (const void*)(uintptr_t)buf,
        (int)len,
        (int)flags
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsIoctlsocket(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jint cmd,
    jlong argpPtr
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_ioctlsocket(
        (uint64_t)s,
        (int)cmd,
        (uint32_t*)(uintptr_t)argpPtr
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsShutdown(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jint how
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_shutdown((uint64_t)s, (int)how);
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsGetsockname(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong name,
    jlong namelenPtr
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_getsockname(
        (uint64_t)s,
        (void*)(uintptr_t)name,
        (int*)(uintptr_t)namelenPtr
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsGetpeername(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong name,
    jlong namelenPtr
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_getpeername(
        (uint64_t)s,
        (void*)(uintptr_t)name,
        (int*)(uintptr_t)namelenPtr
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsSetsockopt(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jint level,
    jint optname,
    jlong optval,
    jint optlen
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_setsockopt(
        (uint64_t)s,
        (int)level,
        (int)optname,
        (const void*)(uintptr_t)optval,
        (int)optlen
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsGetsockopt(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jint level,
    jint optname,
    jlong optval,
    jlong optlenPtr
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_getsockopt(
        (uint64_t)s,
        (int)level,
        (int)optname,
        (void*)(uintptr_t)optval,
        (int*)(uintptr_t)optlenPtr
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaRecv(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong wsaBuf,
    jint bufCount,
    jlong bytesRecvdOutPtr,
    jlong flagsInoutPtr,
    jlong overlapped
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_wsa_recv(
        (uint64_t)s,
        (void*)(uintptr_t)wsaBuf,
        (uint32_t)bufCount,
        (uint32_t*)(uintptr_t)bytesRecvdOutPtr,
        (uint32_t*)(uintptr_t)flagsInoutPtr,
        (void*)(uintptr_t)overlapped
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaSend(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong wsaBuf,
    jint bufCount,
    jlong bytesSentOutPtr,
    jint flags,
    jlong overlapped
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_wsa_send(
        (uint64_t)s,
        (const void*)(uintptr_t)wsaBuf,
        (uint32_t)bufCount,
        (uint32_t*)(uintptr_t)bytesSentOutPtr,
        (uint32_t)flags,
        (void*)(uintptr_t)overlapped
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaGetOverlappedResult(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong overlapped,
    jlong transferredOutPtr,
    jint waitFlag,
    jlong flagsOutPtr
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_wsa_get_overlapped_result(
        (uint64_t)s,
        (void*)(uintptr_t)overlapped,
        (uint32_t*)(uintptr_t)transferredOutPtr,
        (int)waitFlag,
        (uint32_t*)(uintptr_t)flagsOutPtr
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsWsaIoctlExtensionPtr(
    JNIEnv* env,
    jclass clazz,
    jlong s,
    jlong guidPtr,
    jlong fnPtrOutPtr,
    jlong bytesReturnedOutPtr
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_wsa_ioctl_extension_ptr(
        (uint64_t)s,
        (const void*)(uintptr_t)guidPtr,
        (uint64_t*)(uintptr_t)fnPtrOutPtr,
        (uint32_t*)(uintptr_t)bytesReturnedOutPtr
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsCallConnectEx(
    JNIEnv* env,
    jclass clazz,
    jlong fnPtr,
    jlong s,
    jlong name,
    jint namelen,
    jlong sendBuf,
    jint sendDataLen,
    jlong bytesSentOutPtr,
    jlong overlapped
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_call_connect_ex(
        (uint64_t)fnPtr,
        (uint64_t)s,
        (const void*)(uintptr_t)name,
        (int)namelen,
        (const void*)(uintptr_t)sendBuf,
        (uint32_t)sendDataLen,
        (uint32_t*)(uintptr_t)bytesSentOutPtr,
        (void*)(uintptr_t)overlapped
    );
}

JNIEXPORT jint JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsCallAcceptEx(
    JNIEnv* env,
    jclass clazz,
    jlong fnPtr,
    jlong listenSock,
    jlong acceptSock,
    jlong outputBuf,
    jint recvDataLen,
    jint localAddrLen,
    jint remoteAddrLen,
    jlong bytesReceivedOutPtr,
    jlong overlapped
) {
    (void)env;
    (void)clazz;
    return (jint)udswindows_core_call_accept_ex(
        (uint64_t)fnPtr,
        (uint64_t)listenSock,
        (uint64_t)acceptSock,
        (void*)(uintptr_t)outputBuf,
        (uint32_t)recvDataLen,
        (uint32_t)localAddrLen,
        (uint32_t)remoteAddrLen,
        (uint32_t*)(uintptr_t)bytesReceivedOutPtr,
        (void*)(uintptr_t)overlapped
    );
}

JNIEXPORT void JNICALL
Java_io_github_kotlinmania_udswindows_stdnet_WinsockJniBridge_udswindowsCallGetAcceptExSockaddrs(
    JNIEnv* env,
    jclass clazz,
    jlong fnPtr,
    jlong buffer,
    jint recvDataLen,
    jint localAddrLen,
    jint remoteAddrLen,
    jlong localSockaddrOutPtr,
    jlong localLenOutPtr,
    jlong remoteSockaddrOutPtr,
    jlong remoteLenOutPtr
) {
    (void)env;
    (void)clazz;
    udswindows_core_call_get_accept_ex_sockaddrs(
        (uint64_t)fnPtr,
        (const void*)(uintptr_t)buffer,
        (uint32_t)recvDataLen,
        (uint32_t)localAddrLen,
        (uint32_t)remoteAddrLen,
        (uint64_t*)(uintptr_t)localSockaddrOutPtr,
        (int*)(uintptr_t)localLenOutPtr,
        (uint64_t*)(uintptr_t)remoteSockaddrOutPtr,
        (int*)(uintptr_t)remoteLenOutPtr
    );
}

#ifdef __cplusplus
}
#endif
