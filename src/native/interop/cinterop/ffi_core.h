#ifndef UDSWINDOWS_FFI_CORE_H
#define UDSWINDOWS_FFI_CORE_H

#ifdef _WIN32
#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#include <winsock2.h>
#include <ws2tcpip.h>
#include <mswsock.h>
#include <windows.h>
#else
#include <errno.h>
#include <fcntl.h>
#include <pthread.h>
#include <signal.h>
#include <sys/socket.h>
#include <sys/time.h>
#include <sys/types.h>
#include <sys/un.h>
#include <unistd.h>
#endif

#include <stddef.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#if defined(__cplusplus)
#define KM_UDS_TLS thread_local
#elif defined(_MSC_VER)
#define KM_UDS_TLS __declspec(thread)
#else
#define KM_UDS_TLS _Thread_local
#endif

#define UDS_INVALID_SOCKET (~(uint64_t)0)
#define UDS_SOCKET_ERROR (-1)
#define UDS_AF_UNIX 1
#define UDS_SOCK_STREAM 1
#define UDS_SOL_SOCKET 0xFFFF
#define UDS_SO_SNDTIMEO 0x1005
#define UDS_SO_RCVTIMEO 0x1006
#define UDS_SO_ERROR 0x1007
#define UDS_SO_UPDATE_ACCEPT_CONTEXT 0x700B
#define UDS_SO_UPDATE_CONNECT_CONTEXT 0x7010
#define UDS_FIONBIO 0x8004667Eu
#define UDS_WSA_IO_PENDING 997

typedef struct uds_win_sockaddr_un {
    uint16_t sun_family;
    char sun_path[108];
} uds_win_sockaddr_un;

typedef struct uds_win_wsabuf {
    uint32_t len;
    uint32_t pad_;
    void* buf;
} uds_win_wsabuf;

typedef struct uds_win_overlapped {
    uint64_t internal;
    uint64_t internal_high;
    uint32_t offset;
    uint32_t offset_high;
    void* h_event;
} uds_win_overlapped;

typedef void (*udswindows_thread_fn_t)(void* ctx);

typedef struct uds_thread_start_arg {
    udswindows_thread_fn_t fn;
    void* ctx;
} uds_thread_start_arg;

static KM_UDS_TLS int g_uds_wsa_last_error = 0;
static KM_UDS_TLS int g_uds_win_last_error = 0;

static inline int udswindows_core_host_kind(void) {
#ifdef _WIN32
    return 1;
#else
    return 2;
#endif
}

static inline int udswindows_core_wsa_get_last_error(void) {
    return g_uds_wsa_last_error;
}

static inline void udswindows_core_wsa_set_last_error(int err) {
    g_uds_wsa_last_error = err;
    g_uds_win_last_error = err;
#ifdef _WIN32
    WSASetLastError(err);
    SetLastError((DWORD)err);
#endif
}

static inline int udswindows_core_get_last_error(void) {
    return g_uds_win_last_error;
}

#ifndef _WIN32
static inline int udswindows_map_posix_errno(int err) {
    switch (err) {
        case 0:
            return 0;
        case EINTR:
            return 10004; /* WSAEINTR */
        case EBADF:
            return 10038; /* WSAENOTSOCK */
        case EACCES:
        case EPERM:
            return 10013; /* WSAEACCES */
        case EFAULT:
            return 10014; /* WSAEFAULT */
        case EINVAL:
            return 10022; /* WSAEINVAL */
        case EMFILE:
        case ENFILE:
            return 10024; /* WSAEMFILE */
        case EAGAIN:
#if EWOULDBLOCK != EAGAIN
        case EWOULDBLOCK:
#endif
            return 10035; /* WSAEWOULDBLOCK */
        case EINPROGRESS:
            return 10036; /* WSAEINPROGRESS */
        case EALREADY:
            return 10037; /* WSAEALREADY */
        case ENOTSOCK:
            return 10038; /* WSAENOTSOCK */
        case EDESTADDRREQ:
            return 10039; /* WSAEDESTADDRREQ */
        case EMSGSIZE:
            return 10040; /* WSAEMSGSIZE */
        case EPROTOTYPE:
            return 10041; /* WSAEPROTOTYPE */
        case ENOPROTOOPT:
            return 10042; /* WSAENOPROTOOPT */
        case EPROTONOSUPPORT:
            return 10043; /* WSAEPROTONOSUPPORT */
        case EOPNOTSUPP:
            return 10045; /* WSAEOPNOTSUPP */
        case EAFNOSUPPORT:
            return 10047; /* WSAEAFNOSUPPORT */
        case EADDRINUSE:
            return 10048; /* WSAEADDRINUSE */
        case EADDRNOTAVAIL:
            return 10049; /* WSAEADDRNOTAVAIL */
        case ENETDOWN:
            return 10050; /* WSAENETDOWN */
        case ENETUNREACH:
            return 10051; /* WSAENETUNREACH */
        case ECONNABORTED:
            return 10053; /* WSAECONNABORTED */
        case ECONNRESET:
        case EPIPE:
            return 10054; /* WSAECONNRESET */
        case ENOBUFS:
        case ENOMEM:
            return 10055; /* WSAENOBUFS */
        case EISCONN:
            return 10056; /* WSAEISCONN */
        case ENOTCONN:
            return 10057; /* WSAENOTCONN */
        case ESHUTDOWN:
            return 10058; /* WSAESHUTDOWN */
        case ETIMEDOUT:
            return 10060; /* WSAETIMEDOUT */
        case ECONNREFUSED:
        case ENOENT:
            return 10061; /* WSAECONNREFUSED */
        case ENAMETOOLONG:
            return 10063; /* WSAENAMETOOLONG */
        default:
            return err;
    }
}

static inline void udswindows_record_posix_errno(int err) {
    int mapped = udswindows_map_posix_errno(err);
    g_uds_wsa_last_error = mapped;
    g_uds_win_last_error = mapped;
}

static inline void udswindows_configure_posix_socket(int fd) {
#ifdef SO_NOSIGPIPE
    int one = 1;
    (void)setsockopt(fd, SOL_SOCKET, SO_NOSIGPIPE, &one, (socklen_t)sizeof(one));
#else
    (void)fd;
#endif
}

#define UDS_POSIX_PEER_CACHE_CAP 4096

typedef struct uds_posix_peer_entry {
    uint8_t valid;
    int len;
    uds_win_sockaddr_un addr;
} uds_posix_peer_entry;

static pthread_mutex_t g_uds_posix_peer_mu = PTHREAD_MUTEX_INITIALIZER;
static uds_posix_peer_entry g_uds_posix_peers[UDS_POSIX_PEER_CACHE_CAP];

