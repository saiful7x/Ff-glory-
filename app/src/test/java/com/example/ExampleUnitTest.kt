package com.example

import com.example.data.local.PersistedConfig
import com.example.data.remote.FirebaseRealtimeClient
import com.example.data.remote.ServerBridgeClient
import com.example.domain.model.EngineStatus
import com.example.domain.model.Region
import com.example.domain.model.ServerConnectionState
import com.example.domain.protocol.ProtocolCodec
import com.example.ui.viewmodel.ConsoleFormatters
import com.example.ui.viewmodel.ConsoleUiState
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `console timer formats mm ss cleanly and defaults to 127_0_0_1 backend url`() {
        val state = ConsoleUiState(engineStatus = EngineStatus.RUNNING, elapsedSeconds = 89)
        assertEquals("01:29", state.formattedTimer)
        assertEquals("http://127.0.0.1:20000", PersistedConfig.DEFAULT_BACKEND_URL)
        assertEquals(PersistedConfig.DEFAULT_BACKEND_URL, state.serverUrl)
        assertEquals(ServerConnectionState.NotConfigured, state.serverConnectionState)
    }

    @Test
    fun `server bridge validates urls and rewrites 0_0_0_0 to 127_0_0_1`() {
        val client = ServerBridgeClient()
        assertTrue(client.normalizeAndValidateUrl("").isFailure)
        assertTrue(client.normalizeAndValidateUrl("   ").isFailure)
        assertEquals(
            "http://127.0.0.1:20000",
            client.normalizeAndValidateUrl("http://0.0.0.0:20000").getOrThrow()
        )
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
    fun `creation percent calculates 25 percent per bot for 4 bots`() {
        assertEquals(0, ConsoleFormatters.computeCreationPercent(0, 4))
        assertEquals(25, ConsoleFormatters.computeCreationPercent(1, 4))
        assertEquals(50, ConsoleFormatters.computeCreationPercent(2, 4))
        assertEquals(75, ConsoleFormatters.computeCreationPercent(3, 4))
        assertEquals(100, ConsoleFormatters.computeCreationPercent(4, 4))
    }

    @Test
    fun `fixed admin credentials match SAIFUL7X and SAIFUL strictly`() {
        val fb = FirebaseRealtimeClient()
        assertTrue(fb.verifyFixedAdminCredentials("SAIFUL7X", "SAIFUL"))
        assertFalse(fb.verifyFixedAdminCredentials("saiful7x", "SAIFUL"))
        assertFalse(fb.verifyFixedAdminCredentials("SAIFUL7X", "WRONG"))
        assertFalse(fb.verifyFixedAdminCredentials("ADMIN", "SAIFUL"))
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
}
