package com.example

import com.example.data.local.PersistedConfig
import com.example.data.remote.ServerBridgeClient
import com.example.domain.model.EngineStatus
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.protocol.ProtocolCodec
import com.example.ui.viewmodel.ConsoleFormatters
import com.example.ui.viewmodel.ConsoleUiState
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `region enum maps BD and IND codes and CLI choices`() {
        assertEquals(Region.BANGLADESH, Region.fromCode("bd"))
        assertEquals(Region.INDIA, Region.fromCode("IND"))
        assertEquals("1", Region.BANGLADESH.cliChoice)
        assertEquals("2", Region.INDIA.cliChoice)
    }

    @Test
    fun `console timer formats mm ss cleanly and defaults to real backend url`() {
        val state = ConsoleUiState(engineStatus = EngineStatus.RUNNING, elapsedSeconds = 89)
        assertEquals("01:29", state.formattedTimer)
        assertEquals(PersistedConfig.DEFAULT_BACKEND_URL, state.serverUrl)
        assertEquals(ServerConnectionState.NotConfigured, state.serverConnectionState)
    }

    @Test
    fun `server bridge validates and normalizes urls`() {
        val client = ServerBridgeClient()
        assertTrue(client.normalizeAndValidateUrl("").isFailure)
        assertTrue(client.normalizeAndValidateUrl("   ").isFailure)
        assertEquals(
            "http://192.168.1.50:20000",
            client.normalizeAndValidateUrl("192.168.1.50:20000/").getOrThrow()
        )
        assertEquals(
            "https://api.example.com",
            client.normalizeAndValidateUrl("https://api.example.com/").getOrThrow()
        )
    }

    @Test
    fun `protocol codec varint zigzag and protobuf wire round-trip`() {
        val encoded = ProtocolCodec.encodeVarint(3057260181L)
        val decoded = ProtocolCodec.decodeVarint(encoded, 0)
        assertNotNull(decoded)
        assertEquals(3057260181L, decoded!!.first)

        val zz = ProtocolCodec.zigZagEncode(-42L)
        assertEquals(-42L, ProtocolCodec.zigZagDecode(zz))

        val wire = ProtocolCodec.encodeProtoVarint(1, 5506L) +
            ProtocolCodec.encodeProtoString(2, "SAIFUL")
        val fields = ProtocolCodec.decodeProtoFields(wire)
        assertEquals(2, fields.size)
        assertEquals(5506L, fields[0].varintValue)
        assertEquals("SAIFUL", fields[1].asUtf8())
    }

    @Test
    fun `protocol codec tea cbc encrypts and decrypts cleanly`() {
        val testKey = ByteArray(16) { (it + 1).toByte() }
        val payload = "SAIFUL_GLORY_PRO_248".toByteArray(Charsets.UTF_8)
        val cipher = ProtocolCodec.teaEncode(payload, testKey)
        assertTrue(cipher.size >= 16 && cipher.size % 8 == 0)
        val plain = ProtocolCodec.teaDecode(cipher, testKey)
        assertArrayEquals(payload, plain)
    }

    @Test
    fun `protocol codec crc7 matches homor_rudp polynomial 0x09`() {
        val sample = byteArrayOf(0x01, 0x02, 0x03)
        val crc = ProtocolCodec.crc7(sample)
        assertEquals(34, crc)
    }

    @Test
    fun `diagnostics accurately report 35 endpoints and python host requirements`() {
        assertEquals(5, ProtocolCodec.bundledSchemas.size)
        val items = ConsoleFormatters.buildDiagnostics(
            connectionState = ServerConnectionState.NotConfigured,
            messageIdCount = 1883,
            deviceCount = 5
        )
        assertEquals(6, items.size)
        assertTrue(items.any { it.title.contains("35 Python AIOHTTP") && it.isSupportedNatively })
        assertTrue(items.any { it.title.contains("Missing HTTP Server Start") && !it.isSupportedNatively })
        assertTrue(items.any { it.title.contains("br_engine.py") && !it.isSupportedNatively })
    }
}