static inline void udswindows_posix_cache_peer(int fd, const void* name, int namelen) {
    if (fd < 0 || fd >= UDS_POSIX_PEER_CACHE_CAP || name == NULL || namelen < 2) {
        return;
    }
    pthread_mutex_lock(&g_uds_posix_peer_mu);
    memset(&g_uds_posix_peers[fd].addr, 0, sizeof(uds_win_sockaddr_un));
    size_t copy_sz = (size_t)namelen;
    if (copy_sz > sizeof(uds_win_sockaddr_un)) {
        copy_sz = sizeof(uds_win_sockaddr_un);
    }
    memcpy(&g_uds_posix_peers[fd].addr, name, copy_sz);
    g_uds_posix_peers[fd].len = (int)copy_sz;
    g_uds_posix_peers[fd].valid = 1u;
    pthread_mutex_unlock(&g_uds_posix_peer_mu);
}

static inline void udswindows_posix_copy_peer(int src_fd, int dst_fd) {
    if (src_fd < 0 || src_fd >= UDS_POSIX_PEER_CACHE_CAP || dst_fd < 0 || dst_fd >= UDS_POSIX_PEER_CACHE_CAP) {
        return;
    }
    pthread_mutex_lock(&g_uds_posix_peer_mu);
    g_uds_posix_peers[dst_fd] = g_uds_posix_peers[src_fd];
    pthread_mutex_unlock(&g_uds_posix_peer_mu);
}

static inline void udswindows_posix_clear_peer(int fd) {
    if (fd < 0 || fd >= UDS_POSIX_PEER_CACHE_CAP) {
        return;
    }
    pthread_mutex_lock(&g_uds_posix_peer_mu);
    g_uds_posix_peers[fd].valid = 0u;
    pthread_mutex_unlock(&g_uds_posix_peer_mu);
}

static inline int udswindows_posix_lookup_peer(int fd, void* out_name, int* inout_len) {
    if (fd < 0 || fd >= UDS_POSIX_PEER_CACHE_CAP) {
        return 0;
    }
    int found = 0;
    pthread_mutex_lock(&g_uds_posix_peer_mu);
    if (g_uds_posix_peers[fd].valid != 0u) {
        found = 1;
        if (out_name != NULL && inout_len != NULL && *inout_len > 0) {
            size_t cap = (size_t)(*inout_len);
            if (cap > sizeof(uds_win_sockaddr_un)) {
                cap = sizeof(uds_win_sockaddr_un);
            }
            memcpy(out_name, &g_uds_posix_peers[fd].addr, cap);
        }
        if (inout_len != NULL) {
            *inout_len = g_uds_posix_peers[fd].len;
        }
    }
    pthread_mutex_unlock(&g_uds_posix_peer_mu);
    return found;
}

typedef union uds_posix_sockaddr_buf {
    struct sockaddr sa;
    struct sockaddr_un un;
    struct {
#if defined(__APPLE__) || defined(__FreeBSD__) || defined(__NetBSD__) || defined(__OpenBSD__)
        uint8_t sun_len;
        uint8_t sun_family;
#else
        sa_family_t sun_family;
#endif
        char sun_path[108];
    } ext;
    uint8_t raw[128];
} uds_posix_sockaddr_buf;

static inline int udswindows_win_to_posix_un(
    const void* name,
    int namelen,
    uds_posix_sockaddr_buf* out_buf,
    socklen_t* out_len,
    int* out_is_unnamed
) {
    if (name == NULL || namelen < 2) {
        udswindows_record_posix_errno(EINVAL);
        return -1;
    }
    const uds_win_sockaddr_un* win_un = (const uds_win_sockaddr_un*)name;
    if (win_un->sun_family != UDS_AF_UNIX) {
        udswindows_record_posix_errno(EAFNOSUPPORT);
        return -1;
    }
    memset(out_buf, 0, sizeof(*out_buf));
#if defined(__APPLE__) || defined(__FreeBSD__) || defined(__NetBSD__) || defined(__OpenBSD__)
    out_buf->ext.sun_family = (uint8_t)AF_UNIX;
#else
    out_buf->ext.sun_family = (sa_family_t)AF_UNIX;
#endif
    int payload_cap = namelen - 2;
    if (payload_cap > 108) {
        payload_cap = 108;
    }
    if (payload_cap <= 0 || win_un->sun_path[0] == '\0') {
        *out_is_unnamed = 1;
        *out_len = (socklen_t)offsetof(struct sockaddr_un, sun_path);
#if defined(__APPLE__) || defined(__FreeBSD__) || defined(__NetBSD__) || defined(__OpenBSD__)
        out_buf->ext.sun_len = (uint8_t)(*out_len);
#endif
        return 0;
    }
    *out_is_unnamed = 0;
    size_t path_len = 0;
    while (path_len < (size_t)payload_cap && win_un->sun_path[path_len] != '\0') {
        path_len++;
    }
    if (path_len >= sizeof(out_buf->un.sun_path)) {
        udswindows_record_posix_errno(EINVAL);
        return -1;
    }
    memcpy(out_buf->ext.sun_path, win_un->sun_path, path_len);
    out_buf->ext.sun_path[path_len] = '\0';
    *out_len = (socklen_t)(offsetof(struct sockaddr_un, sun_path) + path_len + 1);
#if defined(__APPLE__) || defined(__FreeBSD__) || defined(__NetBSD__) || defined(__OpenBSD__)
    out_buf->ext.sun_len = (uint8_t)(*out_len);
#endif
    return 0;
}

static inline void udswindows_posix_to_win_un(
    const uds_posix_sockaddr_buf* pbuf,
    socklen_t plen,
    void* out_win,
    int* inout_win_len
) {
    uds_win_sockaddr_un tmp;
    memset(&tmp, 0, sizeof(tmp));
    tmp.sun_family = UDS_AF_UNIX;
    int computed_len = 2;
    size_t hdr = offsetof(struct sockaddr_un, sun_path);
    if (plen > (socklen_t)hdr) {
        size_t avail = (size_t)plen - hdr;
        if (avail > 107) {
            avail = 107;
        }
        if (pbuf->ext.sun_path[0] != '\0') {
            size_t slen = 0;
            while (slen < avail && pbuf->ext.sun_path[slen] != '\0') {
                slen++;
            }
            memcpy(tmp.sun_path, pbuf->ext.sun_path, slen);
            tmp.sun_path[slen] = '\0';
            computed_len = (int)(2 + slen + 1);
        }
    }
    if (out_win != NULL && inout_win_len != NULL && *inout_win_len > 0) {
        size_t copy_sz = (size_t)(*inout_win_len);
        if (copy_sz > sizeof(tmp)) {
            copy_sz = sizeof(tmp);
        }
        memcpy(out_win, &tmp, copy_sz);
    }
    if (inout_win_len != NULL) {
        *inout_win_len = computed_len;
    }
}
#endif /* !_WIN32 */

