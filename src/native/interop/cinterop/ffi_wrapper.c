#include "ffi_core.h"
#include "ffi_wrapper.h"

int udswindowsHostKind(void) {
    return udswindows_core_host_kind();
}

int udswindowsWsaGetLastError(void) {
    return udswindows_core_wsa_get_last_error();
}

void udswindowsWsaSetLastError(int err) {
    udswindows_core_wsa_set_last_error(err);
}

int udswindowsGetLastError(void) {
    return udswindows_core_get_last_error();
}

int udswindowsWsaStartup(uint16_t versionRequested, void* wsaDataOut) {
    return udswindows_core_wsa_startup(versionRequested, wsaDataOut);
}

uint64_t udswindowsWsaSocketW(
    int af,
    int sockType,
    int protocol,
    void* protocolInfo,
    uint32_t group,
    uint32_t flags
) {
    return udswindows_core_wsa_socket_w(af, sockType, protocol, protocolInfo, group, flags);
}

int udswindowsSetHandleInformation(uint64_t handle, uint32_t mask, uint32_t flags) {
    return udswindows_core_set_handle_information(handle, mask, flags);
}

uint32_t udswindowsGetCurrentProcessId(void) {
    return udswindows_core_get_current_process_id();
}

int udswindowsWsaDuplicateSocketW(uint64_t s, uint32_t processId, void* protocolInfoOut) {
    return udswindows_core_wsa_duplicate_socket_w(s, processId, protocolInfoOut);
}

int udswindowsBind(uint64_t s, const void* name, int namelen) {
    return udswindows_core_bind(s, name, namelen);
}

int udswindowsListen(uint64_t s, int backlog) {
    return udswindows_core_listen(s, backlog);
}

uint64_t udswindowsAccept(uint64_t s, void* addr, int* addrlen) {
    return udswindows_core_accept(s, addr, addrlen);
}

int udswindowsConnect(uint64_t s, const void* name, int namelen) {
    return udswindows_core_connect(s, name, namelen);
}

int udswindowsClosesocket(uint64_t s) {
    return udswindows_core_closesocket(s);
}

int udswindowsRecv(uint64_t s, void* buf, int len, int flags) {
    return udswindows_core_recv(s, buf, len, flags);
}

int udswindowsSend(uint64_t s, const void* buf, int len, int flags) {
    return udswindows_core_send(s, buf, len, flags);
}

int udswindowsIoctlsocket(uint64_t s, int cmd, uint32_t* argp) {
    return udswindows_core_ioctlsocket(s, cmd, argp);
}

int udswindowsShutdown(uint64_t s, int how) {
    return udswindows_core_shutdown(s, how);
}

int udswindowsGetsockname(uint64_t s, void* name, int* namelen) {
    return udswindows_core_getsockname(s, name, namelen);
}

int udswindowsGetpeername(uint64_t s, void* name, int* namelen) {
    return udswindows_core_getpeername(s, name, namelen);
}

int udswindowsSetsockopt(uint64_t s, int level, int optname, const void* optval, int optlen) {
    return udswindows_core_setsockopt(s, level, optname, optval, optlen);
}

int udswindowsGetsockopt(uint64_t s, int level, int optname, void* optval, int* optlen) {
    return udswindows_core_getsockopt(s, level, optname, optval, optlen);
}

int udswindowsWsaRecv(
    uint64_t s,
    void* wsaBuf,
    uint32_t bufCount,
    uint32_t* bytesRecvdOut,
    uint32_t* flagsInout,
    void* overlapped
) {
    return udswindows_core_wsa_recv(s, wsaBuf, bufCount, bytesRecvdOut, flagsInout, overlapped);
}

int udswindowsWsaSend(
    uint64_t s,
    const void* wsaBuf,
    uint32_t bufCount,
    uint32_t* bytesSentOut,
    uint32_t flags,
    void* overlapped
) {
    return udswindows_core_wsa_send(s, wsaBuf, bufCount, bytesSentOut, flags, overlapped);
}

int udswindowsWsaGetOverlappedResult(
    uint64_t s,
    void* overlapped,
    uint32_t* transferredOut,
    int waitFlag,
    uint32_t* flagsOut
) {
    return udswindows_core_wsa_get_overlapped_result(s, overlapped, transferredOut, waitFlag, flagsOut);
}

int udswindowsWsaIoctlExtensionPtr(
    uint64_t s,
    const void* guid16Bytes,
    uint64_t* fnPtrOut,
    uint32_t* bytesReturnedOut
) {
    return udswindows_core_wsa_ioctl_extension_ptr(s, guid16Bytes, fnPtrOut, bytesReturnedOut);
}

int udswindowsCallConnectEx(
    uint64_t fnPtr,
    uint64_t s,
    const void* name,
    int namelen,
    const void* sendBuf,
    uint32_t sendDataLen,
    uint32_t* bytesSentOut,
    void* overlapped
) {
    return udswindows_core_call_connect_ex(
        fnPtr,
        s,
        name,
        namelen,
        sendBuf,
        sendDataLen,
        bytesSentOut,
        overlapped
    );
}

int udswindowsCallAcceptEx(
    uint64_t fnPtr,
    uint64_t listenSock,
    uint64_t acceptSock,
    void* outputBuf,
    uint32_t recvDataLen,
    uint32_t localAddrLen,
    uint32_t remoteAddrLen,
    uint32_t* bytesReceivedOut,
    void* overlapped
) {
    return udswindows_core_call_accept_ex(
        fnPtr,
        listenSock,
        acceptSock,
        outputBuf,
        recvDataLen,
        localAddrLen,
        remoteAddrLen,
        bytesReceivedOut,
        overlapped
    );
}

void udswindowsCallGetAcceptExSockaddrs(
    uint64_t fnPtr,
    const void* buffer,
    uint32_t recvDataLen,
    uint32_t localAddrLen,
    uint32_t remoteAddrLen,
    uint64_t* localSockaddrOut,
    int* localLenOut,
    uint64_t* remoteSockaddrOut,
    int* remoteLenOut
) {
    udswindows_core_call_get_accept_ex_sockaddrs(
        fnPtr,
        buffer,
        recvDataLen,
        localAddrLen,
        remoteAddrLen,
        localSockaddrOut,
        localLenOut,
        remoteSockaddrOut,
        remoteLenOut
    );
}

uint64_t udswindowsSpawnThread(udswindows_thread_fn fn, void* ctx) {
    return udswindows_core_spawn_thread(fn, ctx);
}

int udswindowsJoinThread(uint64_t handle) {
    return udswindows_core_join_thread(handle);
}
