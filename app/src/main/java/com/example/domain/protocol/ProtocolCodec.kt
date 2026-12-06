package com.example.domain.protocol

import com.example.domain.model.ProtobufSchemaSummary
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class ProtoField(
    val fieldNumber: Int,
    val wireType: Int,
    val varintValue: Long? = null,
    val bytesValue: ByteArray? = null
) {
    fun asUtf8(): String? = bytesValue?.toString(Charsets.UTF_8)
    fun asHex(): String = bytesValue?.joinToString("") { "%02x".format(it) } ?: ""
}

/**
 * Pure Kotlin conversion of the wire-format protobuf, ULEB128/ZigZag varint,
 * CRC-7 checksum, and TEA-CBC + OICQ primitives from `homor_rudp.py` and `br_engine.py`.
 * Zero production secrets are embedded; callers supply any 16-byte TEA key at runtime.
 */
object ProtocolCodec {

    private const val TEA_DELTA: Long = 0x9E3779B9L
    private const val TEA_ROUNDS: Int = 16
    private const val MASK32: Long = 0xFFFFFFFFL

    private val crc7Table: IntArray = IntArray(256) { b ->
        var c = 0
        for (i in 0 until 8) {
            val top = ((c ushr 6) and 1) xor ((b ushr (7 - i)) and 1)
            c = (c shl 1) and 0x7F
            if (top != 0) {
                c = c xor 0x09
            }
        }
        c
    }

    fun crc7(data: ByteArray): Int {
        var crc = 0
        for (byte in data) {
            val idx = ((crc shl 1) xor (byte.toInt() and 0xFF)) and 0xFF
            crc = crc7Table[idx]
        }
        return crc and 0x7F
    }

    fun encodeVarint(value: Long): ByteArray {
        val out = ByteArrayOutputStream()
        var v = value
        while (true) {
            val b = (v and 0x7FL).toInt()
            v = v ushr 7
            if (v == 0L) {
                out.write(b)
                break
            } else {
                out.write(b or 0x80)
            }
        }
        return out.toByteArray()
    }

