#include "ffi_core.h"
#include <napi.h>

#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>

namespace {

static inline uint64_t arg_u64(const Napi::Value& v) {
    if (v.IsNull() || v.IsUndefined()) {
        return 0;
    }
    if (v.IsString()) {
        std::string s = v.As<Napi::String>().Utf8Value();
        if (!s.empty() && s[0] == '-') {
            return static_cast<uint64_t>(std::strtoll(s.c_str(), nullptr, 10));
        }
        return static_cast<uint64_t>(std::strtoull(s.c_str(), nullptr, 10));
    }
    if (v.IsNumber()) {
        return static_cast<uint64_t>(v.As<Napi::Number>().Int64Value());
    }
    return 0;
}

static inline Napi::String ret_u64(Napi::Env env, uint64_t v) {
    return Napi::String::New(env, std::to_string(v));
}

static inline uint8_t* opt_u8_ptr(const Napi::Value& v, size_t* len_out) {
    if (len_out != nullptr) {
        *len_out = 0;
    }
    if (v.IsNull() || v.IsUndefined() || !v.IsTypedArray()) {
        return nullptr;
    }
    Napi::Uint8Array arr = v.As<Napi::Uint8Array>();
    if (len_out != nullptr) {
        *len_out = arr.ByteLength();
    }
    return arr.Data();
}

static Napi::Value UdswindowsHostKind(const Napi::CallbackInfo& info) {
    return Napi::Number::New(info.Env(), udswindows_core_host_kind());
}

static Napi::Value UdswindowsWsaGetLastError(const Napi::CallbackInfo& info) {
    return Napi::Number::New(info.Env(), udswindows_core_wsa_get_last_error());
}

static Napi::Value UdswindowsWsaSetLastError(const Napi::CallbackInfo& info) {
    int err = info.Length() > 0 ? info[0].ToNumber().Int32Value() : 0;
    udswindows_core_wsa_set_last_error(err);
    return info.Env().Undefined();
}

static Napi::Value UdswindowsGetLastError(const Napi::CallbackInfo& info) {
    return Napi::Number::New(info.Env(), udswindows_core_get_last_error());
}

static Napi::Value UdswindowsWsaStartup(const Napi::CallbackInfo& info) {
    uint16_t ver = static_cast<uint16_t>(info.Length() > 0 ? info[0].ToNumber().Uint32Value() : 0x202u);
    size_t len = 0;
    uint8_t* out = info.Length() > 1 ? opt_u8_ptr(info[1], &len) : nullptr;
    int ret = udswindows_core_wsa_startup(ver, len >= 408 ? out : nullptr);
    return Napi::Number::New(info.Env(), ret);
}

static Napi::Value UdswindowsWsaSocketW(const Napi::CallbackInfo& info) {
    int af = info.Length() > 0 ? info[0].ToNumber().Int32Value() : 0;
    int sock_type = info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0;
    int protocol = info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0;
    size_t proto_len = 0;
    uint8_t* proto_info = info.Length() > 3 ? opt_u8_ptr(info[3], &proto_len) : nullptr;
    uint32_t group = info.Length() > 4 ? info[4].ToNumber().Uint32Value() : 0u;
    uint32_t flags = info.Length() > 5 ? info[5].ToNumber().Uint32Value() : 0u;
    uint64_t s = udswindows_core_wsa_socket_w(
        af,
        sock_type,
        protocol,
        proto_len >= 628 ? proto_info : nullptr,
        group,
        flags
    );
    return ret_u64(info.Env(), s);
}

static Napi::Value UdswindowsSetHandleInformation(const Napi::CallbackInfo& info) {
    uint64_t h = info.Length() > 0 ? arg_u64(info[0]) : 0u;
    uint32_t mask = info.Length() > 1 ? info[1].ToNumber().Uint32Value() : 0u;
    uint32_t flags = info.Length() > 2 ? info[2].ToNumber().Uint32Value() : 0u;
    return Napi::Number::New(info.Env(), udswindows_core_set_handle_information(h, mask, flags));
}

static Napi::Value UdswindowsGetCurrentProcessId(const Napi::CallbackInfo& info) {
    return Napi::Number::New(info.Env(), static_cast<double>(udswindows_core_get_current_process_id()));
}

static Napi::Value UdswindowsWsaDuplicateSocketW(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    uint32_t pid = info.Length() > 1 ? info[1].ToNumber().Uint32Value() : 0u;
    size_t len = 0;
    uint8_t* proto_out = info.Length() > 2 ? opt_u8_ptr(info[2], &len) : nullptr;
    int r = udswindows_core_wsa_duplicate_socket_w(s, pid, len >= 628 ? proto_out : nullptr);
    return Napi::Number::New(info.Env(), r);
}

static Napi::Value UdswindowsBind(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* name = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    int namelen = info.Length() > 2 ? info[2].ToNumber().Int32Value() : static_cast<int>(blen);
    return Napi::Number::New(info.Env(), udswindows_core_bind(s, name, namelen));
}

static Napi::Value UdswindowsListen(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    int backlog = info.Length() > 1 ? info[1].ToNumber().Int32Value() : 128;
    return Napi::Number::New(info.Env(), udswindows_core_listen(s, backlog));
}

static Napi::Value UdswindowsAccept(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* addr = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    int addrlen = info.Length() > 2 ? info[2].ToNumber().Int32Value() : static_cast<int>(blen);
    uint64_t accepted = udswindows_core_accept(
        s,
        addr,
        addr != nullptr ? &addrlen : nullptr
    );
    Napi::Object out = Napi::Object::New(env);
    out.Set("socket", ret_u64(env, accepted));
    out.Set("len", Napi::Number::New(env, addrlen));
    return out;
}

static Napi::Value UdswindowsConnect(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* name = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    int namelen = info.Length() > 2 ? info[2].ToNumber().Int32Value() : static_cast<int>(blen);
    return Napi::Number::New(info.Env(), udswindows_core_connect(s, name, namelen));
}

static Napi::Value UdswindowsClosesocket(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    return Napi::Number::New(info.Env(), udswindows_core_closesocket(s));
}

static Napi::Value UdswindowsRecv(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* buf = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    int len = info.Length() > 2 ? info[2].ToNumber().Int32Value() : static_cast<int>(blen);
    int flags = info.Length() > 3 ? info[3].ToNumber().Int32Value() : 0;
    return Napi::Number::New(info.Env(), udswindows_core_recv(s, buf, len, flags));
}

static Napi::Value UdswindowsSend(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* buf = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    int len = info.Length() > 2 ? info[2].ToNumber().Int32Value() : static_cast<int>(blen);
    int flags = info.Length() > 3 ? info[3].ToNumber().Int32Value() : 0;
    return Napi::Number::New(info.Env(), udswindows_core_send(s, buf, len, flags));
}

static Napi::Value UdswindowsIoctlsocket(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    int cmd = info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0;
    uint32_t arg = info.Length() > 2 ? info[2].ToNumber().Uint32Value() : 0u;
    int r = udswindows_core_ioctlsocket(s, cmd, &arg);
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("arg", Napi::Number::New(env, static_cast<double>(arg)));
    return out;
}

static Napi::Value UdswindowsShutdown(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    int how = info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0;
    return Napi::Number::New(info.Env(), udswindows_core_shutdown(s, how));
}

static Napi::Value UdswindowsGetsockname(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* name = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    int namelen = info.Length() > 2 ? info[2].ToNumber().Int32Value() : static_cast<int>(blen);
    int r = udswindows_core_getsockname(s, name, &namelen);
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("len", Napi::Number::New(env, namelen));
    return out;
}

static Napi::Value UdswindowsGetpeername(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* name = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    int namelen = info.Length() > 2 ? info[2].ToNumber().Int32Value() : static_cast<int>(blen);
    int r = udswindows_core_getpeername(s, name, &namelen);
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("len", Napi::Number::New(env, namelen));
    return out;
}

static Napi::Value UdswindowsSetsockopt(const Napi::CallbackInfo& info) {
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    int level = info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0;
    int optname = info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0;
    size_t blen = 0;
    uint8_t* optval = info.Length() > 3 ? opt_u8_ptr(info[3], &blen) : nullptr;
    int optlen = info.Length() > 4 ? info[4].ToNumber().Int32Value() : static_cast<int>(blen);
    return Napi::Number::New(info.Env(), udswindows_core_setsockopt(s, level, optname, optval, optlen));
}

static Napi::Value UdswindowsGetsockopt(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    int level = info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0;
    int optname = info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0;
    size_t blen = 0;
    uint8_t* optval = info.Length() > 3 ? opt_u8_ptr(info[3], &blen) : nullptr;
    int optlen = info.Length() > 4 ? info[4].ToNumber().Int32Value() : static_cast<int>(blen);
    int r = udswindows_core_getsockopt(s, level, optname, optval, &optlen);
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("len", Napi::Number::New(env, optlen));
    return out;
}

static Napi::Value UdswindowsWsaRecv(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* data_buf = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    uint32_t data_len = info.Length() > 2 ? info[2].ToNumber().Uint32Value() : static_cast<uint32_t>(blen);
    uint32_t flags = info.Length() > 3 ? info[3].ToNumber().Uint32Value() : 0u;
    size_t olen = 0;
    uint8_t* ovl = info.Length() > 4 ? opt_u8_ptr(info[4], &olen) : nullptr;
    uint32_t recvd = 0u;
#ifdef _WIN32
    WSABUF wb;
    wb.len = static_cast<ULONG>(data_len);
    wb.buf = reinterpret_cast<CHAR*>(data_buf);
#else
    uds_win_wsabuf wb;
    wb.len = data_len;
    wb.pad_ = 0u;
    wb.buf = data_buf;
#endif
    int r = udswindows_core_wsa_recv(s, &wb, 1u, &recvd, &flags, olen >= 32 ? ovl : nullptr);
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("recvd", Napi::Number::New(env, static_cast<double>(recvd)));
    out.Set("flags", Napi::Number::New(env, static_cast<double>(flags)));
    return out;
}

static Napi::Value UdswindowsWsaSend(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t blen = 0;
    uint8_t* data_buf = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    uint32_t data_len = info.Length() > 2 ? info[2].ToNumber().Uint32Value() : static_cast<uint32_t>(blen);
    uint32_t flags = info.Length() > 3 ? info[3].ToNumber().Uint32Value() : 0u;
    size_t olen = 0;
    uint8_t* ovl = info.Length() > 4 ? opt_u8_ptr(info[4], &olen) : nullptr;
    uint32_t sent = 0u;
#ifdef _WIN32
    WSABUF wb;
    wb.len = static_cast<ULONG>(data_len);
    wb.buf = reinterpret_cast<CHAR*>(data_buf);
#else
    uds_win_wsabuf wb;
    wb.len = data_len;
    wb.pad_ = 0u;
    wb.buf = data_buf;
#endif
    int r = udswindows_core_wsa_send(s, &wb, 1u, &sent, flags, olen >= 32 ? ovl : nullptr);
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("sent", Napi::Number::New(env, static_cast<double>(sent)));
    return out;
}

static Napi::Value UdswindowsWsaGetOverlappedResult(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t olen = 0;
    uint8_t* ovl = info.Length() > 1 ? opt_u8_ptr(info[1], &olen) : nullptr;
    int wait_flag = info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0;
    uint32_t xfer = 0u;
    uint32_t flags = 0u;
    int r = udswindows_core_wsa_get_overlapped_result(
        s,
        olen >= 32 ? ovl : nullptr,
        &xfer,
        wait_flag,
        &flags
    );
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("transferred", Napi::Number::New(env, static_cast<double>(xfer)));
    out.Set("flags", Napi::Number::New(env, static_cast<double>(flags)));
    return out;
}

static Napi::Value UdswindowsWsaIoctlExtensionPtr(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t s = info.Length() > 0 ? arg_u64(info[0]) : UDS_INVALID_SOCKET;
    size_t glen = 0;
    uint8_t* guid = info.Length() > 1 ? opt_u8_ptr(info[1], &glen) : nullptr;
    uint64_t fn_ptr = 0u;
    uint32_t bytes = 0u;
    int r = udswindows_core_wsa_ioctl_extension_ptr(
        s,
        glen >= 16 ? guid : nullptr,
        &fn_ptr,
        &bytes
    );
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("fnPtr", ret_u64(env, fn_ptr));
    out.Set("bytes", Napi::Number::New(env, static_cast<double>(bytes)));
    return out;
}

static Napi::Value UdswindowsCallConnectEx(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t fn_ptr = info.Length() > 0 ? arg_u64(info[0]) : 0u;
    uint64_t s = info.Length() > 1 ? arg_u64(info[1]) : UDS_INVALID_SOCKET;
    size_t nlen = 0;
    uint8_t* name = info.Length() > 2 ? opt_u8_ptr(info[2], &nlen) : nullptr;
    int namelen = info.Length() > 3 ? info[3].ToNumber().Int32Value() : static_cast<int>(nlen);
    size_t slen = 0;
    uint8_t* send_buf = info.Length() > 4 ? opt_u8_ptr(info[4], &slen) : nullptr;
    uint32_t send_data_len = info.Length() > 5 ? info[5].ToNumber().Uint32Value() : static_cast<uint32_t>(slen);
    size_t olen = 0;
    uint8_t* ovl = info.Length() > 6 ? opt_u8_ptr(info[6], &olen) : nullptr;
    uint32_t sent = 0u;
    int r = udswindows_core_call_connect_ex(
        fn_ptr,
        s,
        name,
        namelen,
        send_buf,
        send_data_len,
        &sent,
        olen >= 32 ? ovl : nullptr
    );
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("sent", Napi::Number::New(env, static_cast<double>(sent)));
    return out;
}

static Napi::Value UdswindowsCallAcceptEx(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t fn_ptr = info.Length() > 0 ? arg_u64(info[0]) : 0u;
    uint64_t listen_sock = info.Length() > 1 ? arg_u64(info[1]) : UDS_INVALID_SOCKET;
    uint64_t accept_sock = info.Length() > 2 ? arg_u64(info[2]) : UDS_INVALID_SOCKET;
    size_t out_len = 0;
    uint8_t* output_buf = info.Length() > 3 ? opt_u8_ptr(info[3], &out_len) : nullptr;
    uint32_t recv_data_len = info.Length() > 4 ? info[4].ToNumber().Uint32Value() : 0u;
    uint32_t local_addr_len = info.Length() > 5 ? info[5].ToNumber().Uint32Value() : 0u;
    uint32_t remote_addr_len = info.Length() > 6 ? info[6].ToNumber().Uint32Value() : 0u;
    size_t olen = 0;
    uint8_t* ovl = info.Length() > 7 ? opt_u8_ptr(info[7], &olen) : nullptr;
    uint32_t recvd = 0u;
    int r = udswindows_core_call_accept_ex(
        fn_ptr,
        listen_sock,
        accept_sock,
        output_buf,
        recv_data_len,
        local_addr_len,
        remote_addr_len,
        &recvd,
        olen >= 32 ? ovl : nullptr
    );
    Napi::Object out = Napi::Object::New(env);
    out.Set("rc", Napi::Number::New(env, r));
    out.Set("recvd", Napi::Number::New(env, static_cast<double>(recvd)));
    return out;
}

static Napi::Value UdswindowsCallGetAcceptExSockaddrs(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    uint64_t fn_ptr = info.Length() > 0 ? arg_u64(info[0]) : 0u;
    size_t blen = 0;
    uint8_t* buffer = info.Length() > 1 ? opt_u8_ptr(info[1], &blen) : nullptr;
    uint32_t recv_data_len = info.Length() > 2 ? info[2].ToNumber().Uint32Value() : 0u;
    uint32_t local_addr_len = info.Length() > 3 ? info[3].ToNumber().Uint32Value() : 0u;
    uint32_t remote_addr_len = info.Length() > 4 ? info[4].ToNumber().Uint32Value() : 0u;
    uint64_t local_sa = 0u;
    int local_len = 0;
    uint64_t remote_sa = 0u;
    int remote_len = 0;
    udswindows_core_call_get_accept_ex_sockaddrs(
        fn_ptr,
        buffer,
        recv_data_len,
        local_addr_len,
        remote_addr_len,
        &local_sa,
        &local_len,
        &remote_sa,
        &remote_len
    );
    uintptr_t base_addr = reinterpret_cast<uintptr_t>(buffer);
    uint32_t local_off = (buffer != nullptr && local_sa >= base_addr) ? static_cast<uint32_t>(local_sa - base_addr) : 0u;
    uint32_t remote_off = (buffer != nullptr && remote_sa >= base_addr) ? static_cast<uint32_t>(remote_sa - base_addr) : 0u;
    Napi::Object out = Napi::Object::New(env);
    out.Set("localOffset", Napi::Number::New(env, static_cast<double>(local_off)));
    out.Set("localLen", Napi::Number::New(env, local_len));
    out.Set("remoteOffset", Napi::Number::New(env, static_cast<double>(remote_off)));
    out.Set("remoteLen", Napi::Number::New(env, remote_len));
    return out;
}

static Napi::Object Init(Napi::Env env, Napi::Object exports) {
    exports.Set("udswindowsHostKind", Napi::Function::New(env, UdswindowsHostKind));
    exports.Set("udswindowsWsaGetLastError", Napi::Function::New(env, UdswindowsWsaGetLastError));
    exports.Set("udswindowsWsaSetLastError", Napi::Function::New(env, UdswindowsWsaSetLastError));
    exports.Set("udswindowsGetLastError", Napi::Function::New(env, UdswindowsGetLastError));
    exports.Set("udswindowsWsaStartup", Napi::Function::New(env, UdswindowsWsaStartup));
    exports.Set("udswindowsWsaSocketW", Napi::Function::New(env, UdswindowsWsaSocketW));
    exports.Set("udswindowsSetHandleInformation", Napi::Function::New(env, UdswindowsSetHandleInformation));
    exports.Set("udswindowsGetCurrentProcessId", Napi::Function::New(env, UdswindowsGetCurrentProcessId));
    exports.Set("udswindowsWsaDuplicateSocketW", Napi::Function::New(env, UdswindowsWsaDuplicateSocketW));
    exports.Set("udswindowsBind", Napi::Function::New(env, UdswindowsBind));
    exports.Set("udswindowsListen", Napi::Function::New(env, UdswindowsListen));
    exports.Set("udswindowsAccept", Napi::Function::New(env, UdswindowsAccept));
    exports.Set("udswindowsConnect", Napi::Function::New(env, UdswindowsConnect));
    exports.Set("udswindowsClosesocket", Napi::Function::New(env, UdswindowsClosesocket));
    exports.Set("udswindowsRecv", Napi::Function::New(env, UdswindowsRecv));
    exports.Set("udswindowsSend", Napi::Function::New(env, UdswindowsSend));
    exports.Set("udswindowsIoctlsocket", Napi::Function::New(env, UdswindowsIoctlsocket));
    exports.Set("udswindowsShutdown", Napi::Function::New(env, UdswindowsShutdown));
    exports.Set("udswindowsGetsockname", Napi::Function::New(env, UdswindowsGetsockname));
    exports.Set("udswindowsGetpeername", Napi::Function::New(env, UdswindowsGetpeername));
    exports.Set("udswindowsSetsockopt", Napi::Function::New(env, UdswindowsSetsockopt));
    exports.Set("udswindowsGetsockopt", Napi::Function::New(env, UdswindowsGetsockopt));
    exports.Set("udswindowsWsaRecv", Napi::Function::New(env, UdswindowsWsaRecv));
    exports.Set("udswindowsWsaSend", Napi::Function::New(env, UdswindowsWsaSend));
    exports.Set("udswindowsWsaGetOverlappedResult", Napi::Function::New(env, UdswindowsWsaGetOverlappedResult));
    exports.Set("udswindowsWsaIoctlExtensionPtr", Napi::Function::New(env, UdswindowsWsaIoctlExtensionPtr));
    exports.Set("udswindowsCallConnectEx", Napi::Function::New(env, UdswindowsCallConnectEx));
    exports.Set("udswindowsCallAcceptEx", Napi::Function::New(env, UdswindowsCallAcceptEx));
    exports.Set("udswindowsCallGetAcceptExSockaddrs", Napi::Function::New(env, UdswindowsCallGetAcceptExSockaddrs));
    return exports;
}

}  // namespace

NODE_API_MODULE(ffi_native, Init)