static inline int udswindows_core_wsa_startup(uint16_t version_requested, void* wsa_data_out) {
#ifdef _WIN32
    WSADATA local_data;
    memset(&local_data, 0, sizeof(local_data));
    int ret = WSAStartup(version_requested, &local_data);
    if (wsa_data_out != NULL) {
        memcpy(wsa_data_out, &local_data, sizeof(local_data));
    }
    g_uds_wsa_last_error = ret;
    g_uds_win_last_error = ret;
    return ret;
#else
#ifdef SIGPIPE
    (void)signal(SIGPIPE, SIG_IGN);
#endif
    if (wsa_data_out != NULL) {
        memset(wsa_data_out, 0, 408);
        memcpy(wsa_data_out, &version_requested, sizeof(version_requested));
    }
    g_uds_wsa_last_error = 0;
    g_uds_win_last_error = 0;
    return 0;
#endif
}

static inline uint64_t udswindows_core_wsa_socket_w(
    int af,
    int sock_type,
    int protocol,
    void* protocol_info,
    uint32_t group,
    uint32_t flags
) {
#ifdef _WIN32
    SOCKET s = WSASocketW(af, sock_type, protocol, (LPWSAPROTOCOL_INFOW)protocol_info, (GROUP)group, (DWORD)flags);
    if (s == INVALID_SOCKET) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_INVALID_SOCKET;
    }
    return (uint64_t)s;
#else
    (void)protocol;
    (void)group;
    (void)flags;
    if (protocol_info != NULL) {
        uint64_t magic = 0;
        uint64_t orig_fd = 0;
        memcpy(&magic, (const uint8_t*)protocol_info, sizeof(uint64_t));
        memcpy(&orig_fd, (const uint8_t*)protocol_info + 8, sizeof(uint64_t));
        if (magic != 0x5544535744555031ULL) {
            udswindows_record_posix_errno(EINVAL);
            return UDS_INVALID_SOCKET;
        }
        int dup_fd = dup((int)orig_fd);
        if (dup_fd < 0) {
            udswindows_record_posix_errno(errno);
            return UDS_INVALID_SOCKET;
        }
        udswindows_configure_posix_socket(dup_fd);
        udswindows_posix_copy_peer((int)orig_fd, dup_fd);
        return (uint64_t)(unsigned int)dup_fd;
    }
    if (af != UDS_AF_UNIX || sock_type != UDS_SOCK_STREAM) {
        udswindows_record_posix_errno(EAFNOSUPPORT);
        return UDS_INVALID_SOCKET;
    }
    int fd = socket(AF_UNIX, SOCK_STREAM, 0);
    if (fd < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_INVALID_SOCKET;
    }
    udswindows_configure_posix_socket(fd);
    udswindows_posix_clear_peer(fd);
    return (uint64_t)(unsigned int)fd;
#endif
}

static inline int udswindows_core_set_handle_information(uint64_t handle, uint32_t mask, uint32_t flags) {
#ifdef _WIN32
    BOOL ok = SetHandleInformation((HANDLE)(uintptr_t)handle, (DWORD)mask, (DWORD)flags);
    if (!ok) {
        int err = (int)GetLastError();
        g_uds_win_last_error = err;
        g_uds_wsa_last_error = err;
        return 0;
    }
    return 1;
#else
    if (handle == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(EBADF);
        return 0;
    }
    int fd = (int)handle;
    int cur = fcntl(fd, F_GETFD);
    if (cur < 0) {
        udswindows_record_posix_errno(errno);
        return 0;
    }
    if ((mask & 0x01u) != 0u) {
        int next = ((flags & 0x01u) != 0u) ? (cur & ~FD_CLOEXEC) : (cur | FD_CLOEXEC);
        if (fcntl(fd, F_SETFD, next) < 0) {
            udswindows_record_posix_errno(errno);
            return 0;
        }
    }
    return 1;
#endif
}

static inline uint32_t udswindows_core_get_current_process_id(void) {
#ifdef _WIN32
    return (uint32_t)GetCurrentProcessId();
#else
    return (uint32_t)getpid();
#endif
}

static inline int udswindows_core_wsa_duplicate_socket_w(
    uint64_t s,
    uint32_t process_id,
    void* protocol_info_out
) {
#ifdef _WIN32
    int r = WSADuplicateSocketW((SOCKET)s, (DWORD)process_id, (LPWSAPROTOCOL_INFOW)protocol_info_out);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    (void)process_id;
    if (protocol_info_out == NULL) {
        udswindows_record_posix_errno(EFAULT);
        return UDS_SOCKET_ERROR;
    }
    if (s == UDS_INVALID_SOCKET || fcntl((int)s, F_GETFD) < 0) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    memset(protocol_info_out, 0, 628);
    uint64_t magic = 0x5544535744555031ULL;
    memcpy((uint8_t*)protocol_info_out, &magic, sizeof(uint64_t));
    memcpy((uint8_t*)protocol_info_out + 8, &s, sizeof(uint64_t));
    int32_t af = UDS_AF_UNIX;
    int32_t ty = UDS_SOCK_STREAM;
    int32_t pr = 0;
    memcpy((uint8_t*)protocol_info_out + 76, &af, sizeof(int32_t));
    memcpy((uint8_t*)protocol_info_out + 88, &ty, sizeof(int32_t));
    memcpy((uint8_t*)protocol_info_out + 92, &pr, sizeof(int32_t));
    return 0;
#endif
}

static inline int udswindows_core_bind(uint64_t s, const void* name, int namelen) {
#ifdef _WIN32
    int r = bind((SOCKET)s, (const struct sockaddr*)name, namelen);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET || fcntl((int)s, F_GETFD) < 0) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    uds_posix_sockaddr_buf pbuf;
    socklen_t plen = 0;
    int is_unnamed = 0;
    if (udswindows_win_to_posix_un(name, namelen, &pbuf, &plen, &is_unnamed) != 0) {
        return UDS_SOCKET_ERROR;
    }
    if (is_unnamed) {
        /* Windows ConnectEx requires an unnamed AF_UNIX bind before connect_overlapped; POSIX sockets are unnamed by default. */
        return 0;
    }
    if (bind((int)s, &pbuf.sa, plen) < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    return 0;
#endif
}

