@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.ffi.cstr.CStr
import io.github.kotlinmania.rustlang.core.ffi.primitives.CInt
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.sizeOf
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result

public fun lastError(): IoError = IoError.fromRawOsError(wsaGetLastError())

public interface IsMinusOne {
    public fun isMinusOne(): Boolean
}

public fun Byte.isMinusOne(): Boolean = this == (-1).toByte()

public fun Short.isMinusOne(): Boolean = this == (-1).toShort()

public fun Int.isMinusOne(): Boolean = this == -1

public fun Long.isMinusOne(): Boolean = this == -1L

public fun <T : IsMinusOne> cvt(t: T): IoResult<T> =
    if (t.isMinusOne()) {
        Result.Err(lastError())
    } else {
        Result.Ok(t)
    }

public fun cvt(t: Byte): IoResult<Byte> =
    if (t.isMinusOne()) {
        Result.Err(lastError())
    } else {
        Result.Ok(t)
    }

public fun cvt(t: Short): IoResult<Short> =
    if (t.isMinusOne()) {
        Result.Err(lastError())
    } else {
        Result.Ok(t)
    }

public fun cvt(t: Int): IoResult<Int> =
    if (t.isMinusOne()) {
        Result.Err(lastError())
    } else {
        Result.Ok(t)
    }

public fun cvt(t: Long): IoResult<Long> =
    if (t.isMinusOne()) {
        Result.Err(lastError())
    } else {
        Result.Ok(t)
    }

public sealed class AddressKind {
    public data object Unnamed : AddressKind()

    public data class Pathname(
        public val value: Path,
    ) : AddressKind()

    public data class Abstract(
        public val value: List<UByte>,
    ) : AddressKind()
}

/**
 * An address associated with a Unix socket.
 */
public open class SocketAddr(
    public val addr: SockaddrUn,
    public val len: CInt,
) {
    public open fun clone(): SocketAddr = SocketAddr(addr.clone(), len)

    /**
     * Returns true if and only if the address is unnamed.
     */
    public open fun isUnnamed(): Boolean = address() is AddressKind.Unnamed

    /**
     * Returns the contents of this address if it is a `pathname` address.
     */
    public open fun asPathname(): Path? =
        when (val kind = address()) {
            is AddressKind.Pathname -> kind.value
            else -> null
        }

    internal open fun address(): AddressKind {
        val offset = sunPathOffset(addr)
        val pathLen = (len - offset).coerceAtLeast(0).coerceAtMost(addr.sunPath.size)
        val pathBytes = List(addr.sunPath.size) { idx -> addr.sunPath[idx].toUByte() }
        return if (pathLen == 0 || addr.sunPath[0] == 0.toByte()) {
            AddressKind.Unnamed
        } else {
            val slice = pathBytes.subList(0, pathLen)
            val pathname =
                when (val withNul = CStr.fromBytesWithNul(slice)) {
                    is Result.Ok<*, *> -> withNul.okValue()
                    is Result.Err<*, *> -> CStr.fromBytesWithNulUnchecked(slice)
                }
            AddressKind.Pathname(Path.new(pathname.toStr().unwrap()))
        }
    }

    public open fun fmt(fmt: StringBuilder) {
        when (val kind = address()) {
            AddressKind.Unnamed -> fmt.append("(unnamed)")
            is AddressKind.Abstract -> fmt.append("${AsciiEscaped(kind.value)} (abstract)")
            is AddressKind.Pathname -> fmt.append("${kind.value} (pathname)")
        }
    }

    public open fun eq(other: SocketAddr): Boolean {
        if (len != other.len || addr.sunFamily != other.addr.sunFamily) {
            return false
        }
        return addr.sunPath.contentEquals(other.addr.sunPath)
    }

    public override fun equals(other: Any?): Boolean = other is SocketAddr && eq(other)

    public override fun hashCode(): Int = 31 * addr.hashCode() + len

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    public companion object {
        internal fun new(f: (MutPtr, MutPtr) -> CInt): IoResult<SocketAddr> {
            val addrLocal = AddressableLocal(SockaddrUn(), SockaddrUn.LAYOUT)
            val lenLocal = AddressableLocal(sizeOf(SockaddrUn.LAYOUT), PrimitiveLayouts.I32)
            val rc = f(addrLocal.asMutPtr(), lenLocal.asMutPtr())
            when (val checkRes = cvt(rc)) {
                is Result.Ok<*, *> -> checkRes.okValue()
                is Result.Err<*, *> -> return Result.Err(checkRes.errValue())
            }
            val outAddr by addrLocal
            val outLen by lenLocal
            return fromParts(outAddr, outLen)
        }

        internal fun fromParts(
            addr: SockaddrUn,
            len: CInt,
        ): IoResult<SocketAddr> {
            var resolvedLen = len
            if (resolvedLen == 0) {
                resolvedLen = sunPathOffset(addr)
            } else if (addr.sunFamily != AF_UNIX) {
                return Result.Err(
                    IoError.new(
                        ErrorKind.InvalidInput,
                        "file descriptor did not correspond to a Unix socket",
                    ),
                )
            }
            return Result.Ok(SocketAddr(addr.clone(), resolvedLen))
        }
    }
}

public fun fromSockaddrUn(
    addr: SockaddrUn,
    len: CInt,
): IoResult<SocketAddr> = SocketAddr.fromParts(addr, len)

public fun fromPath(path: Path): IoResult<SocketAddr> {
    val (addr, len) =
        when (val res = sockaddrUn(path)) {
            is Result.Ok<*, *> -> res.okValue()
            is Result.Err<*, *> -> return Result.Err(res.errValue())
        }
    return SocketAddr.fromParts(addr, len)
}

public fun fromPath(path: String): IoResult<SocketAddr> = fromPath(Path.new(path))

public open class AsciiEscaped(
    public val value: List<UByte>,
) {
    public open fun fmt(fmt: StringBuilder) {
        fmt.append('"')
        for (byte in value) {
            appendAsciiEscapeDefault(fmt, byte)
        }
        fmt.append('"')
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    public companion object {
        private const val HEX_DIGITS: String = "0123456789abcdef"

        internal fun appendAsciiEscapeDefault(
            out: StringBuilder,
            byte: UByte,
        ) {
            when (val b = byte.toInt() and 0xFF) {
                '\t'.code -> out.append("\\t")
                '\r'.code -> out.append("\\r")
                '\n'.code -> out.append("\\n")
                '\\'.code -> out.append("\\\\")
                '\''.code -> out.append("\\'")
                '"'.code -> out.append("\\\"")
                in 0x20..0x7E -> out.append(b.toChar())
                else -> {
                    out.append("\\x")
                    out.append(HEX_DIGITS[(b ushr 4) and 0x0F])
                    out.append(HEX_DIGITS[b and 0x0F])
                }
            }
        }
    }
}