    fun decodeVarint(data: ByteArray, startOffset: Int): Pair<Long, Int>? {
        var result = 0L
        var shift = 0
        var offset = startOffset
        while (offset < data.size && shift < 64) {
            val b = data[offset].toInt() and 0xFF
            offset++
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) {
                return result to offset
            }
            shift += 7
        }
        return null
    }

    fun zigZagEncode(n: Long): Long = (n shl 1) xor (n shr 63)

    fun zigZagDecode(n: Long): Long = (n ushr 1) xor -(n and 1L)

    fun encodeProtoVarint(fieldNumber: Int, value: Long): ByteArray {
        val tag = encodeVarint(((fieldNumber.toLong() shl 3) or 0L))
        val body = encodeVarint(value)
        return tag + body
    }

    fun encodeProtoString(fieldNumber: Int, value: String): ByteArray =
        encodeProtoBytes(fieldNumber, value.toByteArray(Charsets.UTF_8))

    fun encodeProtoBytes(fieldNumber: Int, value: ByteArray): ByteArray {
        val tag = encodeVarint(((fieldNumber.toLong() shl 3) or 2L))
        val len = encodeVarint(value.size.toLong())
        return tag + len + value
    }

    fun decodeProtoFields(data: ByteArray): List<ProtoField> {
        val fields = mutableListOf<ProtoField>()
        var offset = 0
        while (offset < data.size) {
            val keyPair = decodeVarint(data, offset) ?: break
            val key = keyPair.first
            offset = keyPair.second
            val fieldNumber = (key ushr 3).toInt()
            val wireType = (key and 0x07L).toInt()
            when (wireType) {
                0 -> {
                    val valPair = decodeVarint(data, offset) ?: break
                    offset = valPair.second
                    fields += ProtoField(fieldNumber, wireType, varintValue = valPair.first)
                }
                1 -> {
                    if (offset + 8 > data.size) break
                    val slice = data.copyOfRange(offset, offset + 8)
                    offset += 8
                    fields += ProtoField(fieldNumber, wireType, bytesValue = slice)
                }
                2 -> {
                    val lenPair = decodeVarint(data, offset) ?: break
                    val len = lenPair.first.toInt()
                    offset = lenPair.second
                    if (len < 0 || offset + len > data.size) break
                    val slice = data.copyOfRange(offset, offset + len)
                    offset += len
                    fields += ProtoField(fieldNumber, wireType, bytesValue = slice)
                }
                5 -> {
                    if (offset + 4 > data.size) break
                    val slice = data.copyOfRange(offset, offset + 4)
                    offset += 4
                    fields += ProtoField(fieldNumber, wireType, bytesValue = slice)
                }
                else -> break
            }
        }
        return fields
    }

    fun oicqPad(payload: ByteArray): ByteArray {
        val padLen = (8 - (payload.size + 10) % 8) % 8
        val out = ByteArray(3 + padLen + payload.size + 7)
        out[0] = padLen.toByte()
        payload.copyInto(out, destinationOffset = 3 + padLen)
        return out
    }

    fun oicqUnpad(padded: ByteArray): ByteArray? {
        if (padded.size < 10) return null
        for (i in 1..7) {
            if (padded[padded.size - i] != 0.toByte()) return null
        }
        val padLen = padded[0].toInt() and 0x07
        val start = 3 + padLen
        val end = padded.size - 7
        return if (start <= end) padded.copyOfRange(start, end) else ByteArray(0)
    }

    fun teaEncode(payload: ByteArray, key: ByteArray): ByteArray {
        require(key.size == 16) { "TEA-CBC requires a 16-byte key" }
        val padded = oicqPad(payload)
        return teaCbcEncrypt(padded, key)
    }

    fun teaDecode(data: ByteArray, key: ByteArray): ByteArray? {
        if (key.size != 16 || data.size < 8 || data.size % 8 != 0) return null
        return oicqUnpad(teaCbcDecrypt(data, key))
    }

    private fun keyWords(key: ByteArray): LongArray {
        val bb = ByteBuffer.wrap(key).order(ByteOrder.LITTLE_ENDIAN)
        return longArrayOf(
            bb.int.toLong() and MASK32,
            bb.int.toLong() and MASK32,
            bb.int.toLong() and MASK32,
            bb.int.toLong() and MASK32
        )
    }

    private fun teaEncBlock(v0In: Long, v1In: Long, k: LongArray): Pair<Long, Long> {
        var v0 = v0In and MASK32
        var v1 = v1In and MASK32
        var sum = 0L
        for (i in 0 until TEA_ROUNDS) {
            sum = (sum + TEA_DELTA) and MASK32
            v0 = (v0 + (
                (((v1 shl 4) + k[0]) and MASK32) xor
                    ((v1 + sum) and MASK32) xor
                    (((v1 ushr 5) + k[1]) and MASK32)
                )) and MASK32
            v1 = (v1 + (
                (((v0 shl 4) + k[2]) and MASK32) xor
                    ((v0 + sum) and MASK32) xor
                    (((v0 ushr 5) + k[3]) and MASK32)
                )) and MASK32
        }
        return v0 to v1
    }

    private fun teaDecBlock(v0In: Long, v1In: Long, k: LongArray): Pair<Long, Long> {
        var v0 = v0In and MASK32
        var v1 = v1In and MASK32
        var sum = (TEA_DELTA * TEA_ROUNDS) and MASK32
        for (i in 0 until TEA_ROUNDS) {
            v1 = (v1 - (
                (((v0 shl 4) + k[2]) and MASK32) xor
                    ((v0 + sum) and MASK32) xor
                    (((v0 ushr 5) + k[3]) and MASK32)
                )) and MASK32
            v0 = (v0 - (
                (((v1 shl 4) + k[0]) and MASK32) xor
                    ((v1 + sum) and MASK32) xor
                    (((v1 ushr 5) + k[1]) and MASK32)
                )) and MASK32
            sum = (sum - TEA_DELTA) and MASK32
        }
        return v0 to v1
    }

    private fun teaCbcEncrypt(rawData: ByteArray, key: ByteArray): ByteArray {
        val rem = rawData.size % 8
        val data = if (rem == 0) rawData else rawData + ByteArray(8 - rem)
        val k = keyWords(key)
        val out = ByteArray(data.size)
        var pi = ByteArray(8)
        var pc = ByteArray(8)
        val block = ByteArray(8)
        val enc = ByteArray(8)

        var i = 0
        while (i < data.size) {
            for (j in 0 until 8) {
                block[j] = (data[i + j].toInt() xor pc[j].toInt()).toByte()
            }
            val bb = ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN)
            val (e0, e1) = teaEncBlock(bb.int.toLong() and MASK32, bb.int.toLong() and MASK32, k)
            ByteBuffer.wrap(enc).order(ByteOrder.LITTLE_ENDIAN).apply {
                putInt(e0.toInt())
                putInt(e1.toInt())
            }
            for (j in 0 until 8) {
                out[i + j] = (enc[j].toInt() xor pi[j].toInt()).toByte()
            }
            pi = block.copyOf()
            pc = out.copyOfRange(i, i + 8)
            i += 8
        }
        return out
    }

    private fun teaCbcDecrypt(data: ByteArray, key: ByteArray): ByteArray {
        val k = keyWords(key)
        val out = ByteArray(data.size)
        var pi = ByteArray(8)
        var pc = ByteArray(8)
        val x = ByteArray(8)
        val dec = ByteArray(8)

        var i = 0
        while (i < data.size) {
            for (j in 0 until 8) {
                x[j] = (data[i + j].toInt() xor pi[j].toInt()).toByte()
            }
            val bb = ByteBuffer.wrap(x).order(ByteOrder.LITTLE_ENDIAN)
            val (d0, d1) = teaDecBlock(bb.int.toLong() and MASK32, bb.int.toLong() and MASK32, k)
            ByteBuffer.wrap(dec).order(ByteOrder.LITTLE_ENDIAN).apply {
                putInt(d0.toInt())
                putInt(d1.toInt())
            }
            for (j in 0 until 8) {
                out[i + j] = (dec[j].toInt() xor pc[j].toInt()).toByte()
            }
            pc = data.copyOfRange(i, i + 8)
            pi = dec.copyOf()
            i += 8
        }
        return out
    }

    val bundledSchemas: List<ProtobufSchemaSummary> = listOf(
        ProtobufSchemaSummary(
            fileName = "thunderFF_pb2.py",
            messages = listOf("MajorLoginReq", "MajorLoginGameSecurity", "MajorLoginRes", "GetLoginDataRes", "StartMatch"),
            purpose = "Login payload metadata, device profile telemetry, session token response, and gateway address fields."
        ),
        ProtobufSchemaSummary(
            fileName = "infoClan_pb2.py",
            messages = listOf("GuildReq", "GuildInfo", "MemberBasicInfo", "MemberEntry", "ActivityLog", "GuildInfoResponse"),
            purpose = "Guild/clan details, member roster, captain UID, honor points, weekly/total glory, and activity logs."
        ),
        ProtobufSchemaSummary(
            fileName = "StartMatch_pb2.py",
            messages = listOf("StartUDPMatch", "nested1", "nested2", "nested3"),
            purpose = "UDP match queue payload wrapping region list and remote client version."
        ),
        ProtobufSchemaSummary(
            fileName = "reqClan_pb2.py",
            messages = listOf("MyMessage(field_1)"),
            purpose = "Compact 64-bit Guild UID request wrapper for clan join and lookup payloads."
        ),
        ProtobufSchemaSummary(
            fileName = "data_pb2.py",
            messages = listOf("response", "GuildInfo"),
            purpose = "Compact server response status, rank/XP counters, and guild metadata."
        )
    )
}