static inline int udswindows_core_listen(uint64_t s, int backlog) {
#ifdef _WIN32
    int r = listen((SOCKET)s, backlog);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    if (listen((int)s, backlog) < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    return 0;
#endif
}

static inline uint64_t udswindows_core_accept(uint64_t s, void* addr, int* addrlen) {
#ifdef _WIN32
    SOCKET accepted = accept((SOCKET)s, (struct sockaddr*)addr, addrlen);
    if (accepted == INVALID_SOCKET) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_INVALID_SOCKET;
    }
    return (uint64_t)accepted;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_INVALID_SOCKET;
    }
    uds_posix_sockaddr_buf pbuf;
    memset(&pbuf, 0, sizeof(pbuf));
    socklen_t plen = (socklen_t)sizeof(pbuf);
    int fd;
    do {
        fd = accept((int)s, &pbuf.sa, &plen);
    } while (fd < 0 && errno == EINTR);
    if (fd < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_INVALID_SOCKET;
    }
    udswindows_configure_posix_socket(fd);
    if (addr != NULL && addrlen != NULL) {
        udswindows_posix_to_win_un(&pbuf, plen, addr, addrlen);
    }
    return (uint64_t)(unsigned int)fd;
#endif
}

static inline int udswindows_core_connect(uint64_t s, const void* name, int namelen) {
#ifdef _WIN32
    int r = connect((SOCKET)s, (const struct sockaddr*)name, namelen);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    uds_posix_sockaddr_buf pbuf;
    socklen_t plen = 0;
    int is_unnamed = 0;
    if (udswindows_win_to_posix_un(name, namelen, &pbuf, &plen, &is_unnamed) != 0) {
        return UDS_SOCKET_ERROR;
    }
    if (is_unnamed) {
        udswindows_record_posix_errno(EADDRNOTAVAIL);
        return UDS_SOCKET_ERROR;
    }
    int r;
    do {
        r = connect((int)s, &pbuf.sa, plen);
    } while (r < 0 && errno == EINTR);
    if (r < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    udswindows_posix_cache_peer((int)s, name, namelen);
    return 0;
#endif
}

static inline int udswindows_core_closesocket(uint64_t s) {
#ifdef _WIN32
    int r = closesocket((SOCKET)s);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    udswindows_posix_clear_peer((int)s);
    if (close((int)s) < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    return 0;
#endif
}

static inline int udswindows_core_recv(uint64_t s, void* buf, int len, int flags) {
#ifdef _WIN32
    int r = recv((SOCKET)s, (char*)buf, len, flags);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return r;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    if (len == 0) {
        return 0;
    }
    ssize_t n;
    do {
        n = recv((int)s, buf, (size_t)len, flags);
    } while (n < 0 && errno == EINTR);
    if (n < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    return (int)n;
#endif
}

static inline int udswindows_core_send(uint64_t s, const void* buf, int len, int flags) {
#ifdef _WIN32
    int r = send((SOCKET)s, (const char*)buf, len, flags);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return r;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    if (len == 0) {
        return 0;
    }
    int pflags = flags;
#ifdef MSG_NOSIGNAL
    pflags |= MSG_NOSIGNAL;
#endif
    ssize_t n;
    do {
        n = send((int)s, buf, (size_t)len, pflags);
    } while (n < 0 && errno == EINTR);
    if (n < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    return (int)n;
#endif
}

static inline int udswindows_core_ioctlsocket(uint64_t s, int cmd, uint32_t* argp) {
#ifdef _WIN32
    u_long mode = argp != NULL ? (u_long)(*argp) : 0;
    int r = ioctlsocket((SOCKET)s, (long)cmd, &mode);
    if (argp != NULL) {
        *argp = (uint32_t)mode;
    }
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET || argp == NULL) {
        udswindows_record_posix_errno(s == UDS_INVALID_SOCKET ? ENOTSOCK : EFAULT);
        return UDS_SOCKET_ERROR;
    }
    if ((uint32_t)cmd == UDS_FIONBIO) {
        int fd = (int)s;
        int fl = fcntl(fd, F_GETFL);
        if (fl < 0) {
            udswindows_record_posix_errno(errno);
            return UDS_SOCKET_ERROR;
        }
        int next = (*argp != 0u) ? (fl | O_NONBLOCK) : (fl & ~O_NONBLOCK);
        if (fcntl(fd, F_SETFL, next) < 0) {
            udswindows_record_posix_errno(errno);
            return UDS_SOCKET_ERROR;
        }
        return 0;
    }
    udswindows_record_posix_errno(EINVAL);
    return UDS_SOCKET_ERROR;
#endif
}

static inline int udswindows_core_shutdown(uint64_t s, int how) {
#ifdef _WIN32
    int r = shutdown((SOCKET)s, how);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    int phow;
    if (how == 0) {
        phow = SHUT_RD;
    } else if (how == 1) {
        phow = SHUT_WR;
    } else if (how == 2) {
        phow = SHUT_RDWR;
    } else {
        udswindows_record_posix_errno(EINVAL);
        return UDS_SOCKET_ERROR;
    }
    if (shutdown((int)s, phow) < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    return 0;
#endif
}

static inline int udswindows_core_getsockname(uint64_t s, void* name, int* namelen) {
#ifdef _WIN32
    int r = getsockname((SOCKET)s, (struct sockaddr*)name, namelen);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    uds_posix_sockaddr_buf pbuf;
    memset(&pbuf, 0, sizeof(pbuf));
    socklen_t plen = (socklen_t)sizeof(pbuf);
    if (getsockname((int)s, &pbuf.sa, &plen) < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    udswindows_posix_to_win_un(&pbuf, plen, name, namelen);
    return 0;
#endif
}

static inline int udswindows_core_getpeername(uint64_t s, void* name, int* namelen) {
#ifdef _WIN32
    int r = getpeername((SOCKET)s, (struct sockaddr*)name, namelen);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    uds_posix_sockaddr_buf pbuf;
    memset(&pbuf, 0, sizeof(pbuf));
    socklen_t plen = (socklen_t)sizeof(pbuf);
    if (getpeername((int)s, &pbuf.sa, &plen) < 0) {
        int saved_err = errno;
        if (saved_err == EINVAL && fcntl((int)s, F_GETFD) >= 0 && udswindows_posix_lookup_peer((int)s, name, namelen)) {
            return 0;
        }
        udswindows_record_posix_errno(saved_err);
        return UDS_SOCKET_ERROR;
    }
    udswindows_posix_to_win_un(&pbuf, plen, name, namelen);
    return 0;
#endif
}

static inline int udswindows_core_setsockopt(
    uint64_t s,
    int level,
    int optname,
    const void* optval,
    int optlen
) {
#ifdef _WIN32
    int r = setsockopt((SOCKET)s, level, optname, (const char*)optval, optlen);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET || fcntl((int)s, F_GETFD) < 0) {
        udswindows_record_posix_errno(ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    if (level == UDS_SOL_SOCKET) {
        if (optname == UDS_SO_UPDATE_ACCEPT_CONTEXT || optname == UDS_SO_UPDATE_CONNECT_CONTEXT) {
            return 0;
        }
        if ((optname == UDS_SO_RCVTIMEO || optname == UDS_SO_SNDTIMEO) && optval != NULL && optlen == 4) {
            uint32_t ms = 0;
            memcpy(&ms, optval, sizeof(ms));
            struct timeval tv;
            if (ms == 0xFFFFFFFFu) {
                tv.tv_sec = 0;
                tv.tv_usec = 0;
            } else {
                tv.tv_sec = (time_t)(ms / 1000u);
                tv.tv_usec = (suseconds_t)((ms % 1000u) * 1000u);
            }
            int popt = (optname == UDS_SO_RCVTIMEO) ? SO_RCVTIMEO : SO_SNDTIMEO;
            if (setsockopt((int)s, SOL_SOCKET, popt, &tv, (socklen_t)sizeof(tv)) < 0) {
                udswindows_record_posix_errno(errno);
                return UDS_SOCKET_ERROR;
            }
            return 0;
        }
    }
    int plevel = (level == UDS_SOL_SOCKET) ? SOL_SOCKET : level;
    if (setsockopt((int)s, plevel, optname, optval, (socklen_t)optlen) < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    return 0;
#endif
}

static inline int udswindows_core_getsockopt(
    uint64_t s,
    int level,
    int optname,
    void* optval,
    int* optlen
) {
#ifdef _WIN32
    int r = getsockopt((SOCKET)s, level, optname, (char*)optval, optlen);
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET || optval == NULL || optlen == NULL) {
        udswindows_record_posix_errno(s == UDS_INVALID_SOCKET ? ENOTSOCK : EFAULT);
        return UDS_SOCKET_ERROR;
    }
    if (level == UDS_SOL_SOCKET) {
        if ((optname == UDS_SO_RCVTIMEO || optname == UDS_SO_SNDTIMEO) && *optlen == 4) {
            struct timeval tv;
            memset(&tv, 0, sizeof(tv));
            socklen_t tvlen = (socklen_t)sizeof(tv);
            int popt = (optname == UDS_SO_RCVTIMEO) ? SO_RCVTIMEO : SO_SNDTIMEO;
            if (getsockopt((int)s, SOL_SOCKET, popt, &tv, &tvlen) < 0) {
                udswindows_record_posix_errno(errno);
                return UDS_SOCKET_ERROR;
            }
            uint64_t ms64 = (uint64_t)tv.tv_sec * 1000ULL + ((uint64_t)tv.tv_usec + 999ULL) / 1000ULL;
            uint32_t ms = ms64 > 0xFFFFFFFFULL ? 0xFFFFFFFFu : (uint32_t)ms64;
            memcpy(optval, &ms, sizeof(ms));
            *optlen = 4;
            return 0;
        }
        if (optname == UDS_SO_ERROR && *optlen == 4) {
            int raw_err = 0;
            socklen_t errlen = (socklen_t)sizeof(raw_err);
            if (getsockopt((int)s, SOL_SOCKET, SO_ERROR, &raw_err, &errlen) < 0) {
                udswindows_record_posix_errno(errno);
                return UDS_SOCKET_ERROR;
            }
            int32_t mapped = raw_err == 0 ? 0 : (int32_t)udswindows_map_posix_errno(raw_err);
            memcpy(optval, &mapped, sizeof(mapped));
            *optlen = 4;
            return 0;
        }
    }
    int plevel = (level == UDS_SOL_SOCKET) ? SOL_SOCKET : level;
    socklen_t plen = (socklen_t)(*optlen);
    if (getsockopt((int)s, plevel, optname, optval, &plen) < 0) {
        udswindows_record_posix_errno(errno);
        return UDS_SOCKET_ERROR;
    }
    *optlen = (int)plen;
    return 0;
#endif
}

#ifndef _WIN32
static inline int udswindows_posix_connect_ex_impl(
    uint64_t s,
    const void* name,
    int namelen,
    const void* send_buf,
    uint32_t send_data_len,
    uint32_t* bytes_sent_out,
    void* overlapped
) {
    uds_win_overlapped* ovl = (uds_win_overlapped*)overlapped;
    if (udswindows_core_connect(s, name, namelen) != 0) {
        int err = g_uds_wsa_last_error;
        if (err == 10035 || err == 10036) {
            g_uds_wsa_last_error = UDS_WSA_IO_PENDING;
            g_uds_win_last_error = UDS_WSA_IO_PENDING;
        }
        if (ovl != NULL) {
            ovl->internal = (uint64_t)(uint32_t)g_uds_wsa_last_error;
            ovl->internal_high = 0;
        }
        return 0;
    }
    uint32_t sent = 0;
    if (send_buf != NULL && send_data_len > 0u) {
        int n = udswindows_core_send(s, send_buf, (int)send_data_len, 0);
        if (n < 0) {
            if (ovl != NULL) {
                ovl->internal = (uint64_t)(uint32_t)g_uds_wsa_last_error;
                ovl->internal_high = 0;
            }
            return 0;
        }
        sent = (uint32_t)n;
    }
    if (bytes_sent_out != NULL) {
        *bytes_sent_out = sent;
    }
    if (ovl != NULL) {
        ovl->internal = 0;
        ovl->internal_high = sent;
    }
    return 1;
}

static inline int udswindows_posix_accept_ex_impl(
    uint64_t listen_sock,
    uint64_t accept_sock,
    void* output_buf,
    uint32_t recv_data_len,
    uint32_t local_addr_len,
    uint32_t remote_addr_len,
    uint32_t* bytes_received_out,
    void* overlapped
) {
    uds_win_overlapped* ovl = (uds_win_overlapped*)overlapped;
    if (accept_sock == UDS_INVALID_SOCKET || fcntl((int)accept_sock, F_GETFD) < 0) {
        udswindows_record_posix_errno(ENOTSOCK);
        return 0;
    }
    uds_win_sockaddr_un remote_un;
    memset(&remote_un, 0, sizeof(remote_un));
    int remote_len = (int)sizeof(remote_un);
    uint64_t accepted = udswindows_core_accept(listen_sock, &remote_un, &remote_len);
    if (accepted == UDS_INVALID_SOCKET) {
        if (g_uds_wsa_last_error == 10035) {
            g_uds_wsa_last_error = UDS_WSA_IO_PENDING;
            g_uds_win_last_error = UDS_WSA_IO_PENDING;
        }
        if (ovl != NULL) {
            ovl->internal = (uint64_t)(uint32_t)g_uds_wsa_last_error;
            ovl->internal_high = 0;
        }
        return 0;
    }
    uds_win_sockaddr_un local_un;
    memset(&local_un, 0, sizeof(local_un));
    int local_len = (int)sizeof(local_un);
    if (udswindows_core_getsockname(accepted, &local_un, &local_len) != 0 || local_un.sun_path[0] == '\0') {
        local_len = (int)sizeof(local_un);
        (void)udswindows_core_getsockname(listen_sock, &local_un, &local_len);
    }
    if ((int)accepted != (int)accept_sock) {
        if (dup2((int)accepted, (int)accept_sock) < 0) {
            int saved = errno;
            close((int)accepted);
            udswindows_record_posix_errno(saved);
            return 0;
        }
        close((int)accepted);
        udswindows_configure_posix_socket((int)accept_sock);
    }
    uint32_t recvd = 0;
    if (output_buf != NULL && recv_data_len > 0u) {
        int n = udswindows_core_recv(accept_sock, output_buf, (int)recv_data_len, 0);
        if (n < 0) {
            return 0;
        }
        recvd = (uint32_t)n;
    }
    if (output_buf != NULL && local_addr_len >= sizeof(uds_win_sockaddr_un) + 4u &&
        remote_addr_len >= sizeof(uds_win_sockaddr_un) + 4u) {
        uint8_t* base = (uint8_t*)output_buf + recv_data_len;
        int32_t full_un_len = (int32_t)sizeof(uds_win_sockaddr_un);
        memset(base, 0, local_addr_len + remote_addr_len);
        memcpy(base, &local_un, sizeof(local_un));
        memcpy(base + local_addr_len - 4u, &full_un_len, sizeof(int32_t));
        memcpy(base + local_addr_len, &remote_un, sizeof(remote_un));
        memcpy(base + local_addr_len + remote_addr_len - 4u, &full_un_len, sizeof(int32_t));
    }
    if (bytes_received_out != NULL) {
        *bytes_received_out = recvd;
    }
    if (ovl != NULL) {
        ovl->internal = 0;
        ovl->internal_high = recvd;
    }
    return 1;
}

static inline void udswindows_posix_get_accept_ex_sockaddrs_impl(
    const void* buffer,
    uint32_t recv_data_len,
    uint32_t local_addr_len,
    uint32_t remote_addr_len,
    void** local_sockaddr_out,
    int* local_len_out,
    void** remote_sockaddr_out,
    int* remote_len_out
) {
    if (buffer == NULL) {
        return;
    }
    uint8_t* base = (uint8_t*)buffer + recv_data_len;
    int32_t llen = (int32_t)sizeof(uds_win_sockaddr_un);
    int32_t rlen = (int32_t)sizeof(uds_win_sockaddr_un);
    if (local_addr_len >= 4u) {
        int32_t stored = 0;
        memcpy(&stored, base + local_addr_len - 4u, sizeof(int32_t));
        if (stored > 0) {
            llen = stored;
        }
    }
    if (remote_addr_len >= 4u) {
        int32_t stored = 0;
        memcpy(&stored, base + local_addr_len + remote_addr_len - 4u, sizeof(int32_t));
        if (stored > 0) {
            rlen = stored;
        }
    }
    if (local_sockaddr_out != NULL) {
        *local_sockaddr_out = base;
    }
    if (local_len_out != NULL) {
        *local_len_out = (int)llen;
    }
    if (remote_sockaddr_out != NULL) {
        *remote_sockaddr_out = base + local_addr_len;
    }
    if (remote_len_out != NULL) {
        *remote_len_out = (int)rlen;
    }
}
#endif /* !_WIN32 */

static inline int udswindows_core_wsa_recv(
    uint64_t s,
    void* wsa_buf,
    uint32_t buf_count,
    uint32_t* bytes_recvd_out,
    uint32_t* flags_inout,
    void* overlapped
) {
#ifdef _WIN32
    DWORD recvd = 0;
    DWORD fl = flags_inout != NULL ? (DWORD)(*flags_inout) : 0;
    int r = WSARecv(
        (SOCKET)s,
        (LPWSABUF)wsa_buf,
        (DWORD)buf_count,
        &recvd,
        &fl,
        (LPWSAOVERLAPPED)overlapped,
        NULL
    );
    if (bytes_recvd_out != NULL) {
        *bytes_recvd_out = (uint32_t)recvd;
    }
    if (flags_inout != NULL) {
        *flags_inout = (uint32_t)fl;
    }
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET || wsa_buf == NULL || buf_count == 0u) {
        udswindows_record_posix_errno(s == UDS_INVALID_SOCKET ? ENOTSOCK : EINVAL);
        return UDS_SOCKET_ERROR;
    }
    uds_win_wsabuf* wb = (uds_win_wsabuf*)wsa_buf;
    uds_win_overlapped* ovl = (uds_win_overlapped*)overlapped;
    int fl = flags_inout != NULL ? (int)(*flags_inout) : 0;
    int n = udswindows_core_recv(s, wb->buf, (int)wb->len, fl);
    if (n < 0) {
        if (ovl != NULL) {
            ovl->internal = (uint64_t)(uint32_t)g_uds_wsa_last_error;
            ovl->internal_high = 0;
        }
        return UDS_SOCKET_ERROR;
    }
    if (bytes_recvd_out != NULL) {
        *bytes_recvd_out = (uint32_t)n;
    }
    if (ovl != NULL) {
        ovl->internal = 0;
        ovl->internal_high = (uint64_t)(uint32_t)n;
    }
    return 0;
#endif
}

static inline int udswindows_core_wsa_send(
    uint64_t s,
    const void* wsa_buf,
    uint32_t buf_count,
    uint32_t* bytes_sent_out,
    uint32_t flags,
    void* overlapped
) {
#ifdef _WIN32
    DWORD sent = 0;
    int r = WSASend(
        (SOCKET)s,
        (LPWSABUF)wsa_buf,
        (DWORD)buf_count,
        &sent,
        (DWORD)flags,
        (LPWSAOVERLAPPED)overlapped,
        NULL
    );
    if (bytes_sent_out != NULL) {
        *bytes_sent_out = (uint32_t)sent;
    }
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET || wsa_buf == NULL || buf_count == 0u) {
        udswindows_record_posix_errno(s == UDS_INVALID_SOCKET ? ENOTSOCK : EINVAL);
        return UDS_SOCKET_ERROR;
    }
    const uds_win_wsabuf* wb = (const uds_win_wsabuf*)wsa_buf;
    uds_win_overlapped* ovl = (uds_win_overlapped*)overlapped;
    int n = udswindows_core_send(s, wb->buf, (int)wb->len, (int)flags);
    if (n < 0) {
        if (ovl != NULL) {
            ovl->internal = (uint64_t)(uint32_t)g_uds_wsa_last_error;
            ovl->internal_high = 0;
        }
        return UDS_SOCKET_ERROR;
    }
    if (bytes_sent_out != NULL) {
        *bytes_sent_out = (uint32_t)n;
    }
    if (ovl != NULL) {
        ovl->internal = 0;
        ovl->internal_high = (uint64_t)(uint32_t)n;
    }
    return 0;
#endif
}

static inline int udswindows_core_wsa_get_overlapped_result(
    uint64_t s,
    void* overlapped,
    uint32_t* transferred_out,
    int wait_flag,
    uint32_t* flags_out
) {
#ifdef _WIN32
    DWORD xfer = 0;
    DWORD fl = 0;
    BOOL ok = WSAGetOverlappedResult(
        (SOCKET)s,
        (LPWSAOVERLAPPED)overlapped,
        &xfer,
        wait_flag ? TRUE : FALSE,
        &fl
    );
    if (transferred_out != NULL) {
        *transferred_out = (uint32_t)xfer;
    }
    if (flags_out != NULL) {
        *flags_out = (uint32_t)fl;
    }
    if (!ok) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return 0;
    }
    return 1;
#else
    (void)wait_flag;
    if (s == UDS_INVALID_SOCKET || fcntl((int)s, F_GETFD) < 0 || overlapped == NULL) {
        udswindows_record_posix_errno(overlapped == NULL ? EFAULT : ENOTSOCK);
        return 0;
    }
    const uds_win_overlapped* ovl = (const uds_win_overlapped*)overlapped;
    if (ovl->internal != 0u) {
        g_uds_wsa_last_error = (int)ovl->internal;
        g_uds_win_last_error = (int)ovl->internal;
        return 0;
    }
    if (transferred_out != NULL) {
        *transferred_out = (uint32_t)ovl->internal_high;
    }
    if (flags_out != NULL) {
        *flags_out = 0;
    }
    return 1;
#endif
}

static inline int udswindows_core_wsa_ioctl_extension_ptr(
    uint64_t s,
    const void* guid_16_bytes,
    uint64_t* fn_ptr_out,
    uint32_t* bytes_returned_out
) {
#ifdef _WIN32
    void* fn_ptr = NULL;
    DWORD bytes = 0;
    int r = WSAIoctl(
        (SOCKET)s,
        SIO_GET_EXTENSION_FUNCTION_POINTER,
        (LPVOID)guid_16_bytes,
        16u,
        &fn_ptr,
        (DWORD)sizeof(fn_ptr),
        &bytes,
        NULL,
        NULL
    );
    if (fn_ptr_out != NULL) {
        *fn_ptr_out = (uint64_t)(uintptr_t)fn_ptr;
    }
    if (bytes_returned_out != NULL) {
        *bytes_returned_out = (uint32_t)bytes;
    }
    if (r == SOCKET_ERROR) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return UDS_SOCKET_ERROR;
    }
    return 0;
#else
    if (s == UDS_INVALID_SOCKET || fcntl((int)s, F_GETFD) < 0 || guid_16_bytes == NULL || fn_ptr_out == NULL) {
        udswindows_record_posix_errno(guid_16_bytes == NULL || fn_ptr_out == NULL ? EFAULT : ENOTSOCK);
        return UDS_SOCKET_ERROR;
    }
    static const uint8_t guid_connectex[16] = {
        0xb9, 0x07, 0xa2, 0x25, 0xf3, 0xdd, 0x60, 0x46,
        0x8e, 0xe9, 0x76, 0xe5, 0x8c, 0x74, 0x06, 0x3e
    };
    static const uint8_t guid_acceptex[16] = {
        0xf1, 0x7d, 0x36, 0xb5, 0xac, 0xcb, 0xcf, 0x11,
        0x95, 0xca, 0x00, 0x80, 0x5f, 0x48, 0xa1, 0x92
    };
    static const uint8_t guid_getacceptexsockaddrs[16] = {
        0xf2, 0x7d, 0x36, 0xb5, 0xac, 0xcb, 0xcf, 0x11,
        0x95, 0xca, 0x00, 0x80, 0x5f, 0x48, 0xa1, 0x92
    };
    uintptr_t resolved = 0;
    if (memcmp(guid_16_bytes, guid_connectex, 16) == 0) {
        int (*fp)(uint64_t, const void*, int, const void*, uint32_t, uint32_t*, void*) =
            &udswindows_posix_connect_ex_impl;
        memcpy(&resolved, &fp, sizeof(resolved));
    } else if (memcmp(guid_16_bytes, guid_acceptex, 16) == 0) {
        int (*fp)(uint64_t, uint64_t, void*, uint32_t, uint32_t, uint32_t, uint32_t*, void*) =
            &udswindows_posix_accept_ex_impl;
        memcpy(&resolved, &fp, sizeof(resolved));
    } else if (memcmp(guid_16_bytes, guid_getacceptexsockaddrs, 16) == 0) {
        void (*fp)(const void*, uint32_t, uint32_t, uint32_t, void**, int*, void**, int*) =
            &udswindows_posix_get_accept_ex_sockaddrs_impl;
        memcpy(&resolved, &fp, sizeof(resolved));
    } else {
        udswindows_record_posix_errno(EINVAL);
        return UDS_SOCKET_ERROR;
    }
    *fn_ptr_out = (uint64_t)resolved;
    if (bytes_returned_out != NULL) {
        *bytes_returned_out = 8u;
    }
    return 0;
#endif
}

static inline int udswindows_core_call_connect_ex(
    uint64_t fn_ptr,
    uint64_t s,
    const void* name,
    int namelen,
    const void* send_buf,
    uint32_t send_data_len,
    uint32_t* bytes_sent_out,
    void* overlapped
) {
    if (fn_ptr == 0u) {
        udswindows_core_wsa_set_last_error(10022);
        return 0;
    }
#ifdef _WIN32
    LPFN_CONNECTEX connect_ex = NULL;
    uintptr_t raw = (uintptr_t)fn_ptr;
    memcpy(&connect_ex, &raw, sizeof(connect_ex));
    DWORD sent = 0;
    BOOL ok = connect_ex(
        (SOCKET)s,
        (const struct sockaddr*)name,
        namelen,
        (PVOID)send_buf,
        (DWORD)send_data_len,
        &sent,
        (LPOVERLAPPED)overlapped
    );
    if (bytes_sent_out != NULL) {
        *bytes_sent_out = (uint32_t)sent;
    }
    if (!ok) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return 0;
    }
    return 1;
#else
    int (*connect_ex)(uint64_t, const void*, int, const void*, uint32_t, uint32_t*, void*) = NULL;
    uintptr_t raw = (uintptr_t)fn_ptr;
    memcpy(&connect_ex, &raw, sizeof(connect_ex));
    return connect_ex(s, name, namelen, send_buf, send_data_len, bytes_sent_out, overlapped);
#endif
}

static inline int udswindows_core_call_accept_ex(
    uint64_t fn_ptr,
    uint64_t listen_sock,
    uint64_t accept_sock,
    void* output_buf,
    uint32_t recv_data_len,
    uint32_t local_addr_len,
    uint32_t remote_addr_len,
    uint32_t* bytes_received_out,
    void* overlapped
) {
    if (fn_ptr == 0u) {
        udswindows_core_wsa_set_last_error(10022);
        return 0;
    }
#ifdef _WIN32
    LPFN_ACCEPTEX accept_ex = NULL;
    uintptr_t raw = (uintptr_t)fn_ptr;
    memcpy(&accept_ex, &raw, sizeof(accept_ex));
    DWORD recvd = 0;
    BOOL ok = accept_ex(
        (SOCKET)listen_sock,
        (SOCKET)accept_sock,
        (PVOID)output_buf,
        (DWORD)recv_data_len,
        (DWORD)local_addr_len,
        (DWORD)remote_addr_len,
        &recvd,
        (LPOVERLAPPED)overlapped
    );
    if (bytes_received_out != NULL) {
        *bytes_received_out = (uint32_t)recvd;
    }
    if (!ok) {
        int err = WSAGetLastError();
        g_uds_wsa_last_error = err;
        g_uds_win_last_error = err;
        return 0;
    }
    return 1;
#else
    int (*accept_ex)(uint64_t, uint64_t, void*, uint32_t, uint32_t, uint32_t, uint32_t*, void*) = NULL;
    uintptr_t raw = (uintptr_t)fn_ptr;
    memcpy(&accept_ex, &raw, sizeof(accept_ex));
    return accept_ex(
        listen_sock,
        accept_sock,
        output_buf,
        recv_data_len,
        local_addr_len,
        remote_addr_len,
        bytes_received_out,
        overlapped
    );
#endif
}

static inline void udswindows_core_call_get_accept_ex_sockaddrs(
    uint64_t fn_ptr,
    const void* buffer,
    uint32_t recv_data_len,
    uint32_t local_addr_len,
    uint32_t remote_addr_len,
    uint64_t* local_sockaddr_out,
    int* local_len_out,
    uint64_t* remote_sockaddr_out,
    int* remote_len_out
) {
    if (fn_ptr == 0u) {
        return;
    }
#ifdef _WIN32
    LPFN_GETACCEPTEXSOCKADDRS get_sockaddrs = NULL;
    uintptr_t raw = (uintptr_t)fn_ptr;
    memcpy(&get_sockaddrs, &raw, sizeof(get_sockaddrs));
    LPSOCKADDR local_sa = NULL;
    INT local_len = 0;
    LPSOCKADDR remote_sa = NULL;
    INT remote_len = 0;
    get_sockaddrs(
        (PVOID)buffer,
        (DWORD)recv_data_len,
        (DWORD)local_addr_len,
        (DWORD)remote_addr_len,
        &local_sa,
        &local_len,
        &remote_sa,
        &remote_len
    );
    if (local_sockaddr_out != NULL) {
        *local_sockaddr_out = (uint64_t)(uintptr_t)local_sa;
    }
    if (local_len_out != NULL) {
        *local_len_out = (int)local_len;
    }
    if (remote_sockaddr_out != NULL) {
        *remote_sockaddr_out = (uint64_t)(uintptr_t)remote_sa;
    }
    if (remote_len_out != NULL) {
        *remote_len_out = (int)remote_len;
    }
#else
    void (*get_sockaddrs)(const void*, uint32_t, uint32_t, uint32_t, void**, int*, void**, int*) = NULL;
    uintptr_t raw = (uintptr_t)fn_ptr;
    memcpy(&get_sockaddrs, &raw, sizeof(get_sockaddrs));
    void* local_sa = NULL;
    int local_len = 0;
    void* remote_sa = NULL;
    int remote_len = 0;
    get_sockaddrs(
        buffer,
        recv_data_len,
        local_addr_len,
        remote_addr_len,
        &local_sa,
        &local_len,
        &remote_sa,
        &remote_len
    );
    if (local_sockaddr_out != NULL) {
        *local_sockaddr_out = (uint64_t)(uintptr_t)local_sa;
    }
    if (local_len_out != NULL) {
        *local_len_out = local_len;
    }
    if (remote_sockaddr_out != NULL) {
        *remote_sockaddr_out = (uint64_t)(uintptr_t)remote_sa;
    }
    if (remote_len_out != NULL) {
        *remote_len_out = remote_len;
    }
#endif
}

#ifdef _WIN32
static inline DWORD WINAPI udswindows_win_thread_entry(LPVOID param) {
    uds_thread_start_arg* arg = (uds_thread_start_arg*)param;
    udswindows_thread_fn_t fn = arg->fn;
    void* ctx = arg->ctx;
    free(arg);
    fn(ctx);
    return 0;
}
#else
static inline void* udswindows_posix_thread_entry(void* param) {
    uds_thread_start_arg* arg = (uds_thread_start_arg*)param;
    udswindows_thread_fn_t fn = arg->fn;
    void* ctx = arg->ctx;
    free(arg);
    fn(ctx);
    return NULL;
}
#endif

static inline uint64_t udswindows_core_spawn_thread(udswindows_thread_fn_t fn, void* ctx) {
    uds_thread_start_arg* arg = (uds_thread_start_arg*)malloc(sizeof(uds_thread_start_arg));
    if (arg == NULL) {
        return 0u;
    }
    arg->fn = fn;
    arg->ctx = ctx;
#ifdef _WIN32
    HANDLE h = CreateThread(NULL, 0, udswindows_win_thread_entry, arg, 0, NULL);
    if (h == NULL) {
        free(arg);
        return 0u;
    }
    return (uint64_t)(uintptr_t)h;
#else
    pthread_t th;
    if (pthread_create(&th, NULL, udswindows_posix_thread_entry, arg) != 0) {
        free(arg);
        return 0u;
    }
    uint64_t out = 0u;
    memcpy(&out, &th, sizeof(th) < sizeof(out) ? sizeof(th) : sizeof(out));
    return out;
#endif
}

static inline int udswindows_core_join_thread(uint64_t handle) {
    if (handle == 0u) {
        return -1;
    }
#ifdef _WIN32
    HANDLE h = (HANDLE)(uintptr_t)handle;
    DWORD wait_res = WaitForSingleObject(h, INFINITE);
    CloseHandle(h);
    return wait_res == WAIT_OBJECT_0 ? 0 : -1;
#else
    pthread_t th;
    memset(&th, 0, sizeof(th));
    memcpy(&th, &handle, sizeof(th) < sizeof(handle) ? sizeof(th) : sizeof(handle));
    return pthread_join(th, NULL) == 0 ? 0 : -1;
#endif
}

#endif /* UDSWINDOWS_FFI_CORE_H */
