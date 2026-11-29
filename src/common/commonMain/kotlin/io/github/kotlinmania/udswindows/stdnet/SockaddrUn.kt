@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.udswindows.stdnet

import io.github.kotlinmania.rustlang.core.ffi.cstr.CStr
import io.github.kotlinmania.rustlang.core.ffi.primitives.CInt
import io.github.kotlinmania.rustlang.core.fmt.DebugStruct
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU16
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU8
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU16
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU8
import io.github.kotlinmania.rustlang.core.mem.AddressableLocal
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.result.Result

public const val AF_UNIX: UShort = 1u
public const val SUN_PATH_LEN: Int = 108

public open class SockaddrUn(
    public var sunFamily: UShort = AF_UNIX,
    public var sunPath: ByteArray = ByteArray(SUN_PATH_LEN),
) {
    init {
        require(sunPath.size == SUN_PATH_LEN) {
            "sunPath must have length $SUN_PATH_LEN, got ${sunPath.size}"
        }
    }

    public open fun clone(): SockaddrUn = SockaddrUn(sunFamily, sunPath.copyOf())

    public open fun fmt(fmt: StringBuilder) {
        val rawUBytes = List(sunPath.size) { idx -> sunPath[idx].toUByte() }
        val path =
            when (val cstrRes = CStr.fromBytesUntilNul(rawUBytes)) {
                is Result.Ok<*, *> -> cstrRes.okValue().toStr().unwrapOr("???")
                is Result.Err<*, *> -> "???"
            }
        DebugStruct(fmt, "sockaddr_un")
            .field("sun_family", sunFamily)
            .field("sun_path", "\"$path\"")
            .finish()
    }

    public override fun toString(): String {
        val sb = StringBuilder()
        fmt(sb)
        return sb.toString()
    }

    public override fun equals(other: Any?): Boolean =
        other is SockaddrUn &&
            sunFamily == other.sunFamily &&
            sunPath.contentEquals(other.sunPath)

    public override fun hashCode(): Int = 31 * sunFamily.hashCode() + sunPath.contentHashCode()

    public companion object {
        public const val SIZE_BYTES: Long = 110L
        public const val ALIGN_BYTES: Long = 2L
        public const val SUN_PATH_OFFSET_BYTES: Int = 2

        public val LAYOUT: TypeLayout<SockaddrUn> =
            object : TypeLayout<SockaddrUn> {
                override val sizeBytes: Long = SIZE_BYTES
                override val alignBytes: Long = ALIGN_BYTES

                override fun readNative(addr: Long): SockaddrUn {
                    val family = kmLoadU16(addr)
                    val path = ByteArray(SUN_PATH_LEN) { idx -> kmLoadU8(addr + SUN_PATH_OFFSET_BYTES + idx).toByte() }
                    return SockaddrUn(family, path)
                }

                override fun writeNative(
                    addr: Long,
                    value: SockaddrUn,
                ) {
                    kmStoreU16(addr, value.sunFamily)
                    for (idx in 0 until SUN_PATH_LEN) {
                        val b = if (idx < value.sunPath.size) value.sunPath[idx].toUByte() else 0u.toUByte()
                        kmStoreU8(addr + SUN_PATH_OFFSET_BYTES + idx, b)
                    }
                }
            }
    }
}

public fun sunPathOffset(addr: SockaddrUn): Int {
    val local = AddressableLocal(addr, SockaddrUn.LAYOUT)
    val base = local.rawAddress
    val pathAddr = base + SockaddrUn.SUN_PATH_OFFSET_BYTES
    return (pathAddr - base).toInt()
}

public fun sockaddrUn(path: Path): IoResult<Pair<SockaddrUn, CInt>> {
    val addr = SockaddrUn(sunFamily = AF_UNIX, sunPath = ByteArray(SUN_PATH_LEN))
    val str =
        path.toStr()
            ?: return Result.Err(IoError.new(ErrorKind.InvalidInput, "path contains invalid characters"))
    val bytes = str.encodeToByteArray()

    if (bytes.any { it == 0.toByte() }) {
        return Result.Err(IoError.new(ErrorKind.InvalidInput, "paths may not contain interior null bytes"))
    }
    if (bytes.size >= addr.sunPath.size) {
        return Result.Err(IoError.new(ErrorKind.InvalidInput, "path must be shorter than SUN_LEN"))
    }
    for (idx in bytes.indices) {
        addr.sunPath[idx] = bytes[idx]
    }
    var len = sunPathOffset(addr) + bytes.size
    val first = bytes.firstOrNull()
    if (first != null && first != 0.toByte()) {
        len += 1
    }
    return Result.Ok(Pair(addr, len))
}

public fun sockaddrUn(path: String): IoResult<Pair<SockaddrUn, CInt>> = sockaddrUn(Path.new(path))
