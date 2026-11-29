@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.error.Error
import io.github.kotlinmania.rustlang.core.intrinsics.KmForgettableResource
import io.github.kotlinmania.rustlang.core.intrinsics.KmResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmRegisterResourceCleaner
import io.github.kotlinmania.rustlang.core.mem.forget
import io.github.kotlinmania.rustlang.core.result.Result

public enum class ErrorKind {
    NotFound,
    PermissionDenied,
    ConnectionRefused,
    ConnectionReset,
    ConnectionAborted,
    NotConnected,
    AddrInUse,
    AddrNotAvailable,
    BrokenPipe,
    AlreadyExists,
    WouldBlock,
    InvalidInput,
    InvalidData,
    TimedOut,
    WriteZero,
    Interrupted,
    Unsupported,
    UnexpectedEof,
    Other,
}

public open class IoError(
    private val errorKind: ErrorKind,
    private val detailMessage: String,
    private val osCode: Int? = null,
) : Error {
    public fun kind(): ErrorKind = errorKind

    public fun rawOsError(): Int? = osCode

    public override fun description(): String = detailMessage

    public override fun toString(): String =
        if (osCode != null) {
            "$detailMessage (os error $osCode)"
        } else {
            detailMessage
        }

    public override fun equals(other: Any?): Boolean =
        other is IoError &&
            errorKind == other.errorKind &&
            detailMessage == other.detailMessage &&
            osCode == other.osCode

    public override fun hashCode(): Int {
        var result = errorKind.hashCode()
        result = 31 * result + detailMessage.hashCode()
        result = 31 * result + (osCode ?: 0)
        return result
    }

    public companion object {
        public fun new(
            kind: ErrorKind,
            message: String,
        ): IoError = IoError(kind, message, null)

        public fun from(kind: ErrorKind): IoError = IoError(kind, kind.name, null)

        public fun fromRawOsError(code: Int): IoError {
            val kind = mapOsErrorKind(code)
            return IoError(kind, "Windows socket error $code (${kind.name})", code)
        }

        public fun lastOsError(): IoError = fromRawOsError(winGetLastError())

        private fun mapOsErrorKind(code: Int): ErrorKind =
            when (code) {
                2, 3 -> ErrorKind.NotFound
                5, 10013 -> ErrorKind.PermissionDenied
                6, 87, 10014, 10022, 10038, 10063 -> ErrorKind.InvalidInput
                80, 183 -> ErrorKind.AlreadyExists
                109 -> ErrorKind.BrokenPipe
                997, 10035, 10036, 10037 -> ErrorKind.WouldBlock
                10004 -> ErrorKind.Interrupted
                10045, 10047 -> ErrorKind.Unsupported
                10048 -> ErrorKind.AddrInUse
                10049 -> ErrorKind.AddrNotAvailable
                10053 -> ErrorKind.ConnectionAborted
                10054 -> ErrorKind.ConnectionReset
                10057, 10058 -> ErrorKind.NotConnected
                10060 -> ErrorKind.TimedOut
                10061 -> ErrorKind.ConnectionRefused
                else -> ErrorKind.Other
            }
    }
}

public typealias IoResult<T> = Result<T, IoError>

