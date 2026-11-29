#ifndef FFI_WRAPPER_H
#define FFI_WRAPPER_H

#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef void (*udswindows_thread_fn)(void* ctx);

int udswindowsHostKind(void);
int udswindowsWsaGetLastError(void);
void udswindowsWsaSetLastError(int err);
int udswindowsGetLastError(void);
int udswindowsWsaStartup(uint16_t versionRequested, void* wsaDataOut);
uint64_t udswindowsWsaSocketW(
    int af,
    int sockType,
    int protocol,
    void* protocolInfo,
    uint32_t group,
    uint32_t flags
);
int udswindowsSetHandleInformation(uint64_t handle, uint32_t mask, uint32_t flags);
uint32_t udswindowsGetCurrentProcessId(void);
int udswindowsWsaDuplicateSocketW(uint64_t s, uint32_t processId, void* protocolInfoOut);
int udswindowsBind(uint64_t s, const void* name, int namelen);
int udswindowsListen(uint64_t s, int backlog);
uint64_t udswindowsAccept(uint64_t s, void* addr, int* addrlen);
int udswindowsConnect(uint64_t s, const void* name, int namelen);
int udswindowsClosesocket(uint64_t s);
int udswindowsRecv(uint64_t s, void* buf, int len, int flags);
int udswindowsSend(uint64_t s, const void* buf, int len, int flags);
int udswindowsIoctlsocket(uint64_t s, int cmd, uint32_t* argp);
int udswindowsShutdown(uint64_t s, int how);
int udswindowsGetsockname(uint64_t s, void* name, int* namelen);
int udswindowsGetpeername(uint64_t s, void* name, int* namelen);
int udswindowsSetsockopt(uint64_t s, int level, int optname, const void* optval, int optlen);
int udswindowsGetsockopt(uint64_t s, int level, int optname, void* optval, int* optlen);
int udswindowsWsaRecv(
    uint64_t s,
    void* wsaBuf,
    uint32_t bufCount,
    uint32_t* bytesRecvdOut,
    uint32_t* flagsInout,
    void* overlapped
);
int udswindowsWsaSend(
    uint64_t s,
    const void* wsaBuf,
    uint32_t bufCount,
    uint32_t* bytesSentOut,
    uint32_t flags,
    void* overlapped
);
int udswindowsWsaGetOverlappedResult(
    uint64_t s,
    void* overlapped,
    uint32_t* transferredOut,
    int waitFlag,
    uint32_t* flagsOut
);
int udswindowsWsaIoctlExtensionPtr(
    uint64_t s,
    const void* guid16Bytes,
    uint64_t* fnPtrOut,
    uint32_t* bytesReturnedOut
);
int udswindowsCallConnectEx(
    uint64_t fnPtr,
    uint64_t s,
    const void* name,
    int namelen,
    const void* sendBuf,
    uint32_t sendDataLen,
    uint32_t* bytesSentOut,
    void* overlapped
);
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
);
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
);
uint64_t udswindowsSpawnThread(udswindows_thread_fn fn, void* ctx);
int udswindowsJoinThread(uint64_t handle);

#ifdef __cplusplus
}
#endif

#endif /* FFI_WRAPPER_H */