public open class Path(
    private val raw: String,
) {
    public fun toStr(): String? =
        if (hasUnpairedSurrogate(raw)) {
            null
        } else {
            raw
        }

    public fun asStr(): String = raw

    public fun join(child: String): PathBuf {
        val base = raw.trimEnd('/', '\\')
        val joined =
            if (base.isEmpty()) {
                child
            } else {
                "$base/$child"
            }
        return PathBuf(joined)
    }

    public override fun toString(): String = "\"${escapeDebugString(raw)}\""

    public override fun equals(other: Any?): Boolean = other is Path && raw == other.raw

    public override fun hashCode(): Int = raw.hashCode()

    public companion object {
        public fun new(path: String): Path = Path(path)

        private fun hasUnpairedSurrogate(text: String): Boolean {
            var i = 0
            while (i < text.length) {
                val c = text[i]
                if (c.isHighSurrogate()) {
                    if (i + 1 >= text.length || !text[i + 1].isLowSurrogate()) {
                        return true
                    }
                    i += 2
                    continue
                }
                if (c.isLowSurrogate()) {
                    return true
                }
                i++
            }
            return false
        }

        private fun escapeDebugString(text: String): String {
            val sb = StringBuilder(text.length)
            for (ch in text) {
                when (ch) {
                    '\\' -> sb.append("\\\\")
                    '"' -> sb.append("\\\"")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    '\u0000' -> sb.append("\\0")
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }
    }
}

public class PathBuf(
    raw: String,
) : Path(raw) {
    public fun asPath(): Path = this

    public companion object {
        public fun from(path: String): PathBuf = PathBuf(path)
    }
}

public fun String.toUdsPath(): Path = Path.new(this)

public enum class Shutdown {
    Read,
    Write,
    Both,
}

public typealias RawSocket = ULong

public class BorrowedSocket private constructor(
    private val raw: RawSocket,
) : AsRawSocket {
    public override fun asRawSocket(): RawSocket = raw

    public companion object {
        public fun borrowRaw(raw: RawSocket): BorrowedSocket = BorrowedSocket(raw)
    }
}

public class OwnedSocket private constructor(
    private var raw: RawSocket,
) : AsRawSocket,
    IntoRawSocket,
    AsSocket,
    KmForgettableResource,
    AutoCloseable {
    private var closed: Boolean = false
    private val cleaner: KmResourceCleaner =
        kmRegisterResourceCleaner(this) {
            val handle = raw
            if (handle != INVALID_SOCKET) {
                winsockClosesocket(handle)
            }
        }

    public override fun asRawSocket(): RawSocket = raw

    public override fun asSocket(): BorrowedSocket = BorrowedSocket.borrowRaw(raw)

    public override fun intoRawSocket(): RawSocket {
        val ret = raw
        forget(this)
        return ret
    }

    public override fun disarmCleaner() {
        closed = true
        cleaner.disarm()
    }

    public override fun close() {
        if (!closed) {
            closed = true
            cleaner.disarm()
            if (raw != INVALID_SOCKET) {
                winsockClosesocket(raw)
            }
        }
    }

    public companion object {
        public fun fromRawSocket(sock: RawSocket): OwnedSocket = OwnedSocket(sock)
    }
}

public interface AsRawSocket {
    public fun asRawSocket(): RawSocket
}

public interface FromRawSocket<T> {
    public fun fromRawSocket(sock: RawSocket): T
}

public interface IntoRawSocket {
    public fun intoRawSocket(): RawSocket
}

public interface AsSocket {
    public fun asSocket(): BorrowedSocket
}

public interface Read {
    public fun read(buf: MutableList<UByte>): IoResult<Int>

    public fun readBytes(buf: ByteArray): IoResult<Int> {
        val tmp = MutableList(buf.size) { 0u.toUByte() }
        return when (val r = read(tmp)) {
            is Result.Ok<*, *> -> {
                val n = r.okValue()
                for (i in 0 until n) {
                    buf[i] = tmp[i].toByte()
                }
                Result.Ok(n)
            }
            is Result.Err<*, *> -> Result.Err(r.errValue())
        }
    }

    public fun readExact(buf: MutableList<UByte>): IoResult<Unit> {
        var offset = 0
        while (offset < buf.size) {
            val chunk = MutableList(buf.size - offset) { 0u.toUByte() }
            when (val r = read(chunk)) {
                is Result.Ok<*, *> -> {
                    val n = r.okValue()
                    if (n == 0) {
                        return Result.Err(IoError.new(ErrorKind.UnexpectedEof, "failed to fill whole buffer"))
                    }
                    for (i in 0 until n) {
                        buf[offset + i] = chunk[i]
                    }
                    offset += n
                }
                is Result.Err<*, *> -> {
                    val err = r.errValue()
                    if (err.kind() != ErrorKind.Interrupted) {
                        return Result.Err(err)
                    }
                }
            }
        }
        return Result.Ok(Unit)
    }

    public fun readToEnd(buf: MutableList<UByte>): IoResult<Int> {
        var total = 0
        val scratch = MutableList(1024) { 0u.toUByte() }
        while (true) {
            when (val r = read(scratch)) {
                is Result.Ok<*, *> -> {
                    val n = r.okValue()
                    if (n == 0) {
                        return Result.Ok(total)
                    }
                    for (i in 0 until n) {
                        buf.add(scratch[i])
                    }
                    total += n
                }
                is Result.Err<*, *> -> {
                    val err = r.errValue()
                    if (err.kind() != ErrorKind.Interrupted) {
                        return Result.Err(err)
                    }
                }
            }
        }
    }

    public fun readToString(out: StringBuilder): IoResult<Int> {
        val bytes = mutableListOf<UByte>()
        return when (val r = readToEnd(bytes)) {
            is Result.Ok<*, *> -> {
                val raw = ByteArray(bytes.size) { idx -> bytes[idx].toByte() }
                out.append(raw.decodeToString())
                Result.Ok(r.okValue())
            }
            is Result.Err<*, *> -> Result.Err(r.errValue())
        }
    }
}

public interface Write {
    public fun write(buf: List<UByte>): IoResult<Int>

    public fun flush(): IoResult<Unit>

    public fun writeBytes(buf: ByteArray): IoResult<Int> = write(buf.map { it.toUByte() })

    public fun writeAll(buf: List<UByte>): IoResult<Unit> {
        var offset = 0
        while (offset < buf.size) {
            val slice = buf.subList(offset, buf.size)
            when (val r = write(slice)) {
                is Result.Ok<*, *> -> {
                    val n = r.okValue()
                    if (n == 0) {
                        return Result.Err(IoError.new(ErrorKind.WriteZero, "failed to write whole buffer"))
                    }
                    offset += n
                }
                is Result.Err<*, *> -> {
                    val err = r.errValue()
                    if (err.kind() != ErrorKind.Interrupted) {
                        return Result.Err(err)
                    }
                }
            }
        }
        return Result.Ok(Unit)
    }

    public fun writeAllBytes(buf: ByteArray): IoResult<Unit> = writeAll(buf.map { it.toUByte() })
}
